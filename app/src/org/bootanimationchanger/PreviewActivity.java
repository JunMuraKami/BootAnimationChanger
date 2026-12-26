package org.bootanimationchanger;

import android.app.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.zip.ZipFile;

/** 実際の画面と同じ比率・位置で再生し、適用する */
public class PreviewActivity extends Activity implements SurfaceHolder.Callback {
    private final ExecutorService ex = Executors.newSingleThreadExecutor();
    private String id, name;
    private volatile boolean run;
    private Thread th;
    private SurfaceView sv;
    private TextView apply, test;
    private int sw, sh;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        id = getIntent().getStringExtra("id");
        name = getIntent().getStringExtra("name");
        boolean used = getIntent().getBooleanExtra("used", false);
        Point s = new Point();
        getWindowManager().getDefaultDisplay().getRealSize(s);
        sw = s.x;
        sh = s.y;

        int p = Ui.dp(this, 16);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        TextView t = Ui.text(this, name, 20, 0xFFF0F1F5);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(p, p, p, Ui.dp(this, 12));
        root.addView(t);

        FrameLayout f = new FrameLayout(this);
        sv = new SurfaceView(this) {
            @Override protected void onMeasure(int w, int h) {
                int mw = View.MeasureSpec.getSize(w), mh = View.MeasureSpec.getSize(h);
                float k = Math.min(mw / (float) sw, mh / (float) sh);
                setMeasuredDimension(Math.round(sw * k), Math.round(sh * k));
            }
        };
        sv.getHolder().addCallback(this);
        f.addView(sv, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        root.addView(f, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(p, Ui.dp(this, 12), p, Ui.dp(this, 12));
        apply = Ui.button(this, getString(used ? R.string.in_use : R.string.apply), 0xFF8AB4FF, 0xFF0C1B3A);
        apply.setOnClickListener(v -> apply());
        bar.addView(apply, new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1.3f));
        test = Ui.button(this, getString(R.string.test), 0xFF2A2E37, 0xFFF0F1F5);
        test.setOnClickListener(v -> test());
        test.setVisibility(used ? View.VISIBLE : View.GONE);
        bar.addView(test, gap());
        TextView del = Ui.button(this, getString(R.string.delete), 0xFF2A2E37, 0xFFFFB4AB);
        del.setOnClickListener(v -> delete());
        LinearLayout.LayoutParams l = gap();
        l.weight = 0.7f;
        bar.addView(del, l);
        root.addView(bar);
        setContentView(root);
    }

    private LinearLayout.LayoutParams gap() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
        l.leftMargin = Ui.dp(this, 8);
        return l;
    }

    @Override protected void onDestroy() {
        ex.shutdown();
        super.onDestroy();
    }

    private void apply() {
        apply.setEnabled(false);
        apply.setText(R.string.applying);
        ex.execute(() -> {
            java.io.File f = Lib.file(this, id), g = f;
            try { g = Anim.forRom(this, f); } catch (Exception e) { android.util.Log.w("BootAnimationChanger", e); }
            Root.Result x = Root.ctl("apply '" + g.getAbsolutePath() + "' '" + id + "'");
            if (g != f) g.delete();
            runOnUiThread(() -> {
                apply.setEnabled(true);
                apply.setText(x.ok() ? R.string.in_use : R.string.apply);
                if (x.ok()) test.setVisibility(View.VISIBLE);
                Toast.makeText(this, x.ok() ? R.string.applied : x.error(), Toast.LENGTH_LONG).show();
            });
        });
    }

    private void test() {
        test.setEnabled(false);
        ex.execute(() -> {
            Root.Result s = Root.ctl("status");
            boolean can = !"0".equals(s.v.get("mounted")) && s.v.containsKey("mounted");
            Root.Result r = can ? Root.ctl("test 8") : s;
            runOnUiThread(() -> {
                test.setEnabled(true);
                if (!can) Toast.makeText(this, s.root && s.is("module") ? R.string.test_reboot : s.error(), Toast.LENGTH_LONG).show();
                else if (!r.ok()) Toast.makeText(this, r.error(), Toast.LENGTH_LONG).show();
            });
        });
    }

    private void delete() {
        new AlertDialog.Builder(this).setTitle(R.string.delete_q).setMessage(getString(R.string.delete_m, name))
                .setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.delete, (d, w) -> { Lib.delete(this, id); finish(); }).show();
    }

    // ---- 再生 ----

    @Override public void surfaceCreated(SurfaceHolder h) { }
    @Override public void surfaceDestroyed(SurfaceHolder h) { stop(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) {
        stop();
        run = true;
        th = new Thread(() -> play(h, w, hh));
        th.start();
    }

    private void stop() {
        run = false;
        if (th == null) return;
        th.interrupt();
        try { th.join(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        th = null;
    }

    private void play(SurfaceHolder h, int w, int hh) {
        try (ZipFile z = new ZipFile(Lib.file(this, id))) {
            Anim a = Anim.parse(z, "");
            float k = w / (float) sw;
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 1;
            o.inMutable = true;
            long step = 1000L / a.fps, next = SystemClock.uptimeMillis();
            while (run) for (Anim.Part p : a.parts) {
                // 無限に続く part は、プレビューでは5秒ほどで最初に戻す
                int n = p.count > 0 ? p.count : p.frames.isEmpty() ? 0 : Math.max(1, Math.round(5f * a.fps / p.frames.size()));
                n = p.count > 0 ? n : Math.min(n, 300);
                for (int r = 0; r < n && run; r++) {
                    for (int i = 0; i < p.frames.size() && run; i++) {
                        String fn = p.frames.get(i);
                        // 同じ1枚を出し続けるだけのときは描き直さない
                        if (!(p.frames.size() == 1 && r > 0)) {
                            byte[] d = Anim.read(z, fn);
                            try { o.inBitmap = o.inBitmap; Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length, o); draw(h, a, p, fn, b, k, paint); o.inBitmap = b; }
                            catch (IllegalArgumentException e) { o.inBitmap = null; Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length, o); draw(h, a, p, fn, b, k, paint); o.inBitmap = b; }
                        }
                        next = Math.max(next + step, SystemClock.uptimeMillis());
                        Thread.sleep(Math.max(0, next - SystemClock.uptimeMillis()));
                    }
                    if (p.pause > 0) Thread.sleep(Math.min(5000, p.pause * step));
                }
            }
        } catch (InterruptedException ignored) {
        } catch (IOException | RuntimeException e) {
            if (run) runOnUiThread(() -> Toast.makeText(this, R.string.play_failed, Toast.LENGTH_LONG).show());
        }
    }

    private void draw(SurfaceHolder h, Anim a, Anim.Part p, String fn, Bitmap b, float k, Paint paint) {
        if (b == null) return;
        Canvas c = h.lockHardwareCanvas();
        if (c == null) return;
        try {
            c.drawColor(p.bg);
            int[] t = p.trim.get(fn);
            float x = ((sw - a.w) / 2f + (t == null ? 0 : t[0])) * k, y = ((sh - a.h) / 2f + (t == null ? 0 : t[1])) * k;
            c.drawBitmap(b, null, new RectF(x, y, x + b.getWidth() * k, y + b.getHeight() * k), paint);
        } finally { h.unlockCanvasAndPost(c); }
    }
}
