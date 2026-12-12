package com.komicore.mirror;

import java.util.ArrayList;
import java.util.List;

/**
 * Bundled mirror list, ported from upstream BundledMirrors
 * (core/data/mirror/BundledMirrors.kt). TrafficKind decides which mirrors may
 * rewrite a given URL: RELEASE_ASSET mirrors proxy downloads; RAW_FILE mirrors
 * only proxy raw.githubusercontent.com paths (jsdelivr family).
 */
public final class BundledMirrors {

    public enum MirrorType { OFFICIAL, COMMUNITY }

    public enum TrafficKind { RELEASE_ASSET, RAW_FILE }

    public static class MirrorConfig {
        public final String id;
        public final String name;
        public final String urlTemplate; // null = direct
        public final MirrorType type;
        public final boolean releaseAsset; // TrafficKind.RELEASE_ASSET
        public final boolean rawFile;      // TrafficKind.RAW_FILE

        MirrorConfig(String id, String name, String urlTemplate, MirrorType type,
                     boolean releaseAsset, boolean rawFile) {
            this.id = id;
            this.name = name;
            this.urlTemplate = urlTemplate;
            this.type = type;
            this.releaseAsset = releaseAsset;
            this.rawFile = rawFile;
        }
    }

    private static final boolean FULL_PROXY = true;      // RELEASE_ASSET + RAW_FILE
    private static final boolean RAW_ONLY = false;       // RAW_FILE only

    public static final List<MirrorConfig> ALL;

    static {
        List<MirrorConfig> l = new ArrayList<MirrorConfig>();
        l.add(new MirrorConfig("direct", "Direct GitHub", null, MirrorType.OFFICIAL, FULL_PROXY, FULL_PROXY));
        l.add(new MirrorConfig("fastly_jsdelivr", "fastly.jsdelivr.net",
                "https://fastly.jsdelivr.net/gh/{owner}/{repo}@{ref}/{path}", MirrorType.OFFICIAL, RAW_ONLY, true));
        l.add(new MirrorConfig("gcore_jsdelivr", "gcore.jsdelivr.net",
                "https://gcore.jsdelivr.net/gh/{owner}/{repo}@{ref}/{path}", MirrorType.OFFICIAL, RAW_ONLY, true));
        l.add(new MirrorConfig("ghfast", "ghfast.top", "https://ghfast.top/{url}", MirrorType.COMMUNITY, true, true));
        l.add(new MirrorConfig("ghproxy_com", "gh-proxy.com", "https://gh-proxy.com/{url}", MirrorType.COMMUNITY, true, true));
        l.add(new MirrorConfig("moeyy", "github.moeyy.xyz", "https://github.moeyy.xyz/{url}", MirrorType.COMMUNITY, true, true));
        l.add(new MirrorConfig("ghps", "ghps.cc", "https://ghps.cc/{url}", MirrorType.COMMUNITY, true, true));
        l.add(new MirrorConfig("gh_99988866_xyz", "gh.api.99988866.xyz", "https://gh.api.99988866.xyz/{url}", MirrorType.COMMUNITY, true, true));
        ALL = l;
    }

    public static MirrorConfig byId(String id) {
        for (MirrorConfig m : ALL) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return ALL.get(0);
    }

    private BundledMirrors() {
    }
}
