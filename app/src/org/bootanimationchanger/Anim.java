package org.bootanimationchanger;

import android.content.Context;
import android.graphics.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** bootanimation.zip の読み込みと、ファイルからの取り込み */
final class Anim {
    static final class Part {
        int count;
        int pause;
        int bg = Color.BLACK;
        String path;
        final List<String> frames = new ArrayList<>();
        Map<String, int[]> trim = new HashMap<>();
    }

    int w, h, fps;
    /** 1行目が ColorOS 系の書き方 (g 幅 高さ x y fps) */
    boolean oplus;
    final List<Part> parts = new ArrayList<>();

    static final class BadFile extends IOException {
        final int res;
        BadFile(int r) { res = r; }
    }

    static byte[] read(ZipFile z, String name) throws IOException {
        try (InputStream in = z.getInputStream(z.getEntry(name))) { return all(in); }
    }

    static byte[] all(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        copy(in, o, 64L << 20);
        return o.toByteArray();
    }

    static void copy(InputStream in, OutputStream o, long max) throws IOException {
        byte[] b = new byte[65536];
        int n;
        long t = 0;
        while ((n = in.read(b)) > 0) {
            if ((t += n) > max) throw new BadFile(R.string.e_big);
            o.write(b, 0, n);
        }
    }

    static boolean isImage(String n) {
        n = n.toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp");
    }

    private static boolean isPart(String[] t) {
        return t.length >= 4 && t[0].matches("[pcf]") && t[1].matches("\\d+") && t[2].matches("\\d+");
    }

    private static boolean isOplus(String[] t) {
        return t.length >= 6 && t[0].equals("g") && t[1].matches("\\d+") && t[2].matches("\\d+")
                && t[3].matches("-?\\d+") && t[4].matches("-?\\d+") && t[5].matches("\\d+");
    }

