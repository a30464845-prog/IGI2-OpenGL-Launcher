package com.igi2.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_FOLDER_CODE = 202;

    static {
        try {
            System.loadLibrary("winlator");
        } catch (UnsatisfiedLinkError ignored) {}
    }

    private ProgressBar progressBar;
    private TextView statusText, step1Badge, step2Badge, step3Badge;
    private Button btnStep1Install, btnStep2Folder, btnStep3Play;

    private FrameLayout gameScreenLayout;
    private TextView liveConsoleLog;
    private ScrollView consoleScroll;
    private Process gameProcess;

    private File imageFsDir, tmpDir, markerFile;
    private SharedPreferences prefs;
    private String gameFolderPath = "";
    private boolean isGameRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();

        prefs = getSharedPreferences("IGI2_PRO_LAUNCHER", MODE_PRIVATE);
        imageFsDir = new File(getFilesDir(), "imagefs");
        tmpDir = new File(imageFsDir, "tmp");
        markerFile = new File(imageFsDir, ".step1_done");
        gameFolderPath = prefs.getString("SAVED_GAME_DIR", "");

        checkStoragePermission();

        // Agar game already chal raha hai to game screen dikhao
        if (isGameRunning && gameScreenLayout != null) {
            setContentView(gameScreenLayout);
            return;
        }
        buildProfessionalLauncherUI();
    }

    private void hideSystemUI() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN);
    }

    private void checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception ignored) {}
        }
    }

    private boolean isStep1Saved() {
        boolean prefSaved = prefs.getBoolean("STEP1_SAVED", false);
        boolean dirHasFiles = imageFsDir.exists() && imageFsDir.list() != null && imageFsDir.list().length > 2;
        return (prefSaved || markerFile.exists()) && dirHasFiles;
    }

    private File getSavedIGI2Exe() {
        if (gameFolderPath == null || gameFolderPath.isEmpty()) return null;
        File dir = new File(gameFolderPath);
        if (!dir.exists() || !dir.isDirectory()) return null;
        File direct = new File(dir, "igi2.exe");
        if (direct.exists()) return direct;
        File[] list = dir.listFiles();
        if (list != null) {
            for (File f : list) {
                if (f.getName().equalsIgnoreCase("igi2.exe")) return f;
            }
        }
        return null;
    }

    private void buildProfessionalLauncherUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#070B08"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(36, 20, 36, 20);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(32, 24, 32, 24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#101912"));
        bg.setCornerRadius(20f);
        bg.setStroke(3, Color.parseColor("#2E7D32"));
        card.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("I.G.I 2 : COVERT STRIKE LAUNCHER");
        title.setTextColor(Color.parseColor("#4CAF50"));
        title.setTextSize(18.5f);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("OPPO A57 (3GB RAM) | BOX64 + LOW-RAM OPTIMIZED");
        sub.setTextColor(Color.parseColor("#81C784"));
        sub.setTextSize(10.5f);
        sub.setTypeface(Typeface.MONOSPACE);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 4, 0, 14);
        card.addView(sub);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        card.addView(progressBar);

        statusText = new TextView(this);
        statusText.setTextSize(11.5f);
        statusText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        statusText.setPadding(0, 6, 0, 12);
        card.addView(statusText);

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.setMargins(0, 4, 0, 12);

        step1Badge = makeStepLabel();
        card.addView(step1Badge);
        btnStep1Install = makeBtn("INSTALL ENGINE (WINE + BOX64)", "#1B5E20", "#4CAF50");
        btnStep1Install.setOnClickListener(v -> runStep1Installation());
        card.addView(btnStep1Install, btnLp);

        step2Badge = makeStepLabel();
        card.addView(step2Badge);
        btnStep2Folder = makeBtn("SELECT IGI 2 FOLDER (igi2.exe)", "#1A262B", "#4DD0E1");
        btnStep2Folder.setOnClickListener(v -> {
            if (!isStep1Saved()) {
                Toast.makeText(this, "Pehle Step 1 complete karein!", Toast.LENGTH_SHORT).show();
                return;
            }
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER_CODE);
        });
        card.addView(btnStep2Folder, btnLp);

        step3Badge = makeStepLabel();
        card.addView(step3Badge);
        btnStep3Play = makeBtn("LAUNCH IGI 2 (TOUCH CONTROLS)", "#2E7D32", "#A5D6A7");
        btnStep3Play.setOnClickListener(v -> {
            if (!isStep1Saved()) {
                Toast.makeText(this, "Pehle Step 1 complete karein!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (getSavedIGI2Exe() == null) {
                Toast.makeText(this, "Step 2 mein igi2.exe wala folder select karein!", Toast.LENGTH_LONG).show();
                return;
            }
            startDirectGameSession();
        });
        card.addView(btnStep3Play, btnLp);

        TextView resetBtn = new TextView(this);
        resetBtn.setText("[ Reset Saved Setup ]");
        resetBtn.setTextColor(Color.GRAY);
        resetBtn.setTextSize(10.5f);
        resetBtn.setTypeface(Typeface.MONOSPACE);
        resetBtn.setGravity(Gravity.CENTER);
        resetBtn.setPadding(0, 8, 0, 0);
        resetBtn.setOnClickListener(v -> {
            prefs.edit().clear().apply();
            if (markerFile.exists()) markerFile.delete();
            deleteRecursive(imageFsDir);
            gameFolderPath = "";
            updateProfessionalStates();
            Toast.makeText(this, "Setup Reset Ho Gaya!", Toast.LENGTH_SHORT).show();
        });
        card.addView(resetBtn);

        root.addView(card);
        scroll.addView(root);
        setContentView(scroll);
        updateProfessionalStates();
    }

    // FIX: Duplicate method hata kar ek clean method banaya
    private void updateProfessionalStates() {
        boolean s1 = isStep1Saved();
        File exe = getSavedIGI2Exe();
        boolean s2 = s1 && (exe != null);

        // Step 1 Badge
        if (s1) {
            step1Badge.setText("✅ STEP 1: ENGINE INSTALLED");
            step1Badge.setTextColor(Color.parseColor("#4CAF50"));
            btnStep1Install.setEnabled(false);
            btnStep1Install.setText("ENGINE READY");
        } else {
            step1Badge.setText("❌ STEP 1: INSTALL ENGINE");
            step1Badge.setTextColor(Color.RED);
            btnStep1Install.setEnabled(true);
        }

        // Step 2 Badge
        if (s2) {
            step2Badge.setText("✅ STEP 2: GAME FOLDER LINKED");
            step2Badge.setTextColor(Color.parseColor("#4CAF50"));
            btnStep2Folder.setText("CHANGE FOLDER");
        } else {
            step2Badge.setText("❌ STEP 2: SELECT GAME FOLDER");
            step2Badge.setTextColor(Color.RED);
        }

        // Step 3 Badge
        if (s2) {
            step3Badge.setText("✅ STEP 3: READY TO PLAY");
            step3Badge.setTextColor(Color.parseColor("#4CAF50"));
            btnStep3Play.setEnabled(true);
        } else {
            step3Badge.setText("🔒 STEP 3: LOCKED (Complete Step 2)");
            step3Badge.setTextColor(Color.GRAY);
            btnStep3Play.setEnabled(false);
        }

        progressBar.setProgress(s1 ? (s2 ? 100 : 50) : 0);
        statusText.setText(s1 ? (s2 ? "Ready! Touch controls active." : "Engine installed. Select game folder.") : "Please install engine first.");
    }

    private TextView makeStepLabel() {
        TextView t = new TextView(this);
        t.setTextSize(11f);
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setPadding(0, 4, 0, 4);
        return t;
    }

    private Button makeBtn(String txt, String bgHex, String strokeHex) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(12.5f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setPadding(18, 18, 18, 18);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(bgHex));
        g.setCornerRadius(12f);
        g.setStroke(2, Color.parseColor(strokeHex));
        b.setBackground(g);
        return b;
    }

    // --- Yahan se neeche wale methods missing the, maine add kiye hain ---

    private void runStep1Installation() {
        // Placeholder: Yahan tu apna extraction/installation logic daal
        // Jaise Zstd/XZ extract karna imageFs mein
        Toast.makeText(this, "Installing Engine... (Implement your extraction logic here)", Toast.LENGTH_SHORT).show();
        
        // Demo ke liye marker file bana rahe hain
        try {
            if (!imageFsDir.exists()) imageFsDir.mkdirs();
            markerFile.createNewFile();
            prefs.edit().putBoolean("STEP1_SAVED", true).apply();
            updateProfessionalStates();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // FIX: Ye method missing tha, iske bina game launch nahi hoga
    private void startDirectGameSession() {
        File exe = getSavedIGI2Exe();
        if (exe == null) return;

        isGameRunning = true;
        
        // 1. Game ke liye SurfaceView wala layout banao
        gameScreenLayout = new FrameLayout(this);
        SurfaceView surfaceView = new SurfaceView(this);
        gameScreenLayout.addView(surfaceView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // 2. Console log overlay (chhota sa)
        liveConsoleLog = new TextView(this);
        liveConsoleLog.setTextColor(Color.GREEN);
        liveConsoleLog.setTextSize(10);
        liveConsoleLog.setPadding(10, 10, 10, 10);
        FrameLayout.LayoutParams logParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 200);
        logParams.gravity = Gravity.BOTTOM;
        gameScreenLayout.addView(liveConsoleLog, logParams);

        setContentView(gameScreenLayout);
        hideSystemUI();

        // 3. Surface ready hone par game process start karo
        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                launchGameProcess(exe, holder.getSurface());
            }
            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}
            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {}
        });
    }

    private void launchGameProcess(File exe, android.view.Surface surface) {
        // Yahan actual command build karni hai.
        // 3GB RAM optimization: Box64 env vars set karo.
        try {
            ProcessBuilder pb = new ProcessBuilder();
            Map<String, String> env = pb.environment();
            
            // --- 3GB RAM / Performance Optimization ---
            env.put("BOX64_DYNAREC_BIGBLOCK", "2"); // Balanced
            env.put("BOX64_DYNAREC_STRONGMEM", "1"); // Stability
            env.put("BOX64_DYNAREC_SAFEFLAGS", "0"); // Speed
            env.put("MESA_GL_VERSION_OVERRIDE", "2.1"); // OpenGL 2.1 force karo
            env.put("MESA_EXTENSION_MAX_YEAR", "2003"); // Old games ke liye
            env.put("BOX64_NOBANNER", "1");
            
            // Command example (tujhe apne engine ke hisaab se path adjust karna hoga)
            // Ye sirf ek dummy command hai, actual wine/box64 command yahan aayegi
            pb.command("echo", "Launching IGI 2 with optimized settings...");
            pb.redirectErrorStream(true);
            
            gameProcess = pb.start();
            
            // Log reader thread
            new Thread(() -> {
                try {
                    java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(gameProcess.getInputStream()));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String l = line;
                        runOnUiThread(() -> {
                            if (liveConsoleLog != null) {
                                liveConsoleLog.append(l + "\n");
                                // Scroll to bottom
                                if (consoleScroll != null) consoleScroll.fullScroll(View.FOCUS_DOWN);
                            }
                        });
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
            
        } catch (Exception e) {
            e.printStackTrace();
            runOnUiThread(() -> Toast.makeText(this, "Launch Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            isGameRunning = false;
        }
    }

    private void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        fileOrDirectory.delete();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FOLDER_CODE && resultCode == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
            if (treeUri != null) {
                // Simplified path extraction (production mein proper handling chahiye)
                String path = treeUri.getPath();
                if (path != null && path.contains(":")) {
                    String extractedPath = path.split(":")[1];
                    gameFolderPath = Environment.getExternalStorageDirectory() + "/" + extractedPath;
                    prefs.edit().putString("SAVED_GAME_DIR", gameFolderPath).apply();
                    updateProfessionalStates();
                    Toast.makeText(this, "Folder Set: " + gameFolderPath, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (isGameRunning) {
            // Game chal raha hai to back button se exit mat hone do
            Toast.makeText(this, "Game is running. Press Home to minimize.", Toast.LENGTH_SHORT).show();
        } else {
            super.onBackPressed();
        }
    }
}
