package org.ppsspp.ppsspp;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

/** Gamepad-style touch controls drawn over the game. */
public class SportsControls extends View {
    private static final int PAD = 10; // PPSSPP's first gamepad
    private static final float W = 1322f, H = 600f; // size of the layout picture

    private static final int CIRCLE = KeyEvent.KEYCODE_BUTTON_B;   // shoot
    private static final int CROSS = KeyEvent.KEYCODE_BUTTON_A;    // pass
    private static final int SQUARE = KeyEvent.KEYCODE_BUTTON_X;   // chip pass
    private static final int TRIANGLE = KeyEvent.KEYCODE_BUTTON_Y; // skill

    private static class Btn {
        final String label; final int key, color; final float x, y, r;
        int pointer = -1;
        Btn(String label, int key, int color, float x, float y, float r) {
            this.label = label; this.key = key; this.color = color;
            this.x = x; this.y = y; this.r = r;
        }
    }

    private final Btn[] buttons = {
        new Btn("Y", TRIANGLE, 0xC8A000, 1156, 317, 25),
        new Btn("X", CIRCLE,   0x2E359E, 1108, 366, 25),
        new Btn("B", CROSS,    0x7A0C14, 1206, 366, 25),
        new Btn("A", SQUARE,   0x178A3A, 1156, 415, 25),
        new Btn("LT", KeyEvent.KEYCODE_BUTTON_L1, 0x555555, 67, 72, 30),
        new Btn("LB", KeyEvent.KEYCODE_BUTTON_L1, 0x555555, 134, 72, 30),
        new Btn("RB", KeyEvent.KEYCODE_BUTTON_R1, 0x555555, 1188, 72, 30),
        new Btn("RT", KeyEvent.KEYCODE_BUTTON_R1, 0x555555, 1255, 72, 30),
        new Btn("L3", KeyEvent.KEYCODE_BUTTON_SELECT, 0x555555, 60, 336, 28),
        new Btn("R3", KeyEvent.KEYCODE_BUTTON_START, 0x555555, 1228, 504, 28),
        new Btn("II", KeyEvent.KEYCODE_BUTTON_START, 0x666666, 661, 72, 35), // pause
    };
    private final Btn menu = new Btn("\u2261", KeyEvent.KEYCODE_BACK, 0x555555, 713, 505, 28);
    private final Btn left = new Btn("L", 0, 0x333333, 192, 441, 75);
    private final Btn dpad = new Btn("", 0, 0x555555, 430, 441, 65);
    private final Btn right = new Btn("R", 0, 0x333333, 965, 450, 68);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean shown;
    private float leftX, leftY, rightX, rightY;
    private int dpadX, dpadY;
    private boolean flick;

    public SportsControls(Context context) {
        super(context);
        shown = context instanceof Activity && ((Activity) context).getIntent().getData() != null;
    }

    // Picture coordinates to screen coordinates
    private float sx(float x) { return x / W * getWidth(); }
    private float sy(float y) { return y / H * getHeight(); }

    @Override
    protected void onDraw(Canvas c) {
        draw(c, menu, shown ? menu.label : "SHOW");
        if (!shown) return;
        for (Btn b : buttons) draw(c, b, b.label);
        stickDraw(c, left, leftX, leftY);
        stickDraw(c, right, rightX, rightY);

        float x = sx(dpad.x), y = sy(dpad.y), a = sy(50), t = sy(17);
        paint.setColor(0x99AAAAAA);
        c.drawRect(x - a, y - t, x + a, y + t, paint);
        c.drawRect(x - t, y - a, x + t, y - t, paint);
        c.drawRect(x - t, y + t, x + t, y + a, paint);
    }

    private void draw(Canvas c, Btn b, String label) {
        float x = sx(b.x), y = sy(b.y), r = sy(b.r);
        paint.setColor(b.color | (b.pointer >= 0 ? 0xEE000000 : 0x99000000));
        c.drawCircle(x, y, r, paint);
        paint.setColor(0xEEFFFFFF);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        paint.setTextSize(r * (label.length() > 2 ? 0.55f : 0.9f));
        c.drawText(label, x, y + r * 0.3f, paint);
    }

    private void stickDraw(Canvas c, Btn b, float dx, float dy) {
        float x = sx(b.x), y = sy(b.y), r = sy(b.r);
        paint.setColor(0x77333333);
        c.drawCircle(x, y, r, paint);
        paint.setColor(0xBB999999);
        c.drawCircle(x + dx * r * 0.6f, y + dy * r * 0.6f, r * 0.42f, paint);
    }

