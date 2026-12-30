package com.example.tveq;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        EqView v = new EqView(this);
        setContentView(v);
        v.requestFocus();
        startForegroundService(new Intent(this, EqService.class));
    }

    class EqView extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final SharedPreferences prefs = getSharedPreferences("eq", MODE_PRIVATE);
        int sel = 0;

        EqView(Context c) { super(c); setFocusable(true); setFocusableInTouchMode(true); }

        void changed() {
            startForegroundService(new Intent(MainActivity.this, EqService.class));
            invalidate();
        }

        @Override public boolean onKeyDown(int key, KeyEvent e) {
            int n = EqService.FREQ.length;
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) { sel = (sel + n - 1) % n; invalidate(); }
            else if (key == KeyEvent.KEYCODE_DPAD_RIGHT) { sel = (sel + 1) % n; invalidate(); }
            else if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
                int g = prefs.getInt("b" + sel, 0) + (key == KeyEvent.KEYCODE_DPAD_UP ? 1 : -1);
                prefs.edit().putInt("b" + sel, Math.max(-12, Math.min(12, g))).apply();
                changed();
            } else if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
                if (e.getRepeatCount() == 0) e.startTracking();
            } else return super.onKeyDown(key, e);
            return true;
        }

        @Override public boolean onKeyLongPress(int key, KeyEvent e) {
            if (key != KeyEvent.KEYCODE_DPAD_CENTER && key != KeyEvent.KEYCODE_ENTER) return false;
            SharedPreferences.Editor ed = prefs.edit();
            for (int i = 0; i < EqService.FREQ.length; i++) ed.putInt("b" + i, 0);
            ed.apply();
            changed();
            return true;
        }

        @Override public boolean onKeyUp(int key, KeyEvent e) {
            if ((key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER)
                    && e.isTracking() && !e.isCanceled()) {
                prefs.edit().putBoolean("on", !prefs.getBoolean("on", true)).apply();
                changed();
                return true;
            }
            return super.onKeyUp(key, e);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), col = w * 0.92f / 31, x0 = w * 0.04f;
            float mid = h * 0.52f, step = h * 0.3f / 12;
            boolean on = prefs.getBoolean("on", true);
            c.drawColor(Color.rgb(16, 18, 24));
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Color.WHITE);
            p.setTextSize(h * 0.05f);
            float f = EqService.FREQ[sel];
            c.drawText((on ? "ON" : "OFF") + "   |   " + f + " Hz: " + prefs.getInt("b" + sel, 0) + " dB",
                w / 2, h * 0.1f, p);
            p.setTextSize(h * 0.03f);
            c.drawText("Left/Right: band    Up/Down: level    OK: on/off    Hold OK: reset", w / 2, h * 0.95f, p);
            p.setTextSize(col * 0.38f);
            for (int i = 0; i < 31; i++) {
                float x = x0 + col * i + col / 2, v = EqService.FREQ[i];
                float y = mid - prefs.getInt("b" + i, 0) * step;
                p.setColor(Color.DKGRAY);
                c.drawRect(x - 2, mid - 12 * step, x + 2, mid + 12 * step, p);
                p.setColor(i == sel ? Color.YELLOW : on ? Color.CYAN : Color.GRAY);
                c.drawRect(x - col * 0.3f, y - 8, x + col * 0.3f, y + 8, p);
                String label = v >= 1000 ? (v / 1000 + "k").replace(".0k", "k")
                    : String.valueOf(v).replace(".0", "");
                c.drawText(label, x, mid + 12 * step + h * 0.06f, p);
            }
        }
    }
}
