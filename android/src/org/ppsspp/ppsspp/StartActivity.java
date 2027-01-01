package org.ppsspp.ppsspp;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Home screen: Play, choose the game file, open graphics and control settings. */
public class StartActivity extends Activity {
    private static final String TITLE = "FIFA STREET 2"; // change your app title here
    private static final int PICK_ROM = 1;
    private SharedPreferences prefs;
    private TextView status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("start", MODE_PRIVATE);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0B1A12);

        // Background: a picture named home_bg in a drawable folder (optional)
        int bg = getResources().getIdentifier("home_bg", "drawable", getPackageName());
        if (bg != 0) {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImageResource(bg);
            root.addView(image);
        }

        View shade = new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{0xEE000000, 0x22000000}));
        root.addView(shade);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(32), dp(24), dp(32), dp(24));

        TextView title = text(TITLE, 40, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD, Typeface.BOLD_ITALIC);
        page.addView(title);
        status = text("", 14, 0xFFB6FF3B);
        page.addView(status);

        page.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1));

        LinearLayout row = new LinearLayout(this);
        addCard(row, "▶ PLAY", true, v -> startGame());
        addCard(row, "GAME FILE", false, v -> chooseRom());
        addCard(row, "GRAPHICS", false, v -> showGraphics());
        addCard(row, "CONTROLS", false, v -> showControls());
        page.addView(row);

        root.addView(page);
        setContentView(root);
        updateStatus();
    }

    @Override
    public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private void addCard(LinearLayout row, String label, boolean main, View.OnClickListener click) {
        TextView card = text(label, main ? 22 : 16, main ? 0xFF0B1A12 : Color.WHITE);
        card.setTypeface(Typeface.DEFAULT_BOLD);
        card.setGravity(Gravity.CENTER);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(14));
        shape.setColor(main ? 0xFFB6FF3B : 0x55FFFFFF);
        card.setBackground(shape);
        card.setOnClickListener(click);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, dp(72), main ? 1.6f : 1f);
        size.setMargins(dp(6), 0, dp(6), 0);
        row.addView(card, size);
    }

    private void updateStatus() {
        status.setText(prefs.getString("rom", null) == null ? "No game file yet" : "Game file ready");
    }

    private void chooseRom() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("*/*");
        startActivityForResult(pick, PICK_ROM);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_ROM || result != RESULT_OK || data == null) return;

        Uri rom = data.getData();
        getContentResolver().takePersistableUriPermission(rom, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        prefs.edit().putString("rom", rom.toString()).apply();
        updateStatus();
    }

    // Graphics menu inside our own app. Tap a row to change it.
    private void showGraphics() {
        int res = prefs.getInt("res", 2);
        boolean skip = prefs.getBoolean("skip", false);
        String[] rows = {
            "Resolution: " + res + "x " + (res == 1 ? "(fastest)" : res == 2 ? "(balanced)" : "(sharpest)"),
            "Frame skip: " + (skip ? "On" : "Off")
        };
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Graphics")
                .setItems(rows, (dialog, which) -> {
                    if (which == 0) prefs.edit().putInt("res", res % 3 + 1).apply();
                    else prefs.edit().putBoolean("skip", !skip).apply();
                    showGraphics();
                })
                .setPositiveButton("Done", null)
                .show();
    }

    private void showControls() {
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Controls")
                .setMessage("Left circle: Move\nX: Shoot\nB: Pass\nY: Skill\nA: Chip pass\nII: Pause")
                .setPositiveButton("Done", null)
                .show();
    }

    // Writes our settings to a small file that the emulator reads when it starts
    private String writeSettings() throws java.io.IOException {
        java.io.File file = new java.io.File(getFilesDir(), "my_settings.ini");
        boolean skip = prefs.getBoolean("skip", false);
        try (java.io.FileWriter out = new java.io.FileWriter(file)) {
            out.write("[Graphics]\n"
                    + "InternalResolution = " + prefs.getInt("res", 2) + "\n"
                    + "FrameSkip = " + (skip ? 1 : 0) + "\n"
                    + "AutoFrameSkip = " + (skip ? "True" : "False") + "\n"
                    + "[Control]\n"
                    + "ShowTouchControls = False\n");
        }
        return file.getAbsolutePath();
    }

    private void startGame() {
        String rom = prefs.getString("rom", null);
        if (rom == null) {
            chooseRom();
            return;
        }
        try {
            Intent game = new Intent(this, PpssppActivity.class);
            game.setAction(Intent.ACTION_VIEW);
            game.setData(Uri.parse(rom));
            game.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            game.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            game.putExtra(PpssppActivity.ARGS_EXTRA_KEY,
                    "--pause-menu-exit --appendconfig=" + writeSettings());
            startActivity(game);
        } catch (Exception e) {
            Toast.makeText(this, "Could not start. Choose the game file again.", Toast.LENGTH_LONG).show();
        }
    }
}
