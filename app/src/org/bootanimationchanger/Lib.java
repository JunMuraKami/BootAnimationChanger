package org.bootanimationchanger;

import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 取り込んだアニメーションの一覧。1件 = id.zip + id.jpg + id.txt (1行目: 種類 mtz/zip、2行目: 名前) */
final class Lib {
    static final class Item {
        String id, name;
        boolean mtz;
    }

    static File dir(Context c) {
        File d = new File(c.getFilesDir(), "anims");
        d.mkdirs();
        return d;
    }

    static File file(Context c, String id) { return new File(dir(c), id + ".zip"); }

    static List<Item> list(Context c) {
        List<Item> r = new ArrayList<>();
        File[] fs = dir(c).listFiles((d, n) -> n.endsWith(".txt"));
        if (fs == null) return r;
        Arrays.sort(fs, Collections.reverseOrder());
        for (File f : fs) {
            try (InputStream in = new FileInputStream(f)) {
                String[] t = new String(Anim.all(in), StandardCharsets.UTF_8).split("\n", 2);
                if (t.length < 2) continue;
                Item i = new Item();
                i.id = f.getName().replace(".txt", "");
                i.mtz = t[0].equals("mtz");
                i.name = t[1];
                r.add(i);
            } catch (IOException ignored) { }
        }
        return r;
    }

    static Bitmap thumb(Context c, Item i) { return BitmapFactory.decodeFile(new File(dir(c), i.id + ".jpg").getPath()); }

    static Item add(Context c, InputStream in, String name) throws IOException {
        File t = File.createTempFile("pick", ".bin", c.getCacheDir());
        Item i = new Item();
        i.id = "u" + System.currentTimeMillis();
        int dot = name.lastIndexOf('.');
        i.name = dot > 0 ? name.substring(0, dot) : name;
        boolean ok = false;
        try {
            try (OutputStream o = new FileOutputStream(t)) { Anim.copy(in, o, 1L << 30); }
            i.mtz = Anim.importFile(c, t, name, file(c, i.id));
            Anim.thumb(file(c, i.id), new File(dir(c), i.id + ".jpg"));
            try (OutputStream o = new FileOutputStream(new File(dir(c), i.id + ".txt"))) { o.write(((i.mtz ? "mtz" : "zip") + "\n" + i.name).getBytes(StandardCharsets.UTF_8)); }
            ok = true;
        } finally {
            t.delete();
            if (!ok) delete(c, i.id);
        }
        return i;
    }

    static void delete(Context c, String id) {
        for (String x : new String[]{".txt", ".jpg", ".zip"}) new File(dir(c), id + x).delete();
    }
}