    private boolean hit(Btn b, float x, float y) {
        return Math.hypot(x - sx(b.x), y - sy(b.y)) <= sy(b.r) * 1.15f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int i = e.getActionIndex();
        int id = e.getPointerId(i);
        boolean used = true;

        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            used = press(id, e.getX(i), e.getY(i));
        } else if (action == MotionEvent.ACTION_MOVE) {
            for (int p = 0; p < e.getPointerCount(); p++) {
                move(e.getPointerId(p), e.getX(p), e.getY(p));
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            release(id);
        } else if (action == MotionEvent.ACTION_CANCEL) {
            releaseAll();
        }
        invalidate();
        // false lets the touch reach the emulator's own menus
        return used;
    }

    private boolean press(int id, float x, float y) {
        if (hit(menu, x, y)) {
            if (shown) {
                releaseAll();
                NativeApp.keyDown(NativeApp.DEVICE_ID_DEFAULT, menu.key, false);
                NativeApp.keyUp(NativeApp.DEVICE_ID_DEFAULT, menu.key);
            }
            shown = !shown;
            return true;
        }
        if (!shown) return false;
        for (Btn b : buttons) {
            if (b.pointer < 0 && hit(b, x, y)) {
                b.pointer = id;
                key(b.key, true);
                return true;
            }
        }
        for (Btn b : new Btn[]{left, dpad, right}) {
            if (b.pointer < 0 && hit(b, x, y)) {
                b.pointer = id;
                move(id, x, y);
            }
        }
        return true;
    }

    private void move(int id, float x, float y) {
        if (id == left.pointer) {
            float[] v = offset(left, x, y);
            leftX = v[0];
            leftY = v[1];
            stick(leftX, leftY);
        } else if (id == right.pointer) {
            float[] v = offset(right, x, y);
            rightX = v[0];
            rightY = v[1];
            // PSP has no right stick, so pushing it does a skill
            boolean now = Math.hypot(rightX, rightY) > 0.5;
            if (now != flick) key(TRIANGLE, flick = now);
        } else if (id == dpad.pointer) {
            float[] v = offset(dpad, x, y);
            direction(Math.abs(v[0]) > 0.35f ? (int) Math.signum(v[0]) : 0,
                      Math.abs(v[1]) > 0.35f ? (int) Math.signum(v[1]) : 0);
        }
    }

    private float[] offset(Btn b, float x, float y) {
        float r = sy(b.r);
        float dx = (x - sx(b.x)) / r, dy = (y - sy(b.y)) / r;
        float len = (float) Math.hypot(dx, dy);
        if (len > 1) { dx /= len; dy /= len; }
        return new float[]{dx, dy};
    }

    private void direction(int x, int y) {
        if (x != dpadX) {
            if (dpadX != 0) key(dpadX < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT, false);
            if (x != 0) key(x < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT, true);
            dpadX = x;
        }
        if (y != dpadY) {
            if (dpadY != 0) key(dpadY < 0 ? KeyEvent.KEYCODE_DPAD_UP : KeyEvent.KEYCODE_DPAD_DOWN, false);
            if (y != 0) key(y < 0 ? KeyEvent.KEYCODE_DPAD_UP : KeyEvent.KEYCODE_DPAD_DOWN, true);
            dpadY = y;
        }
    }

    private void key(int code, boolean down) {
        if (down) NativeApp.keyDown(PAD, code, false);
        else NativeApp.keyUp(PAD, code);
    }

    private void stick(float x, float y) {
        NativeApp.joystickAxis(PAD, new int[]{MotionEvent.AXIS_X, MotionEvent.AXIS_Y},
                new float[]{x, y}, 2);
    }

    private void release(int id) {
        for (Btn b : buttons) {
            if (b.pointer == id) {
                b.pointer = -1;
                key(b.key, false);
            }
        }
        if (left.pointer == id) {
            left.pointer = -1;
            leftX = leftY = 0;
            stick(0, 0);
        }
        if (right.pointer == id) {
            right.pointer = -1;
            rightX = rightY = 0;
            if (flick) key(TRIANGLE, flick = false);
        }
        if (dpad.pointer == id) {
            dpad.pointer = -1;
            direction(0, 0);
        }
    }

    private void releaseAll() {
        for (Btn b : buttons) if (b.pointer >= 0) release(b.pointer);
        for (Btn b : new Btn[]{left, dpad, right}) if (b.pointer >= 0) release(b.pointer);
    }
}
