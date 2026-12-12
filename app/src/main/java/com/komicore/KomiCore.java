package com.komicore;

import com.komicore.asset.AssetSelector;
import com.komicore.cache.CacheManager;
import com.komicore.cache.CacheStore;
import com.komicore.discovery.DiscoverEngine;
import com.komicore.discovery.ReadmeFetcher;
import com.komicore.download.MultiSourceDownloader;
import com.komicore.index.RepoIndex;
import com.komicore.model.Release;
import com.komicore.model.Repo;
import com.komicore.mirror.MirrorRewriter;
import com.komicore.net.HttpUtil;
import com.komicore.release.ReleaseResolver;
import com.komicore.translate.MdTranslator;
import com.komicore.translate.TranslateChain;
import com.komicore.translate.TransSmartTranslator;

import java.io.File;
import java.util.List;

/**
 * KomiCore facade — the whole derivative-library surface an Android app needs.
 * Pure Java 8, zero third-party dependencies; UI-free by design.
 *
 * Typical Android usage:
 * <pre>
 *   KomiCore core = new KomiCore(new File(getCacheDir(), "komicore"));
 *   core.setGitHubToken("ghp_...");           // optional, raises 60/h → 5000/h
 *   List&lt;Repo&gt; hot = core.trending(30);
 *   Release.Asset apk = core.bestApk("owner", "name");
 *   core.download(apk, dir, progress -> runOnUiThread(...));
 *   String zhMd = core.translateMd(core.readme("owner","name").markdown);
 * </pre>
 * All network methods are blocking — call from workers/coroutines.
 */
public class KomiCore {

    private final HttpUtil http;
    private final CacheManager cache;
    private final RepoIndex index;
    private final DiscoverEngine discovery;
    private final ReleaseResolver releases;
    private final ReadmeFetcher readme;
    private final MultiSourceDownloader downloader;
    private final TranslateChain translate;
    private final MdTranslator mdTranslator;

    public KomiCore(File cacheDir) {
        this(cacheDir, new Config());
    }

    public KomiCore(File cacheDir, Config config) {
        this.http = new HttpUtil(config.userAgent);
        this.cache = new CacheManager(CacheStore.fileStore(new File(cacheDir, "cache")));
        this.index = new RepoIndex(new File(cacheDir, "komicore-index.json"));
        this.discovery = new DiscoverEngine(http, cache, index);
        this.releases = new ReleaseResolver(http, cache);
        this.readme = new ReadmeFetcher(http, cache);
        this.downloader = new MultiSourceDownloader(http);
        // translations persist across restarts: second run of the same document = 0 net requests
        CacheManager trCache = new CacheManager(
                CacheStore.fileStore(new File(cacheDir, "translations")), "tr");
        this.translate = new TranslateChain(
                new TranslateChain.HttpUtilHolder(http),
                config.youdaoAppKey, config.youdaoAppSecret,
                config.baiduAppId, config.baiduAppSecret, trCache);
        this.mdTranslator = new MdTranslator(translate);
    }

    /** Optional knobs. */
    public static class Config {
        public String userAgent = HttpUtil.UA_BROWSER;
        public String youdaoAppKey;
        public String youdaoAppSecret;
        public String baiduAppId;
        public String baiduAppSecret;
    }

    // ------------------------------------------------------------ credentials

    public void setGitHubToken(String token) {
        discovery.setGitHubToken(token);
        releases.setGitHubToken(token);
        readme.setGitHubToken(token);
    }

    // -------------------------------------------------------------- discovery

    /** Trending repos: high stars, recently pushed, scored locally. */
    public List<Repo> trending(int maxResults) throws java.io.IOException {
        return discovery.trending(maxResults, 30);
    }

    /** Recently updated repos (feed equivalent). */
    public List<Repo> recentlyUpdated(int maxResults) throws java.io.IOException {
        return discovery.recentlyUpdated(maxResults);
    }

