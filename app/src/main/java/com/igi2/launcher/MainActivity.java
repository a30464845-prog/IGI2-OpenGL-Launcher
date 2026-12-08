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
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.github.luben.zstd.ZstdInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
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
            + "IGI2-OpenGL-Launcher/releases/download/v1.0-engine/imagefs.txz";

    private ProgressBar progressBar;
    private TextView statusText;
    private TextView gamePathText;
    private Spinner driverSpinner;
    private Button btnInstall;
    private Button btnLaunch;
    private File imageFsDir;
    private File markerFile;
    private SharedPreferences prefs;
    private String gameFolderPath = "";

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
        buildTacticalUI();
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

    private boolean isEnginePermanentlyInstalled() {
        boolean flagSaved = prefs.getBoolean("engine_installed_done", false);
        File wineBin = new File(imageFsDir, "usr/bin/wine");
        return (flagSaved || markerFile.exists()) && imageFsDir.exists() && wineBin.exists();
    }

    private void buildTacticalUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#080D09"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(45, 25, 45, 25);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(40, 30, 40, 30);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#111B13"));
        bg.setCornerRadius(20f);
        bg.setStroke(3, Color.parseColor("#2E7D32"));
        card.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("PROJECT I.G.I 2 : COVERT STRIKE");
        title.setTextColor(Color.parseColor("#4CAF50"));
        title.setTextSize(20f);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("OPPO A57 (3GB RAM) | PERMANENT ENGINE + OPENGL 2");
        sub.setTextColor(Color.parseColor("#81C784"));
        sub.setTextSize(11f);
        sub.setTypeface(Typeface.MONOSPACE);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 6, 0, 20);
        card.addView(sub);

        TextView drvLbl = new TextView(this);
        drvLbl.setText("GRAPHICS DRIVER (OPPO A57 3GB RAM):");
        drvLbl.setTextColor(Color.LTGRAY);
        drvLbl.setTextSize(12f);
        drvLbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        card.addView(drvLbl);

        driverSpinner = new Spinner(this);
        String[] drivers = {
            "OpenGL 2.1 (VirGL + WineD3D) - Smooth 3GB RAM",
            "OpenGL 3.0 Hardware Accelerated",
            "Software LLVMpipe (Safe Mode)"
        };
        driverSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, drivers));
        driverSpinner.setBackgroundColor(Color.parseColor("#1B281E"));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        spLp.setMargins(0, 8, 0, 16);
        card.addView(driverSpinner, spLp);

        boolean ready = isEnginePermanentlyInstalled();

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(ready ? 100 : 0);
        if (ready) progressBar.setVisibility(View.GONE);
        card.addView(progressBar);

        statusText = new TextView(this);
        statusText.setTextColor(ready ? Color.parseColor("#69F0AE") : Color.parseColor("#FFD54F"));
        statusText.setTextSize(12f);
        statusText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        statusText.setPadding(0, 6, 0, 14);
        statusText.setText(ready
                ? "✔ ENGINE ALREADY INSTALLED (NO RE-INSTALL NEEDED)"
                : "⚠ ONE-TIME SETUP: INSTALL ENGINE (104 MB)");
        card.addView(statusText);

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.setMargins(0, 8, 0, 14);

        btnInstall = makeBtn(
                ready ? "✔ WINE + BOX64 + OPENGL 2 READY" : "⬇ INSTALL ENGINE (ONLY 1 TIME - 104 MB)",
                ready ? "#1B3B22" : "#1B5E20",
                "#4CAF50");
        if (ready) {
            btnInstall.setVisibility(View.GONE);
        } else {
            btnInstall.setOnClickListener(v -> startOneTimeInstall());
        }
        card.addView(btnInstall, btnLp);

        gamePathText = new TextView(this);
        gamePathText.setTextColor(Color.parseColor("#A5D6A7"));
        gamePathText.setTextSize(11f);
        gamePathText.setTypeface(Typeface.MONOSPACE);
        gamePathText.setText("GAME FOLDER: " + gameFolderPath);
        card.addView(gamePathText);

        Button btnPick = makeBtn("📂 SELECT PC IGI 2 FOLDER (igi2.exe)", "#263238", "#80CBC4");
        btnPick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            startActivityForResult(i, PICK_FOLDER_CODE);
        });
        card.addView(btnPick, btnLp);

        btnLaunch = makeBtn("▶ PLAY ORIGINAL IGI 2 (OPENGL 2)", "#2E7D32", "#A5D6A7");
        btnLaunch.setOnClickListener(v -> launchOriginalIGI2());
        card.addView(btnLaunch, btnLp);

        root.addView(card);
        scroll.addView(root);
        setContentView(scroll);
    }

    private Button makeBtn(String txt, String bgHex, String strokeHex) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setPadding(20, 20, 20, 20);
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
                gamePathText.setText("GAME FOLDER: " + gameFolderPath);
                Toast.makeText(this, "Folder Saved Permanently!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startOneTimeInstall() {
        if (isEnginePermanentlyInstalled()) return;
        btnInstall.setEnabled(false);

        new Thread(() -> {
            try {
                if (!imageFsDir.exists()) imageFsDir.mkdirs();

                File txzFile = new File("/storage/emulated/0/Download/imagefs.txz");
                boolean deleteAfter = false;

                if (txzFile.exists() && txzFile.length() > 50_000_000L) {
                    runOnUiThread(() -> {
                        progressBar.setProgress(50);
                        statusText.setText("FOUND OFFLINE FILE IN DOWNLOAD! EXTRACTING...");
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
                            int pct = (int) ((read * 50) / total);
                            runOnUiThread(() -> {
                                progressBar.setProgress(pct);
                                statusText.setText("ONE-TIME DOWNLOAD: " + (pct * 2) + "%");
                            });
                        }
                    }
                    out.close();
                    in.close();
                }

                // Auto-detect XZ vs Zstandard (.zst) vs HTML error page
                FileInputStream checkFis = new FileInputStream(txzFile);
                byte[] magic = new byte[6];
                checkFis.read(magic);
                checkFis.close();

                if (magic[0] == '<') {
                    if (deleteAfter && txzFile.exists()) txzFile.delete();
                    throw new Exception("HTML page received! Put imagefs.txz inside Internal Storage/Download/");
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
                        int p = Math.min(98, 55 + (count / 250));
                        runOnUiThread(() -> progressBar.setProgress(p));
                    }
                }
                tarIn.close();
                if (deleteAfter && txzFile.exists()) txzFile.delete();

                markerFile.createNewFile();
                prefs.edit().putBoolean("engine_installed_done", true).apply();

                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnInstall.setVisibility(View.GONE);
                    statusText.setTextColor(Color.parseColor("#69F0AE"));
                    statusText.setText("✔ ENGINE INSTALLED PERMANENTLY! READY TO PLAY");
                    Toast.makeText(this, "Setup Complete! Ab dobara install nahi karna padega.", Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    statusText.setText("ERROR: " + e.getMessage());
                    btnInstall.setEnabled(true);
                });
            }
        }).start();
    }

    private void launchOriginalIGI2() {
        if (!isEnginePermanentlyInstalled()) {
            Toast.makeText(this, "Pehle upar wale button se 1-time engine install karein!", Toast.LENGTH_LONG).show();
            return;
        }

        File gameDir = new File(gameFolderPath);
        File exeFile = new File(gameDir, "igi2.exe");
        if (!exeFile.exists()) {
            File[] files = gameDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.getName().equalsIgnoreCase("igi2.exe")) {
                        exeFile = f;
                        break;
                    }
                }
            }
        }

        if (!exeFile.exists()) {
            statusText.setText("ERROR: igi2.exe not found in " + gameFolderPath);
            Toast.makeText(this, "Selected folder mein igi2.exe nahi mili!", Toast.LENGTH_LONG).show();
            return;
        }

        try {
            String nativeDir = getApplicationInfo().nativeLibraryDir;
            File box64 = new File(nativeDir, "libbox64.so");
            File virgl = new File(nativeDir, "libvirgl_test_server.so");

            if (!box64.exists()) {
                statusText.setText("MISSING LIBS: Upload .so files to jniLibs/arm64-v8a/");
                return;
            }

            if (virgl.exists()) {
                new ProcessBuilder(virgl.getAbsolutePath(), "--use-glx").start();
            }

            ProcessBuilder pb = new ProcessBuilder(
                    box64.getAbsolutePath(),
                    new File(imageFsDir, "usr/bin/wine").getAbsolutePath(),
                    exeFile.getAbsolutePath()
            );

            Map<String, String> env = pb.environment();
            env.put("HOME", imageFsDir.getAbsolutePath() + "/home/xuser");
            env.put("WINEPREFIX", imageFsDir.getAbsolutePath() + "/home/xuser/.wine");
            env.put("GALLIUM_DRIVER", "virpipe");
            env.put("MESA_GL_VERSION_OVERRIDE", "2.1");
            env.put("BOX64_DYNAREC_FASTNAN", "1");
            env.put("BOX64_DYNAREC_BIGBLOCK", "1");
            env.put("DISPLAY", ":0");

            pb.directory(gameDir);
            pb.start();

            statusText.setText("RUNNING: Original IGI 2 Active on OpenGL 2.1!");
            Toast.makeText(this, "Launching Original IGI 2...", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            statusText.setText("LAUNCH ERROR: " + e.getMessage());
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
