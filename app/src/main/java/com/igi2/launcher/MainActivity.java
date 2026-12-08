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
import android.system.Os;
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
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.tukaani.xz.XZInputStream;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_FOLDER_CODE = 202;
    private static final String ENGINE_URL =
            "https://" + "github.com"
            + "/a30464845-prog/IGI2-OpenGL-Launcher/releases/download/v1.0-engine/imagefs.txz";

    private ProgressBar progressBar;
    private TextView statusText;
    private TextView gamePathText;
    private Button btnStep1Install;
    private Button btnStep2Folder;
    private Button btnStep3Play;

    private FrameLayout gameScreenLayout;
    private TextView liveConsoleLog;
    private Process gameProcess;
    private Process virglProcess;
    private Process xserverProcess;

    private File imageFsDir;
    private File markerFile;
    private SharedPreferences prefs;
    private String gameFolderPath = "";
    private boolean isGameRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();

        prefs = getSharedPreferences("IGI2_PC_ENGINE", MODE_PRIVATE);
        imageFsDir = new File(getFilesDir(), "imagefs");
        markerFile = new File(imageFsDir, ".engine_ready_v1");
        gameFolderPath = prefs.getString("igi2_dir", "/storage/emulated/0/Download/IGI2");

        checkStoragePermission();

        // Agar game pehle se background mein chal rahi hai to wapas usi screen par jayein
        if (isGameRunning && gameScreenLayout != null) {
            setContentView(gameScreenLayout);
            return;
        }

        // Agar Step 1 aur Folder pehle se ready hain to seedha game start karein
        if (isEngineInstalled() && findIGI2Exe() != null) {
            startDirectGameSession();
        } else {
            buildStepLauncherUI();
        }
    }

    private void checkStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (Exception ignored) {}
            }
        }
    }

    private boolean isEngineInstalled() {
        File wineBin = new File(imageFsDir, "usr/bin/wine");
        return (prefs.getBoolean("engine_installed_done", false) || markerFile.exists())
                && imageFsDir.exists() && wineBin.exists();
    }

    private File findIGI2Exe() {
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

    private void buildStepLauncherUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#080D09"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(40, 20, 40, 20);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 26, 36, 26);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#111B13"));
        bg.setCornerRadius(20f);
        bg.setStroke(3, Color.parseColor("#2E7D32"));
        card.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("PROJECT I.G.I 2 : COVERT STRIKE");
        title.setTextColor(Color.parseColor("#4CAF50"));
        title.setTextSize(19f);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("OPPO A57 (3GB RAM) | BACKGROUND KEEP-ALIVE + OPENGL 2");
        sub.setTextColor(Color.parseColor("#81C784"));
        sub.setTextSize(11f);
        sub.setTypeface(Typeface.MONOSPACE);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 4, 0, 16);
        card.addView(sub);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        card.addView(progressBar);

        statusText = new TextView(this);
        statusText.setTextSize(12f);
        statusText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        statusText.setPadding(0, 6, 0, 12);
        card.addView(statusText);

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.setMargins(0, 6, 0, 12);

        // STEP 1: ONE-TIME ENGINE INSTALL
        btnStep1Install = makeBtn("⬇ STEP 1: INSTALL BOX64 + WINE + OPENGL 2", "#1B5E20", "#4CAF50");
        btnStep1Install.setOnClickListener(v -> runOneTimeEngineInstall());
        card.addView(btnStep1Install, btnLp);

        // STEP 2: SELECT IGI 2 FOLDER
        gamePathText = new TextView(this);
        gamePathText.setTextColor(Color.parseColor("#A5D6A7"));
        gamePathText.setTextSize(11f);
        gamePathText.setTypeface(Typeface.MONOSPACE);
        card.addView(gamePathText);

        btnStep2Folder = makeBtn("📂 STEP 2: SELECT IGI 2 FOLDER (igi2.exe)", "#263238", "#80CBC4");
        btnStep2Folder.setOnClickListener(v -> {
            if (!isEngineInstalled()) {
                Toast.makeText(this, "Pehle Step 1 complete karein!", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            startActivityForResult(i, PICK_FOLDER_CODE);
        });
        card.addView(btnStep2Folder, btnLp);

        // STEP 3: PLAY IGI 2 (Unlocks immediately after Step 1!)
        btnStep3Play = makeBtn("▶ STEP 3: PLAY ORIGINAL IGI 2", "#2E7D32", "#A5D6A7");
        btnStep3Play.setOnClickListener(v -> {
            if (!isEngineInstalled()) {
                Toast.makeText(this, "Pehle Step 1 complete karein!", Toast.LENGTH_SHORT).show();
                return;
            }
            if (findIGI2Exe() == null) {
                Toast.makeText(this, "Pehle Step 2 par click karke igi2.exe wala folder select karein!", Toast.LENGTH_LONG).show();
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(i, PICK_FOLDER_CODE);
                return;
            }
            startDirectGameSession();
        });
        card.addView(btnStep3Play, btnLp);

        root.addView(card);
        scroll.addView(root);
        setContentView(scroll);

        refreshStepStates();
    }

    // Step 1 complete hote hi Step 2 aur Step 3 dono khul jayenge!
    private void refreshStepStates() {
        boolean step1Ok = isEngineInstalled();
        File exe = findIGI2Exe();

        if (step1Ok) {
            progressBar.setVisibility(View.GONE);
            btnStep1Install.setVisibility(View.GONE);
            statusText.setTextColor(Color.parseColor("#69F0AE"));
            statusText.setText("✔ STEP 1 COMPLETE! STEP 2 & STEP 3 UNLOCKED.");
        } else {
            progressBar.setVisibility(View.VISIBLE);
            progressBar.setProgress(0);
            btnStep1Install.setVisibility(View.VISIBLE);
            btnStep1Install.setEnabled(true);
            statusText.setTextColor(Color.parseColor("#FFD54F"));
            statusText.setText("🔒 PEHLE STEP 1 COMPLETE KAREIN (SIRF EK BAAR)");
        }

        // Step 2 aur Step 3 dono Step 1 complete hote hi khul jayenge
        btnStep2Folder.setEnabled(step1Ok);
        btnStep2Folder.setAlpha(step1Ok ? 1.0f : 0.4f);

        btnStep3Play.setEnabled(step1Ok);
        btnStep3Play.setAlpha(step1Ok ? 1.0f : 0.4f);

        if (exe != null) {
            gamePathText.setText("✔ GAME FOLDER READY: " + exe.getAbsolutePath());
            btnStep3Play.setText("▶ STEP 3: PLAY ORIGINAL IGI 2 (READY)");
        } else {
            gamePathText.setText(step1Ok
                    ? "📂 STEP 2: SELECT FOLDER WITH igi2.exe"
                    : "🔒 LOCKED UNTIL STEP 1");
            btnStep3Play.setText(step1Ok
                    ? "▶ STEP 3: PLAY IGI 2 (SELECT FOLDER FIRST)"
                    : "🔒 STEP 3: LOCKED");
        }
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

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == PICK_FOLDER_CODE && res == Activity.RESULT_OK && data != null && data.getData() != null) {
            String raw = data.getData().getPath();
            if (raw != null && raw.contains(":")) {
                String subPath = raw.substring(raw.indexOf(":") + 1);
                gameFolderPath = "/storage/emulated/0/" + subPath;
                prefs.edit().putString("igi2_dir", gameFolderPath).apply();
                refreshStepStates();
                if (findIGI2Exe() != null) {
                    Toast.makeText(this, "✔ igi2.exe Linked! Click Step 3 to Play.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "⚠ Is folder mein igi2.exe nahi mili!", Toast.LENGTH_LONG).show();
                }
            }
        }
    }

    private void runOneTimeEngineInstall() {
        if (isEngineInstalled()) {
            refreshStepStates();
            return;
        }
        btnStep1Install.setEnabled(false);

        new Thread(() -> {
            try {
                if (!imageFsDir.exists()) imageFsDir.mkdirs();

                File txzFile = new File("/storage/emulated/0/Download/imagefs.txz");
                boolean deleteAfter = false;

                if (txzFile.exists() && txzFile.length() > 50_000_000L) {
                    runOnUiThread(() -> {
                        progressBar.setProgress(45);
                        statusText.setText("EXTRACTING FROM DOWNLOAD FOLDER...");
                    });
                } else {
                    txzFile = new File(getCacheDir(), "imagefs.txz");
                    deleteAfter = true;

                    URL url = new URL(ENGINE_URL);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setInstanceFollowRedirects(true);
                    conn.connect();

                    int total = conn.getContentLength();
                    InputStream in = conn.getInputStream();
                    FileOutputStream out = new FileOutputStream(txzFile);
                    byte[] buf = new byte[16384];
                    int n;
                    long read = 0;

                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        read += n;
                        if (total > 0) {
                            int pct = (int) ((read * 45) / total);
                            runOnUiThread(() -> {
                                progressBar.setProgress(pct);
                                statusText.setText("DOWNLOADING ENGINE: " + (pct * 2) + "%");
                            });
                        }
                    }
                    out.close();
                    in.close();
                }

                FileInputStream checkFis = new FileInputStream(txzFile);
                byte[] magic = new byte[6];
                checkFis.read(magic);
                checkFis.close();

                if (magic[0] == '<') {
                    if (deleteAfter && txzFile.exists()) txzFile.delete();
                    throw new Exception("Put imagefs.txz inside Internal Storage/Download/");
                }

                FileInputStream fis = new FileInputStream(txzFile);
                InputStream decompressedIn;
                if ((magic[0] & 0xFF) == 0x28 && (magic[1] & 0xFF) == 0xB5
                        && (magic[2] & 0xFF) == 0x2F && (magic[3] & 0xFF) == 0xFD) {
                    decompressedIn = new ZstdInputStream(fis);
                } else {
                    decompressedIn = new XZInputStream(fis);
                }

                TarArchiveInputStream tarIn = new TarArchiveInputStream(decompressedIn);
                TarArchiveEntry entry;
                int count = 0;

                while ((entry = tarIn.getNextTarEntry()) != null) {
                    File outFile = new File(imageFsDir, entry.getName());
                    if (entry.isDirectory()) {
                        outFile.mkdirs();
                    } else {
                        outFile.getParentFile().mkdirs();
                        if (entry.isSymbolicLink()) {
                            try {
                                if (outFile.exists()) outFile.delete();
                                Os.symlink(entry.getLinkName(), outFile.getAbsolutePath());
                            } catch (Exception ignored) {}
                        } else {
                            FileOutputStream fos = new FileOutputStream(outFile);
                            byte[] b = new byte[16384];
                            int len;
                            while ((len = tarIn.read(b)) != -1) fos.write(b, 0, len);
                            fos.close();
                            if ((entry.getMode() & 0100) != 0) outFile.setExecutable(true, false);
                        }
                    }
                    count++;
                    if (count % 400 == 0) {
                        int p = Math.min(98, 50 + (count / 250));
                        runOnUiThread(() -> progressBar.setProgress(p));
                    }
                }
                tarIn.close();
                if (deleteAfter && txzFile.exists()) txzFile.delete();

                markerFile.createNewFile();
                prefs.edit().putBoolean("engine_installed_done", true).apply();

                runOnUiThread(() -> {
                    refreshStepStates();
                    Toast.makeText(this, "✔ Step 1 Complete! Step 2 aur Step 3 khul gaye hain.", Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    statusText.setText("ERROR: " + e.getMessage());
                    btnStep1Install.setEnabled(true);
                });
            }
        }).start();
    }

    private void startDirectGameSession() {
        File exeFile = findIGI2Exe();
        if (exeFile == null) {
            buildStepLauncherUI();
            return;
        }

        // Start Background Keep-Alive Foreground Service
        Intent serviceIntent = new Intent(this, GameKeepAliveService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        isGameRunning = true;
        gameScreenLayout = new FrameLayout(this);
        gameScreenLayout.setBackgroundColor(Color.BLACK);

        SurfaceView surface = new SurfaceView(this);
        surface.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                if (gameProcess == null) {
                    launchNativeProcesses(exeFile);
                }
            }
            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {}
            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {}
        });
        gameScreenLayout.addView(surface, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        liveConsoleLog = new TextView(this);
        liveConsoleLog.setTextColor(Color.parseColor("#69F0AE"));
        liveConsoleLog.setTextSize(10.5f);
        liveConsoleLog.setTypeface(Typeface.MONOSPACE);
        liveConsoleLog.setPadding(18, 14, 18, 14);
        liveConsoleLog.setText("IGI 2 BACKGROUND-SAFE ENGINE ACTIVE...\n");
        gameScreenLayout.addView(liveConsoleLog);

        View aimZone = new View(this);
        aimZone.setOnTouchListener(new View.OnTouchListener() {
            float lastX, lastY;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    lastX = event.getRawX();
                    lastY = event.getRawY();
                } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    int dx = (int) ((event.getRawX() - lastX) * 1.8f);
                    int dy = (int) ((event.getRawY() - lastY) * 1.8f);
                    lastX = event.getRawX();
                    lastY = event.getRawY();
                    sendXToolCommand("mousemove_relative -- " + dx + " " + dy);
                }
                return true;
            }
        });
        gameScreenLayout.addView(aimZone, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        addFullTacticalControlsOverlay();
        setContentView(gameScreenLayout);
    }

    private void appendLog(String line) {
        runOnUiThread(() -> {
            if (liveConsoleLog != null) {
                liveConsoleLog.append(line + "\n");
            }
        });
    }

    private void launchNativeProcesses(File exeFile) {
        new Thread(() -> {
            try {
                String nativeDir = getApplicationInfo().nativeLibraryDir;
                File box64 = new File(nativeDir, "libbox64.so");
                File virgl = new File(nativeDir, "libvirgl_test_server.so");
                File wine = new File(imageFsDir, "usr/bin/wine");

                if (!box64.exists()) {
                    appendLog("❌ ERROR: libbox64.so missing in jniLibs/arm64-v8a/");
                    return;
                }
                if (!wine.exists()) {
                    appendLog("❌ ERROR: usr/bin/wine missing in imagefs!");
                    return;
                }

                box64.setExecutable(true, false);
                wine.setExecutable(true, false);

                File xvfb = new File(imageFsDir, "usr/bin/Xvfb");
                if (xvfb.exists()) {
                    xvfb.setExecutable(true, false);
                    xserverProcess = new ProcessBuilder(xvfb.getAbsolutePath(), ":0", "-screen", "0", "800x600x24").start();
                    appendLog("✔ X11 Display (:0 800x600) Running");
                }

                if (virgl.exists()) {
                    virgl.setExecutable(true, false);
                    virglProcess = new ProcessBuilder(virgl.getAbsolutePath(), "--use-glx").start();
                    appendLog("✔ OpenGL 2.1 (VirGL) Server Running");
                }

                ProcessBuilder pb = new ProcessBuilder(
                        box64.getAbsolutePath(),
                        wine.getAbsolutePath(),
                        exeFile.getAbsolutePath()
                );

                Map<String, String> env = pb.environment();
                String rootPath = imageFsDir.getAbsolutePath();
                env.put("HOME", rootPath + "/home/xuser");
                env.put("WINEPREFIX", rootPath + "/home/xuser/.wine");
                env.put("PATH", rootPath + "/usr/bin:/system/bin");
                env.put("LD_LIBRARY_PATH", nativeDir + ":" + rootPath + "/usr/lib:" + rootPath + "/usr/lib/aarch64-linux-gnu");
                env.put("BOX64_LD_LIBRARY_PATH", rootPath + "/usr/lib/x86_64-linux-gnu:" + rootPath + "/usr/lib/i386-linux-gnu");
                env.put("GALLIUM_DRIVER", "virpipe");
                env.put("MESA_GL_VERSION_OVERRIDE", "2.1");
                env.put("BOX64_DYNAREC_FASTNAN", "1");
                env.put("BOX64_DYNAREC_BIGBLOCK", "1");
                env.put("DISPLAY", ":0");

                pb.directory(exeFile.getParentFile());
                pb.redirectErrorStream(true);
                gameProcess = pb.start();
                appendLog("▶ RUNNING IN BACKGROUND: " + exeFile.getName());

                BufferedReader reader = new BufferedReader(new InputStreamReader(gameProcess.getInputStream()));
                String outLine;
                int lines = 0;
                while ((outLine = reader.readLine()) != null && lines < 12) {
                    appendLog(outLine);
                    lines++;
                }

            } catch (Exception e) {
                appendLog("❌ LAUNCH FAILED: " + e.getMessage());
            }
        }).start();
    }

    private void addFullTacticalControlsOverlay() {
        FrameLayout leftPad = new FrameLayout(this);
        FrameLayout.LayoutParams lpLeft = new FrameLayout.LayoutParams(420, 420);
        lpLeft.gravity = Gravity.BOTTOM | Gravity.START;
        lpLeft.setMargins(30, 0, 0, 30);

        Button btnUp = makeCircleBtn("W", "#1C2820", "#4CAF50", 130, 20, 115);
        Button btnDown = makeCircleBtn("S", "#1C2820", "#4CAF50", 130, 260, 115);
        Button btnLeft = makeCircleBtn("A", "#1C2820", "#4CAF50", 10, 140, 115);
        Button btnRight = makeCircleBtn("D", "#1C2820", "#4CAF50", 250, 140, 115);
        Button btnLeanL = makeCircleBtn("Q", "#263238", "#80CBC4", 20, 20, 90);
        Button btnLeanR = makeCircleBtn("E", "#263238", "#80CBC4", 260, 20, 90);

        bindHoldKey(btnUp, "w");
        bindHoldKey(btnDown, "s");
        bindHoldKey(btnLeft, "a");
        bindHoldKey(btnRight, "d");
        bindHoldKey(btnLeanL, "q");
        bindHoldKey(btnLeanR, "e");

        leftPad.addView(btnUp); leftPad.addView(btnDown);
        leftPad.addView(btnLeft); leftPad.addView(btnRight);
        leftPad.addView(btnLeanL); leftPad.addView(btnLeanR);
        gameScreenLayout.addView(leftPad, lpLeft);

        FrameLayout rightPad = new FrameLayout(this);
        FrameLayout.LayoutParams lpRight = new FrameLayout.LayoutParams(480, 420);
        lpRight.gravity = Gravity.BOTTOM | Gravity.END;
        lpRight.setMargins(0, 0, 30, 30);

        Button btnFire = makeCircleBtn("FIRE", "#C62828", "#FFFFFF", 300, 180, 155);
        Button btnScope = makeCircleBtn("SCOPE", "#1565C0", "#90CAF9", 160, 70, 115);
        Button btnReload = makeCircleBtn("RELOAD", "#EF6C00", "#FFCC80", 310, 35, 115);
        Button btnJump = makeCircleBtn("JUMP", "#2E7D32", "#A5D6A7", 150, 270, 110);
        Button btnCrouch = makeCircleBtn("CROUCH", "#4527A0", "#B39DDB", 20, 190, 110);
        Button btnBinoc = makeCircleBtn("BINOC", "#00695C", "#80CBC4", 20, 60, 100);

        btnFire.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1f); sendXToolCommand("mousedown 1");
            } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.72f); sendXToolCommand("mouseup 1");
            }
            return true;
        });

        btnScope.setOnClickListener(v -> sendXToolCommand("click 3"));
        btnReload.setOnClickListener(v -> sendXToolCommand("key r"));
        btnJump.setOnClickListener(v -> sendXToolCommand("key space"));
        btnCrouch.setOnClickListener(v -> sendXToolCommand("key c"));
        btnBinoc.setOnClickListener(v -> sendXToolCommand("key b"));

        rightPad.addView(btnFire); rightPad.addView(btnScope);
        rightPad.addView(btnReload); rightPad.addView(btnJump);
        rightPad.addView(btnCrouch); rightPad.addView(btnBinoc);
        gameScreenLayout.addView(rightPad, lpRight);
    }

    private Button makeCircleBtn(String label, String bgHex, String borderHex, int left, int top, int size) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setAlpha(0.72f);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(bgHex));
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(3, Color.parseColor(borderHex));
        b.setBackground(g);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.leftMargin = left;
        lp.topMargin = top;
        b.setLayoutParams(lp);
        return b;
    }

    private void bindHoldKey(Button btn, String keyName) {
        btn.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1f); sendXToolCommand("keydown " + keyName);
            } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.72f); sendXToolCommand("keyup " + keyName);
            }
            return true;
        });
    }

    private void sendXToolCommand(String cmd) {
        new Thread(() -> {
            try {
                File xdotool = new File(imageFsDir, "usr/bin/xdotool");
                if (xdotool.exists()) {
                    new ProcessBuilder("/system/bin/sh", "-c",
                            "DISPLAY=:0 " + xdotool.getAbsolutePath() + " " + cmd).start();
                }
            } catch (Exception ignored) {}
        }).start();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Notification par tap karke wapas aane par chal rahi game ko dubara dikhayein
        if (isGameRunning && gameScreenLayout != null) {
            setContentView(gameScreenLayout);
        }
    }

    @Override
    public void onBackPressed() {
        if (isGameRunning) {
            // Back button dabane par engine stop karke launcher menu mein aayein
            isGameRunning = false;
            stopService(new Intent(this, GameKeepAliveService.class));
            if (gameProcess != null) { gameProcess.destroy(); gameProcess = null; }
            if (virglProcess != null) { virglProcess.destroy(); virglProcess = null; }
            if (xserverProcess != null) { xserverProcess.destroy(); xserverProcess = null; }
            gameScreenLayout = null;
            buildStepLauncherUI();
        } else {
            super.onBackPressed();
        }
    }

    private void hideSystemUI() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN);
    }
}
