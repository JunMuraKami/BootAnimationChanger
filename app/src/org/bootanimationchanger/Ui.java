package org.bootanimationchanger;

import android.content.Context;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.widget.*;

final class Ui {
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static TextView button(Context c, String s, int bg, int fg) {
        TextView t = text(c, s, 14, fg);
        t.setSingleLine();
        t.setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        t.setGravity(Gravity.CENTER);
        t.setHeight(dp(c, 48));
        t.setPadding(dp(c, 10), 0, dp(c, 10), 0);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33808080), round(bg, dp(c, 24)), null));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }
}
