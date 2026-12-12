import brut.androlib.src.SmaliBuilder;
import brut.directory.ExtFile;

import java.io.File;

public final class MagicLoaderSmaliBuild {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("usage: MagicLoaderSmaliBuild <smali-dir> <out.dex>");
            System.exit(2);
        }
        File source = new File(args[0]);
        File output = new File(args[1]);
        if (!source.isDirectory()) {
            System.err.println("smali directory not found: " + source);
            System.exit(2);
        }
        output.getParentFile().mkdirs();
        ExtFile ext = new ExtFile(source);
        try {
            SmaliBuilder.build(ext, output, 29);
        } finally {
            ext.close();
        }
        System.out.println("built " + output + " (" + output.length() + " bytes)");
    }
}
