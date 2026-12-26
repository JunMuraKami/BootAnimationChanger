package org.bootanimationchanger;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private final ExecutorService ex = Executors.newSingleThreadExecutor();
    private final List<Lib.Item> items = new ArrayList<>();
    private final Map<String, Bitmap> thumbs = new HashMap<>();
    private String current = "";
    private TextView status, reboot, reset;
    private BaseAdapter ad;
    private GridView grid;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        build();
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        recreate();
    }

    @Override protected void onResume() {
        super.onResume();
        reload();
        refresh();
    }

    @Override protected void onDestroy() {
        ex.shutdown();
        super.onDestroy();
    }

    private void build() {
        int p = Ui.dp(this, 16), text = getColor(R.color.text), sub = getColor(R.color.sub);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);

        TextView title = Ui.text(this, getString(R.string.app_name), 24, text);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(p, p, p, 0);
        root.addView(title);
        status = Ui.text(this, getString(R.string.checking), 14, sub);
        status.setPadding(p, Ui.dp(this, 4), p, Ui.dp(this, 12));
        root.addView(status);

        grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(this, 150));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(Ui.dp(this, 12));
        grid.setVerticalSpacing(Ui.dp(this, 12));
        grid.setPadding(p, 0, p, p);
        grid.setClipToPadding(false);
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        ad = new Cards();
        grid.setAdapter(ad);
        grid.setOnItemClickListener((a, v, i, id) -> open(items.get(i)));
        FrameLayout f = new FrameLayout(this);
        f.addView(grid);
        TextView empty = Ui.text(this, getString(R.string.empty), 15, sub);
        empty.setPadding(p * 2, p, p * 2, p);
        empty.setLineSpacing(0, 1.2f);
        f.addView(empty, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        grid.setEmptyView(empty);
        root.addView(f, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(p, Ui.dp(this, 8), p, Ui.dp(this, 12));
        TextView add = Ui.button(this, getString(R.string.choose), getColor(R.color.accent), getColor(R.color.onaccent));
        add.setOnClickListener(v -> pick());
        reset = Ui.button(this, getString(R.string.restore), getColor(R.color.card), text);
        reset.setOnClickListener(v -> askReset());
        reboot = Ui.button(this, getString(R.string.reboot), getColor(R.color.card), text);
        reboot.setOnClickListener(v -> askReboot());
        bar.addView(add, new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1.3f));
        for (TextView t : new TextView[]{reset, reboot}) {
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
            l.leftMargin = Ui.dp(this, 8);
            bar.addView(t, l);
        }
        root.addView(bar);
        setContentView(root);
    }

    private void reload() {
        items.clear();
        items.addAll(Lib.list(this));
        ad.notifyDataSetChanged();
    }

    private void refresh() {
        ex.execute(() -> {
            Root.Result r = Root.ctl("status");
            runOnUiThread(() -> {
                current = r.v.containsKey("current") ? r.v.get("current") : "";
                String name = "";
                for (Lib.Item i : items) if (i.id.equals(current)) name = i.name;
                if (current.isEmpty()) name = getString(R.string.stock);
                else if (name.isEmpty()) name = getString(R.string.removed_item);
                if (!r.root || !r.is("module")) status.setText(r.error());
                else if ("0".equals(r.v.get("targets"))) status.setText(R.string.no_target);
                else status.setText(getString(R.string.using, name) + (r.is("active") ? "" : "\n" + getString(R.string.after_reboot)));
                ad.notifyDataSetChanged();
            });
        });
    }

    private void open(Lib.Item i) {
        startActivity(new Intent(this, PreviewActivity.class).putExtra("id", i.id).putExtra("name", i.name).putExtra("used", i.id.equals(current)));
    }

    private void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try { startActivityForResult(i, 1); }
        catch (ActivityNotFoundException e) { toast(getString(R.string.no_picker)); }
    }

    @Override protected void onActivityResult(int q, int res, Intent d) {
        super.onActivityResult(q, res, d);
        if (q != 1 || res != RESULT_OK || d == null || d.getData() == null) return;
        Uri u = d.getData();
        ProgressDialog pd = ProgressDialog.show(this, null, getString(R.string.importing), true, false);
        ex.execute(() -> {
            Lib.Item it = null;
            String err = null;
            try (InputStream in = getContentResolver().openInputStream(u)) {
                it = Lib.add(this, in, name(u));
            } catch (Anim.BadFile e) { err = getString(e.res); }
            catch (Exception | OutOfMemoryError e) { err = getString(R.string.read_failed, e.getClass().getSimpleName()); }
            final Lib.Item r = it;
            final String m = err;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                pd.dismiss();
                if (r == null) new AlertDialog.Builder(this).setTitle(R.string.import_failed).setMessage(m).setPositiveButton(R.string.close, null).show();
                else { reload(); open(r); }
            });
        });
    }

    private String name(Uri u) {
        String n = null;
        try (Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) n = c.getString(0);
        } catch (RuntimeException ignored) { }
        return n == null || n.isEmpty() ? getString(R.string.imported) : n;
    }

    private void askReset() {
        new AlertDialog.Builder(this).setTitle(R.string.restore_q).setMessage(R.string.restore_m).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.restore_ok, (d, w) -> ex.execute(() -> {
                    Root.Result r = Root.ctl("reset");
                    runOnUiThread(() -> { toast(getString(r.ok() ? R.string.restored : r.error())); refresh(); });
                })).show();
    }

    private void askReboot() {
        new AlertDialog.Builder(this).setTitle(R.string.reboot_q).setMessage(R.string.reboot_m).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.reboot, (d, w) -> ex.execute(() -> {
                    Root.Result r = Root.sh("svc power reboot");
                    if (!r.root) runOnUiThread(() -> toast(getString(r.error())));
                })).show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private final class Cards extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View v, ViewGroup g) {
            MainActivity c = MainActivity.this;
            Lib.Item it = items.get(i);
            LinearLayout l = (LinearLayout) v;
            if (l == null) {
                l = new LinearLayout(c);
                l.setOrientation(LinearLayout.VERTICAL);
                l.setClipToOutline(true);
                ImageView im = new ImageView(c) {
                    @Override protected void onMeasure(int w, int h) { super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(View.MeasureSpec.getSize(w) * 5 / 4, View.MeasureSpec.EXACTLY)); }
                };
                im.setScaleType(ImageView.ScaleType.CENTER_CROP);
                l.addView(im, new LinearLayout.LayoutParams(-1, -2));
                TextView n = Ui.text(c, "", 14, getColor(R.color.text));
                n.setSingleLine();
                n.setEllipsize(android.text.TextUtils.TruncateAt.END);
                n.setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 12), 0);
                l.addView(n);
                TextView s = Ui.text(c, "", 12, getColor(R.color.sub));
                s.setPadding(Ui.dp(c, 12), Ui.dp(c, 2), Ui.dp(c, 12), Ui.dp(c, 10));
                l.addView(s);
            }
            boolean used = it.id.equals(current);
            android.graphics.drawable.GradientDrawable bg = Ui.round(getColor(R.color.card), Ui.dp(c, 16));
            if (used) bg.setStroke(Ui.dp(c, 3), getColor(R.color.accent));
            l.setBackground(bg);
            int e = used ? Ui.dp(c, 3) : 0;
            l.setPadding(e, e, e, e);
            if (!thumbs.containsKey(it.id)) thumbs.put(it.id, Lib.thumb(c, it));
            ((ImageView) l.getChildAt(0)).setImageBitmap(thumbs.get(it.id));
            ((TextView) l.getChildAt(1)).setText(it.name);
            TextView s = (TextView) l.getChildAt(2);
            s.setText(used ? R.string.in_use : it.mtz ? R.string.from_mtz : R.string.from_zip);
            s.setTextColor(getColor(used ? R.color.accent : R.color.sub));
            return l;
        }
    }
}