    /** Full-text repo search. */
    public List<Repo> search(String query, int maxResults) throws java.io.IOException {
        return discovery.search(query, maxResults);
    }

    /** Repo detail (single). Cached 6h. */
    public Repo repoDetail(String owner, String name) throws java.io.IOException {
        return discovery.repo(owner, name);
    }

    // ---------------------------------------------------------------- releases

    /** Release window (drafts dropped, pre-release filtered, newest first). */
    public List<Release> releases(String owner, String name) throws java.io.IOException {
        return releases(owner, name, true);
    }

    public List<Release> releases(String owner, String name, boolean includePreReleases)
            throws java.io.IOException {
        return releases.releases(owner, name, 20, includePreReleases);
    }

    /** Latest stable release. */
    public Release latestRelease(String owner, String name) throws java.io.IOException {
        return releases.latest(owner, name, false);
    }

    /** Best installable Android APK of the latest release (AssetSelector). */
    public Release.Asset bestApk(String owner, String name) throws java.io.IOException {
        return bestApk(owner, name, AssetSelector.DeviceArch.ARM64);
    }

    public Release.Asset bestApk(String owner, String name, AssetSelector.DeviceArch deviceArch)
            throws java.io.IOException {
        Release r = latestRelease(owner, name);
        if (r == null) {
            return null;
        }
        return AssetSelector.chooseBest(r.assets, deviceArch,
                java.util.Arrays.asList(".apk"));
    }

    // ---------------------------------------------------------------- download

    public MultiSourceDownloader.DownloadResult download(
            Release.Asset asset, File targetDir,
            MultiSourceDownloader.ProgressListener listener) throws java.io.IOException {
        return wrap(downloader.download(asset.browserDownloadUrl,
                new File(targetDir, asset.name), null, listener, null));
    }

    public MultiSourceDownloader.DownloadResult download(
            String url, File targetDir, String fileName,
            MultiSourceDownloader.ProgressListener listener) throws java.io.IOException {
        return wrap(downloader.download(url, new File(targetDir, fileName), null, listener, null));
    }

    /** Download through a specific mirror id (see BundledMirrors.ALL). */
    public MultiSourceDownloader.DownloadResult downloadVia(
            String mirrorId, String url, File targetDir, String fileName,
            MultiSourceDownloader.ProgressListener listener) throws java.io.IOException {
        return wrap(downloader.download(url, new File(targetDir, fileName), mirrorId, listener, null));
    }

    private static MultiSourceDownloader.DownloadResult wrap(MultiSourceDownloader.Result r) {
        return new MultiSourceDownloader.DownloadResult(r);
    }

    // ------------------------------------------------------------------ readme

    public ReadmeFetcher.Result readme(String owner, String name) throws java.io.IOException {
        return readme.fetch(owner, name);
    }

    // --------------------------------------------------------------- translate

    /** Plain-text translation (auto source chain: TransSmart → Youdao → Baidu). */
    public String translateText(String text) throws java.io.IOException {
        return translate.translate(text, "auto", "zh");
    }

    /** Structure-preserving markdown translation (README/introduction pages). */
    public String translateMd(String markdown) throws java.io.IOException {
        return mdTranslator.translateMarkdown(markdown, "auto", "zh");
    }

    /** @return active translation source ids (diagnostics). */
    public List<String> translationSources() {
        return translate.activeSourceIds();
    }

    // ------------------------------------------------------------------- index

    public RepoIndex getIndex() {
        return index;
    }

    /** Offline fallback: force-persist the index to disk. */
    public void persistIndex() {
        index.save();
    }

    // ------------------------------------------------------------------ mirror

    /** @return mirror-rewritten URL for diagnostics/UI mirror pickers. */
    public String mirrorUrl(String mirrorId, String githubUrl) {
        return MirrorRewriter.apply(com.komicore.mirror.BundledMirrors.byId(mirrorId), githubUrl);
    }

    public void close() {
        persistIndex();
        cache.cleanupExpired();
    }
}
