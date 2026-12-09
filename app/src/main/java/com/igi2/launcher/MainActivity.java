package com.igi2.launcher;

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
import android.view.MotionEvent;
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

import com.github.luben.zstd.ZstdInputStream;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_FOLDER_CODE = 202;
    private static final int PICK_ARCHIVE_CODE = 203;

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
    private Process gameProcess;

    private File imageFsDir, tmpDir, markerFile;
    private SharedPreferences prefs;
    private String gameFolderPath = "";
    private boolean isGameRunning = false;
    private volatile boolean isInstalling = false;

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

    // ============================================================
    // ✅ LAUNCHER UI
    // ============================================================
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
        statusText.setTextColor(Color.parseColor("#FFC107"));
        card.addView(statusText);

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.setMargins(0, 4, 0, 12);

        // --- STEP 1 ---
        step1Badge = makeStepLabel();
        card.addView(step1Badge);
        btnStep1Install = makeBtn("INSTALL ENGINE (PICK imagefs.txz)", "#1B5E20", "#4CAF50");
        btnStep1Install.setOnClickListener(v -> runStep1Installation());
        card.addView(btnStep1Install, btnLp);

        // --- STEP 2 ---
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

        // --- STEP 3 ---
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
            if (isInstalling) {
                Toast.makeText(this, "Install chal raha hai, ruko!", Toast.LENGTH_SHORT).show();
                return;
            }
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

    // ============================================================
    // ✅ STEP 1: USER SE imagefs.txz PICK KARWAO
    // ============================================================
    private void runStep1Installation() {
        if (isInstalling) {
            Toast.makeText(this, "Install already chal raha hai!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isStep1Saved()) {
            Toast.makeText(this, "Engine already installed!", Toast.LENGTH_SHORT).show();
            return;
        }

        // File picker kholo — user Download folder se imagefs.txz select karega
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, PICK_ARCHIVE_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "File picker open nahi hua: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ============================================================
    // ✅ INSTALL FROM PICKED URI
    // ============================================================
    private void installFromUri(Uri archiveUri) {
        isInstalling = true;
        btnStep1Install.setEnabled(false);
        btnStep1Install.setText("INSTALLING... PLEASE WAIT");
        btnStep2Folder.setEnabled(false);
        btnStep3Play.setEnabled(false);
        progressBar.setProgress(0);
        updateProgress(0, "Reading selected archive...");

        new Thread(() -> {
            try {
                if (!imageFsDir.exists()) imageFsDir.mkdirs();
                if (!tmpDir.exists()) tmpDir.mkdirs();

                // --- URI se archive copy karo ---
                updateProgress(5, "Copying imagefs.txz...");
                File archive = new File(tmpDir, "imagefs.txz");
                if (archive.exists()) archive.delete();

                InputStream in = getContentResolver().openInputStream(archiveUri);
                if (in == null) throw new Exception("Archive open nahi hui");
                FileOutputStream out = new FileOutputStream(archive);
                byte[] buf = new byte[8192];
                int len;
                long total = 0;
                while ((len = in.read(buf)) != -1) {
                    out.write(buf, 0, len);
                    total += len;
                }
                out.close();
                in.close();

                if (archive.length() < 1024) throw new Exception("Archive khali hai");
                updateProgress(20, "Archive copied (" + (archive.length() / 1024 / 1024) + " MB)");
                Thread.sleep(300);

                // --- Extract ---
                updateProgress(25, "Extracting imagefs.txz...");
                extractArchive(archive, imageFsDir);
                archive.delete();

                // --- Permissions ---
                updateProgress(85, "Setting executable permissions...");
                setExecutablePermissions(imageFsDir);
                Thread.sleep(300);

                // --- Verify ---
                updateProgress(92, "Verifying engine binaries...");
                File wineBin = findFileRecursive(imageFsDir, "wine");
                File box64Bin = findFileRecursive(imageFsDir, "box64");

                if (wineBin == null || box64Bin == null) {
                    throw new Exception("Extraction ke baad wine/box64 nahi mile. Archive structure check karo.");
                }

                markerFile.createNewFile();
                prefs.edit().putBoolean("STEP1_SAVED", true).apply();
                updateProgress(100, "✅ Engine installed! wine=" + wineBin.getName() + " box64=" + box64Bin.getName());

                runOnUiThread(() -> {
                    statusText.setTextColor(Color.parseColor("#4CAF50"));
                    Toast.makeText(this, "Engine install ho gaya!", Toast.LENGTH_LONG).show();
                    isInstalling = false;
                    updateProfessionalStates();
                });

            } catch (Exception e) {
                e.printStackTrace();
                final String err = (e.getMessage() == null) ? e.toString() : e.getMessage();
                runOnUiThread(() -> {
                    isInstalling = false;
                    progressBar.setProgress(0);
                    statusText.setTextColor(Color.RED);
                    statusText.setText("❌ Install fail: " + err);
                    btnStep1Install.setEnabled(true);
                    btnStep1Install.setText("RETRY ENGINE INSTALL");
                    btnStep2Folder.setEnabled(true);
                    Toast.makeText(this, "Install fail: " + err, Toast.LENGTH_LONG).show();
                    updateProfessionalStates();
                });
            }
        }).start();
    }

    private void updateProgress(int percent, String message) {
        runOnUiThread(() -> {
            progressBar.setProgress(percent);
            statusText.setText(message);
            statusText.setTextColor(percent >= 100
                    ? Color.parseColor("#4CAF50")
                    : Color.parseColor("#FFC107"));
        });
    }

    // ============================================================
    // ✅ EXTRACTION (XZ + TAR)
    // ============================================================
    private void extractArchive(File archive, File targetDir) throws Exception {
        if (!targetDir.exists()) targetDir.mkdirs();
        InputStream fileIn = new FileInputStream(archive);
        InputStream decompressed;

        FileInputStream probe = new FileInputStream(archive);
        byte[] magic = new byte[6];
        int read = probe.read(magic);
        probe.close();

        // XZ magic bytes: FD 37 7A 58 5A 00
        if (read >= 4 && (magic[0] & 0xFF) == 0xFD && (magic[1] & 0xFF) == 0x37
                && (magic[2] & 0xFF) == 0x7A && (magic[3] & 0xFF) == 0x58) {
            decompressed = new XZInputStream(fileIn);
        } else if (read >= 4 && (magic[0] & 0xFF) == 0x28 && (magic[1] & 0xFF) == 0xB5
                && (magic[2] & 0xFF) == 0x2F && (magic[3] & 0xFF) == 0xFD) {
            decompressed = new ZstdInputStream(fileIn);
        } else {
            decompressed = fileIn;
        }

        TarArchiveInputStream tarIn = new TarArchiveInputStream(
                new BufferedInputStream(decompressed));
        TarArchiveEntry entry;
        int count = 0;
        while ((entry = tarIn.getNextTarEntry()) != null) {
            File outFile = new File(targetDir, entry.getName());
            if (!outFile.getCanonicalPath().startsWith(targetDir.getCanonicalPath())) {
                continue;
            }
            if (entry.isDirectory()) {
                outFile.mkdirs();
            } else {
                outFile.getParentFile().mkdirs();
                FileOutputStream fos = new FileOutputStream(outFile);
                byte[] buf = new byte[8192];
                int len;
                while ((len = tarIn.read(buf)) != -1) fos.write(buf, 0, len);
                fos.close();
                if ((entry.getMode() & 0111) != 0) {
                    outFile.setExecutable(true, false);
                }
            }
            count++;
            if (count % 50 == 0) {
                int p = 25 + Math.min(55, count / 20);
                updateProgress(p, "Extracting... " + count + " files");
            }
        }
        tarIn.close();
    }

    private void setExecutablePermissions(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) {
                setExecutablePermissions(f);
            } else {
                String n = f.getName().toLowerCase();
                if (n.equals("wine") || n.equals("wine64") || n.equals("box64")
                        || n.endsWith(".sh") || n.endsWith(".so")) {
                    f.setExecutable(true, false);
                }
            }
        }
    }

    // ============================================================
    // ✅ STEP 3: GAME LAUNCH
    // ============================================================
    private void startDirectGameSession() {
        File exe = getSavedIGI2Exe();
        if (exe == null) return;

        isGameRunning = true;

        gameScreenLayout = new FrameLayout(this);
        SurfaceView surfaceView = new SurfaceView(this);
        gameScreenLayout.addView(surfaceView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        addTouchControls(gameScreenLayout);

        liveConsoleLog = new TextView(this);
        liveConsoleLog.setTextColor(Color.GREEN);
        liveConsoleLog.setTextSize(10);
        liveConsoleLog.setPadding(16, 16, 16, 16);
        liveConsoleLog.setBackgroundColor(Color.argb(180, 0, 0, 0));
        FrameLayout.LayoutParams logParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 300);
        logParams.gravity = Gravity.BOTTOM;
        gameScreenLayout.addView(liveConsoleLog, logParams);

        setContentView(gameScreenLayout);
        hideSystemUI();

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

    private void addTouchControls(FrameLayout parent) {
        LinearLayout dpad = new LinearLayout(this);
        dpad.setOrientation(LinearLayout.VERTICAL);
        dpad.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams dpadParams = new FrameLayout.LayoutParams(300, 300);
        dpadParams.gravity = Gravity.BOTTOM | Gravity.START;
        dpadParams.setMargins(40, 0, 0, 40);

        Button btnUp = makeControlBtn("▲");
        Button btnDown = makeControlBtn("▼");
        Button btnLeft = makeControlBtn("◀");
        Button btnRight = makeControlBtn("▶");

        LinearLayout row1 = new LinearLayout(this); row1.setGravity(Gravity.CENTER); row1.addView(btnUp);
        LinearLayout row2 = new LinearLayout(this); row2.setGravity(Gravity.CENTER);
        row2.addView(btnLeft); row2.addView(btnRight);
        LinearLayout row3 = new LinearLayout(this); row3.setGravity(Gravity.CENTER); row3.addView(btnDown);
        dpad.addView(row1); dpad.addView(row2); dpad.addView(row3);

        parent.addView(dpad, dpadParams);

        Button btnFire = makeControlBtn("FIRE");
        FrameLayout.LayoutParams fireParams = new FrameLayout.LayoutParams(180, 180);
        fireParams.gravity = Gravity.BOTTOM | Gravity.END;
        fireParams.setMargins(0, 0, 60, 60);
        parent.addView(btnFire, fireParams);

        Button btnReload = makeControlBtn("R");
        FrameLayout.LayoutParams reloadParams = new FrameLayout.LayoutParams(110, 110);
        reloadParams.gravity = Gravity.BOTTOM | Gravity.END;
        reloadParams.setMargins(0, 0, 240, 240);
        parent.addView(btnReload, reloadParams);

        View.OnTouchListener dummy = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(0.5f);
                if (liveConsoleLog != null) liveConsoleLog.append("[Touch] " + v.getTag() + "\n");
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(1f);
            }
            return true;
        };
        btnUp.setTag("UP"); btnUp.setOnTouchListener(dummy);
        btnDown.setTag("DOWN"); btnDown.setOnTouchListener(dummy);
        btnLeft.setTag("LEFT"); btnLeft.setOnTouchListener(dummy);
        btnRight.setTag("RIGHT"); btnRight.setOnTouchListener(dummy);
        btnFire.setTag("FIRE"); btnFire.setOnTouchListener(dummy);
        btnReload.setTag("RELOAD"); btnReload.setOnTouchListener(dummy);
    }

    private Button makeControlBtn(String txt) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(120, 0, 0, 0));
        g.setCornerRadius(60f);
        g.setStroke(3, Color.argb(200, 76, 175, 80));
        b.setBackground(g);
        return b;
    }

    private void launchGameProcess(File exe, android.view.Surface surface) {
        try {
            ProcessBuilder pb = new ProcessBuilder();
            Map<String, String> env = pb.environment();

            env.put("MESA_GL_VERSION_OVERRIDE", "2.1");
            env.put("MESA_EXTENSION_MAX_YEAR", "2003");
            env.put("BOX64_DYNAREC_BIGBLOCK", "0");
            env.put("BOX64_DYNAREC_STRONGMEM", "1");
            env.put("BOX64_DYNAREC_SAFEFLAGS", "0");
            env.put("WINEDEBUG", "-all");
            env.put("BOX64_NOBANNER", "1");

            File wineBin = findFileRecursive(imageFsDir, "wine");
            File box64Bin = findFileRecursive(imageFsDir, "box64");
            File winePrefix = new File(imageFsDir, "prefix");

            if (liveConsoleLog != null) {
                liveConsoleLog.append("=== ENGINE DETECTION ===\n");
                liveConsoleLog.append("wine: " + (wineBin != null ? wineBin.getAbsolutePath() : "NOT FOUND") + "\n");
                liveConsoleLog.append("box64: " + (box64Bin != null ? box64Bin.getAbsolutePath() : "NOT FOUND") + "\n");
            }

            if (wineBin != null && box64Bin != null && wineBin.canExecute() && box64Bin.canExecute()) {
                pb.command(box64Bin.getAbsolutePath(),
                        wineBin.getAbsolutePath(),
                        exe.getAbsolutePath());
                if (!winePrefix.exists()) winePrefix.mkdirs();
                env.put("WINEPREFIX", winePrefix.getAbsolutePath());
                if (liveConsoleLog != null) liveConsoleLog.append("✅ Launching IGI 2...\n");
            } else {
                if (liveConsoleLog != null) {
                    liveConsoleLog.append("❌ Engine binaries not found ya non-executable\n");
                    listFilesRecursive(imageFsDir, "");
                }
                return;
            }
            pb.redirectErrorStream(true);

            gameProcess = pb.start();

            new Thread(() -> {
                try {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(gameProcess.getInputStream()));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        final String l = line;
                        runOnUiThread(() -> {
                            if (liveConsoleLog != null) liveConsoleLog.append(l + "\n");
                        });
                    }
                } catch (Exception ignored) {}
            }).start();

        } catch (Exception e) {
            e.printStackTrace();
            final String err = e.getMessage();
            runOnUiThread(() -> Toast.makeText(this, "Launch Error: " + err, Toast.LENGTH_LONG).show());
            isGameRunning = false;
        }
    }

    private File findFileRecursive(File dir, String name) {
        if (dir == null || !dir.exists()) return null;
        List<File> candidates = new ArrayList<>();
        collectFilesRecursive(dir, name, candidates);
        for (File f : candidates) {
            if (f.canExecute()) return f;
        }
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    private void collectFilesRecursive(File dir, String name, List<File> out) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isFile() && f.getName().equals(name)) {
                out.add(f);
            } else if (f.isDirectory()) {
                collectFilesRecursive(f, name, out);
            }
        }
    }

    private void listFilesRecursive(File dir, String indent) {
        if (dir == null || !dir.exists()) {
            if (liveConsoleLog != null) liveConsoleLog.append(indent + "[MISSING]\n");
            return;
        }
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (liveConsoleLog != null) {
                liveConsoleLog.append(indent + (f.isDirectory() ? "[D] " : "[F] ")
                        + f.getName() + (f.isFile() ? " (" + f.length() + "b)" : "") + "\n");
            }
            if (f.isDirectory()) listFilesRecursive(f, indent + "  ");
        }
    }

    // ============================================================
    // ✅ STATE UPDATE
    // ============================================================
    private void updateProfessionalStates() {
        boolean s1 = isStep1Saved();
        File exe = getSavedIGI2Exe();
        boolean s2 = s1 && (exe != null);

        if (s1) {
            step1Badge.setText("✅ STEP 1: ENGINE INSTALLED");
            step1Badge.setTextColor(Color.parseColor("#4CAF50"));
            btnStep1Install.setEnabled(false);
            btnStep1Install.setText("ENGINE READY");
        } else if (isInstalling) {
            step1Badge.setText("⏳ STEP 1: INSTALLING...");
            step1Badge.setTextColor(Color.parseColor("#FFC107"));
            btnStep1Install.setEnabled(false);
            btnStep1Install.setText("INSTALLING... PLEASE WAIT");
        } else {
            step1Badge.setText("❌ STEP 1: INSTALL ENGINE");
            step1Badge.setTextColor(Color.RED);
            btnStep1Install.setEnabled(true);
            if (btnStep1Install.getText().toString().contains("RETRY")) {
                btnStep1Install.setText("RETRY ENGINE INSTALL");
            } else {
                btnStep1Install.setText("INSTALL ENGINE (PICK imagefs.txz)");
            }
        }

        if (s1) {
            step2Badge.setText(s2 ? "✅ STEP 2: GAME FOLDER LINKED" : "❌ STEP 2: SELECT GAME FOLDER");
            step2Badge.setTextColor(s2 ? Color.parseColor("#4CAF50") : Color.RED);
            btnStep2Folder.setText(s2 ? "CHANGE FOLDER" : "SELECT IGI 2 FOLDER (igi2.exe)");
            btnStep2Folder.setEnabled(true);
            btnStep2Folder.setClickable(true);
            btnStep2Folder.setAlpha(1f);
            btnStep2Folder.bringToFront();
        } else {
            step2Badge.setText("🔒 STEP 2: LOCKED (Complete Step 1)");
            step2Badge.setTextColor(Color.GRAY);
            btnStep2Folder.setText("SELECT IGI 2 FOLDER (igi2.exe)");
            btnStep2Folder.setEnabled(false);
            btnStep2Folder.setClickable(false);
            btnStep2Folder.setAlpha(0.5f);
        }

        if (s2) {
            step3Badge.setText("✅ STEP 3: READY TO PLAY");
            step3Badge.setTextColor(Color.parseColor("#4CAF50"));
            btnStep3Play.setEnabled(true);
        } else {
            step3Badge.setText("🔒 STEP 3: LOCKED (Complete Step 2)");
            step3Badge.setTextColor(Color.GRAY);
            btnStep3Play.setEnabled(false);
        }

        if (!isInstalling) {
            progressBar.setProgress(s1 ? (s2 ? 100 : 50) : 0);
            if (s1) {
                statusText.setText(s2 ? "Ready! Touch controls active." : "Engine installed. Select game folder.");
                statusText.setTextColor(Color.parseColor("#81C784"));
            } else {
                statusText.setText("Please install engine first.");
                statusText.setTextColor(Color.GRAY);
            }
        }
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

    private void deleteRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursive(child);
            }
        }
        fileOrDirectory.delete();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // Step 1: imagefs.txz pick
        if (requestCode == PICK_ARCHIVE_CODE && resultCode == RESULT_OK && data != null) {
            Uri archiveUri = data.getData();
            if (archiveUri != null) installFromUri(archiveUri);
            return;
        }

        // Step 2: game folder pick
        if (requestCode == PICK_FOLDER_CODE && resultCode == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
            if (treeUri != null) {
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
            Toast.makeText(this, "Game is running. Press Home to minimize.", Toast.LENGTH_SHORT).show();
        } else if (isInstalling) {
            Toast.makeText(this, "Install chal raha hai, please wait!", Toast.LENGTH_SHORT).show();
        } else {
            super.onBackPressed();
        }
    }
}
