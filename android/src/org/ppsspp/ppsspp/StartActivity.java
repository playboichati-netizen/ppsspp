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
    private TextView status, hint;
    private View dot;
    private final java.util.List<TextView> cards = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
		setTheme(android.R.style.Theme_Black_NoTitleBar_Fullscreen);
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
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT,
                new int[]{0xF00B1A12, 0x880B1A12, 0x00000000}));
        root.addView(shade);

        // Top left: game file status with a red or green circle
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(16), dp(10), dp(18), dp(10));
        pill.setBackground(box(0xEEFFFFFF, 30));
        dot = new View(this);
        LinearLayout.LayoutParams dotSize = new LinearLayout.LayoutParams(dp(12), dp(12));
        dotSize.rightMargin = dp(10);
        pill.addView(dot, dotSize);
        status = text("", 13, 0xFF0B1A12);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        status.setLetterSpacing(0.12f);
        pill.addView(status);
        root.addView(pill, place(-2, -2, Gravity.TOP | Gravity.LEFT));

        // Right side: title and menu
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(TITLE, 36, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC));
        title.setGravity(Gravity.RIGHT);
        menu.addView(title);
        View line = new View(this);
        line.setBackgroundColor(0xFFB6FF3B);
        LinearLayout.LayoutParams lineSize = new LinearLayout.LayoutParams(-1, dp(3));
        lineSize.bottomMargin = dp(14);
        menu.addView(line, lineSize);
        addCard(menu, "PLAY", true, v -> startGame());
        addCard(menu, "GAME FILE", false, v -> chooseRom());
        addCard(menu, "GRAPHICS", false, v -> showGraphics());
        addCard(menu, "CONTROLS", false, v -> showControls());
        root.addView(menu, place(dp(300), -2, Gravity.CENTER_VERTICAL | Gravity.RIGHT));

        // Bottom left: help text
        hint = text("", 14, Color.WHITE);
        hint.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(hint, place(-2, -2, Gravity.BOTTOM | Gravity.LEFT));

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

    private GradientDrawable box(int color, int corner) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(corner));
        return shape;
    }

    private FrameLayout.LayoutParams place(int width, int height, int gravity) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(width, height, gravity);
        p.setMargins(dp(32), dp(22), dp(32), dp(22));
        return p;
    }

    private void addCard(LinearLayout column, String label, boolean main, View.OnClickListener click) {
        TextView card = text(label, 20, Color.WHITE);
        card.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        card.setLetterSpacing(0.1f);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(22), 0, 0, 0);
        card.setOnClickListener(click);
        // The green highlight moves to whichever button you touch
        card.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) select(card);
            return false;
        });
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, dp(48));
        size.bottomMargin = dp(8);
        column.addView(card, size);
        cards.add(card);
        if (main) select(card); // PLAY is green at the start
    }

    private void select(TextView chosen) {
        for (TextView card : cards) {
            boolean on = card == chosen;
            card.setBackground(box(on ? 0xFFB6FF3B : 0x44FFFFFF, 6));
            card.setTextColor(on ? 0xFF0B1A12 : Color.WHITE);
        }
    }

    private void updateStatus() {
        boolean found = prefs.getString("rom", null) != null;
        status.setText(found ? "GAME FILE  \u00B7  READY" : "GAME FILE  \u00B7  NOT FOUND");
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(found ? 0xFF2EBD59 : 0xFFE53935);
        dot.setBackground(circle);
        hint.setText(found ? "Tap PLAY to start the match."
                : "No game file yet. Tap GAME FILE and choose your FIFA Street 2.");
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

    // Same as choosing "Skip for now": saves go in the app's own folder,
    // so the emulator never asks the player to create a PSP folder
    private void skipFolderSetup() throws java.io.IOException {
        java.io.File setting = new java.io.File(getFilesDir(), "memstick_dir.txt");
        if (setting.exists()) return;
        java.io.File data = getExternalFilesDir(null);
        if (data == null) data = getFilesDir();
        try (java.io.FileWriter out = new java.io.FileWriter(setting)) {
            out.write(data.getAbsolutePath());
        }
    }

    private void startGame() {
        String rom = prefs.getString("rom", null);
        if (rom == null) {
            new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle("Install game file")
                    .setMessage("Add your FIFA Street 2 file (.iso or .cso) to play.")
                    .setPositiveButton("Install", (dialog, which) -> chooseRom())
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        try {
            skipFolderSetup();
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