    /** prefix: desc.txt が入っているフォルダ ("" または "xxx/") */
    static Anim parse(ZipFile z, String prefix) throws IOException {
        Anim a = new Anim();
        String[] ls = new String(read(z, prefix + "desc.txt"), StandardCharsets.UTF_8).split("\\r?\\n|\\r");
        for (String l : ls) {
            String[] t = l.trim().split("\\s+");
            if (a.w == 0) {
                if (isOplus(t)) {
                    a.w = Integer.parseInt(t[1]);
                    a.h = Integer.parseInt(t[2]);
                    a.fps = Math.max(1, Integer.parseInt(t[5]));
                    a.oplus = true;
                } else if (t.length >= 3 && t[0].matches("\\d+") && t[1].matches("\\d+") && t[2].matches("\\d+")) {
                    a.w = Integer.parseInt(t[0]);
                    a.h = Integer.parseInt(t[1]);
                    a.fps = Math.max(1, Integer.parseInt(t[2]));
                }
            } else if (isPart(t)) {
                Part p = new Part();
                p.count = Integer.parseInt(t[1]);
                p.pause = Integer.parseInt(t[2]);
                p.path = t[3];
                for (int i = 4; i < t.length; i++)
                    if (t[i].matches("#[0-9A-Fa-f]{6}")) p.bg = Color.parseColor(t[i]);
                a.parts.add(p);
            }
        }
        if (a.w <= 0 || a.h <= 0 || a.w > 8000 || a.h > 8000) throw new BadFile(R.string.e_desc);
        for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
            String n = e.nextElement().getName();
            if (!n.startsWith(prefix) || !isImage(n)) continue;
            int s = n.lastIndexOf('/');
            for (Part p : a.parts)
                if (s > prefix.length() && n.substring(prefix.length(), s).equals(p.path)) p.frames.add(n);
        }
        boolean any = false;
        for (Part p : a.parts) {
            Collections.sort(p.frames);
            any |= !p.frames.isEmpty();
            String tn = prefix + p.path + "/trim.txt";
            if (z.getEntry(tn) != null) {
                String[] tl = new String(read(z, tn), StandardCharsets.UTF_8).trim().split("\\r?\\n");
                for (int i = 0; i < tl.length && i < p.frames.size(); i++) {
                    String[] m = tl[i].trim().split("[x+]");
                    if (m.length == 4) p.trim.put(p.frames.get(i), new int[]{Integer.parseInt(m[2]), Integer.parseInt(m[3])});
                }
            }
        }
        if (!any) throw new BadFile(R.string.e_frames);
        return a;
    }

    // ---- 取り込み ----

    /** bootanimation はそのまま、mtz は中の bootanimation を取り出して out に書く。mtz から取り出したら true */
    static boolean importFile(Context c, File src, String name, File out) throws IOException {
        try {
            if (has(src, "desc.txt")) {
                take(src, out);
                return false;
            }
            if (!name.toLowerCase(Locale.ROOT).endsWith(".mtz")) throw new BadFile(R.string.e_type);
            extract(c, src, out);
            return true;
        } catch (ZipException e) {
            throw new BadFile(R.string.e_zip);
        } catch (IllegalArgumentException e) {
            android.util.Log.w("BootAnimationChanger", e);
            throw new BadFile(R.string.e_zip);
        }
    }

    /** UTF-8 でない名前が混ざった zip も開けるようにする */
    private static ZipFile open(File f) throws IOException { return new ZipFile(f, StandardCharsets.ISO_8859_1); }

    private static boolean has(File f, String n) throws IOException {
        try (ZipFile z = open(f)) { return z.getEntry(n) != null; }
    }

    private static void extract(Context c, File mtz, File out) throws IOException {
        File t = File.createTempFile("mtz", ".zip", c.getCacheDir());
        try (ZipFile z = open(mtz)) {
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry x = e.nextElement();
                String n = x.getName(), b = n.substring(n.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
                if (x.isDirectory() || !(b.equals("bootanimation") || b.equals("bootanimation.zip"))) continue;
                try (InputStream in = z.getInputStream(x); OutputStream o = new FileOutputStream(t)) { copy(in, o, 400L << 20); }
                if (!has(t, "desc.txt")) continue;
                take(t, out);
                return;
            }
            throw new BadFile(R.string.e_mtz);
        } finally { t.delete(); }
    }

    /** そのまま写す。圧縮されていると起動画面で再生されないので、そのときだけ中身を変えずに無圧縮で詰め直す */
    private static void take(File f, File out) throws IOException {
        try (ZipFile z = open(f)) {
            parse(z, "");
            boolean stored = true;
            List<ZipEntry> all = new ArrayList<>();
            for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                ZipEntry x = e.nextElement();
                if (x.isDirectory()) continue;
                all.add(x);
                stored &= x.getMethod() == ZipEntry.STORED;
            }
            if (stored) {
                try (InputStream in = new FileInputStream(f); OutputStream o = new FileOutputStream(out)) { copy(in, o, 400L << 20); }
                return;
            }
            long total = 0;
            try (ZipOutputStream o = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)))) {
                for (ZipEntry x : all) {
                    byte[] d = read(z, x.getName());
                    if ((total += d.length) > (400L << 20)) throw new BadFile(R.string.e_big);
                    put(o, x.getName(), d);
                }
            }
        }
    }

    /** ColorOS / OxygenOS / realme UI */
    private static boolean romIsOplus() { return new File("/my_product/media/bootanimation/bootanimation.zip").exists(); }

    /**
     * このROMで正しい位置と速さになるファイルを返す。書き方が合っていれば f のまま。
     * ColorOS 系は「幅 高さ fps」だと位置がずれて速さも無視され、AOSP は「g ...」を読めないので、1行目だけ書き換える。
     */
    static File forRom(Context c, File f) throws IOException {
        try (ZipFile z = open(f)) {
            Anim a = parse(z, "");
            boolean op = romIsOplus();
            if (a.oplus == op) return f;
            String head = a.w + " " + a.h + " " + a.fps;
            if (op) {
                android.view.Display.Mode m = ((android.hardware.display.DisplayManager) c.getSystemService(Context.DISPLAY_SERVICE)).getDisplay(0).getMode();
                int sw = Math.min(m.getPhysicalWidth(), m.getPhysicalHeight()), sh = Math.max(m.getPhysicalWidth(), m.getPhysicalHeight());
                // 画面より大きいと勝手に縮められて位置がずれるので、画面に収まる大きさを指定する
                double s = Math.min(1, Math.min((double) sw / a.w, (double) sh / a.h));
                int w = (int) Math.round(a.w * s), h = (int) Math.round(a.h * s);
                head = "g " + w + " " + h + " " + (sw - w) / 2 + " " + (sh - h) / 2 + " " + a.fps;
            }
            File out = new File(c.getCacheDir(), "rom.zip");
            try (ZipOutputStream o = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(out)))) {
                StringBuilder d = new StringBuilder(head).append('\n');
                for (String l : new String(read(z, "desc.txt"), StandardCharsets.UTF_8).split("\\r?\\n|\\r"))
                    if (isPart(l.trim().split("\\s+"))) d.append(l.trim()).append('\n');
                put(o, "desc.txt", d.toString().getBytes(StandardCharsets.UTF_8));
                for (Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                    ZipEntry x = e.nextElement();
                    if (!x.isDirectory() && !x.getName().equals("desc.txt")) put(o, x.getName(), read(z, x.getName()));
                }
            }
            return out;
        }
    }

    /** 起動アニメーションは無圧縮 (STORED) でないと再生されない */
    private static void put(ZipOutputStream o, String n, byte[] d) throws IOException {
        ZipEntry e = new ZipEntry(n);
        CRC32 c = new CRC32();
        c.update(d);
        e.setMethod(ZipEntry.STORED);
        e.setSize(d.length);
        e.setCompressedSize(d.length);
        e.setCrc(c.getValue());
        o.putNextEntry(e);
        o.write(d);
        o.closeEntry();
    }

    /** 一覧用の画像 (最後の part の真ん中のコマ) */
    static void thumb(File zip, File out) throws IOException {
        try (ZipFile z = new ZipFile(zip)) {
            Anim a = parse(z, "");
            Part p = null;
            for (Part x : a.parts) if (!x.frames.isEmpty()) p = x;
            String n = p.frames.get(p.frames.size() / 2);
            byte[] d = read(z, n);
            Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length);
            if (b == null) throw new BadFile(R.string.e_image);
            Bitmap t = Bitmap.createBitmap(432, 540, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(t);
            c.drawColor(p.bg);
            float s = 432f / Math.max(1080, a.w);
            int[] m = p.trim.get(n);
            float x = (432 - a.w * s) / 2 + (m == null ? 0 : m[0] * s), y = (540 - a.h * s) / 2 + (m == null ? 0 : m[1] * s);
            c.drawBitmap(b, null, new RectF(x, y, x + b.getWidth() * s, y + b.getHeight() * s), new Paint(Paint.FILTER_BITMAP_FLAG));
            try (OutputStream o = new FileOutputStream(out)) { t.compress(Bitmap.CompressFormat.JPEG, 88, o); }
        }
    }
}
