package com.mineways;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class UpdateDownloadTest {
    private static final String REPO = "https://github.com/151shi23/AshenFlameFoundry";
    private static final String APK = REPO + "/releases/download/v5.86/AshenFlameFoundry-5.86.apk";
    private static final String MIRROR = "https://gh-proxy.com/";
    private static final String BACKUP = "https://ghproxy.net/";

    @Test public void wrapsGithubAssetAndKeepsExplicitMirror() {
        assertEquals(MIRROR + APK, UpdateDownload.target("v5.86", APK, null, null, null, false));
        assertEquals(BACKUP + APK, UpdateDownload.target("5.86", BACKUP + APK, null, APK, null, true));
        assertEquals(BACKUP + APK, UpdateDownload.alternate(MIRROR + APK));
        assertEquals(MIRROR + APK, UpdateDownload.alternate(BACKUP + APK));
    }

    @Test public void doesNotSendDownloadClicksToPagesOrAssetsForOtherVersions() {
        String page = REPO + "/releases/tag/v5.86";
        assertEquals(MIRROR + APK, UpdateDownload.target("v5.86", page, null, APK, page, true));
        assertEquals(MIRROR + APK, UpdateDownload.target("v5.86", null, null, null, page, false));
        assertNull(UpdateDownload.target("v5.86", page, null, null, page, true));
        assertNull(UpdateDownload.target("v5.85", BACKUP + APK, null, APK, null, true));
        assertNull(UpdateDownload.target("旧版本", page, null, null, page, false));
    }

    @Test public void recognizesDirectMirrorLinksAndRanksInstallableAssets() {
        String custom = "https://cdn.example.com/updates/foundry.apk?download=1";
        assertEquals(custom, UpdateDownload.target("v5.86", null, custom, APK, null, true));
        assertFalse(UpdateDownload.isProjectAsset(custom));
        assertTrue(UpdateDownload.isProjectAsset(BACKUP + APK));
        assertNull(UpdateDownload.direct(REPO + "/blob/main/file.apk", "v5.86"));
        assertEquals(3, UpdateDownload.assetRank("AshenFlameFoundry-5.86.apk", "5.86"));
        assertEquals(0, UpdateDownload.assetRank("AshenFlameFoundry-debug.apk", "5.86"));
    }
}
