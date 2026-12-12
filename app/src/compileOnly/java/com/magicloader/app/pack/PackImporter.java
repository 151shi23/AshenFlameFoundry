package com.magicloader.app.pack;

import android.content.Context;
import android.net.Uri;
import java.io.File;

public final class PackImporter {
    public static final String IMPORTED_DIR = "imported_packs";
    public PackImporter(Context context) { }
    public ImportResult check(Uri uri) {
        throw new UnsupportedOperationException("compile-only stub");
    }
    public String unpack(File source, File target) {
        throw new UnsupportedOperationException("compile-only stub");
    }
}
