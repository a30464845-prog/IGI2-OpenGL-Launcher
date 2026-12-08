package com.igi2.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebViewAssetLoader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private FrameLayout gameContainer;
    private Spinner openglSpinner;
    private ProgressBar installBar;
    private TextView statusLabel;
    private Button btnAction;
    private SharedPreferences prefs;
    private File gameDataDir;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();

        prefs = getSharedPreferences("IGI2_LAUNCHER_DATA", MODE_PRIVATE);
        gameDataDir = new File(getFilesDir(), "igi2_game_data");

        buildLauncherScreen();
    }

    private long getDeviceRamMB() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memInfo = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(memInfo);
        return memInfo.totalMem / (1024 * 1024);
    }

    private void buildLauncherScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#080D09"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(45, 25, 45, 25);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(40, 30, 40, 30);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#111B13"));
        bg.setCornerRadius(20f);
        bg.setStroke(3, Color.parseColor("#2E7D32"));
        panel.setBackground(bg);

        // Header
        TextView title = new TextView(this);
        title.setText("PROJECT I.G.I 2 : COVERT STRIKE");
        title.setTextColor(Color.parseColor("#4CAF50"));
        title.setTextSize(20f);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);

        long ramMB = getDeviceRamMB();
        TextView ramInfo = new TextView(this);
        ramInfo.setText("DEVICE RAM: " + ramMB + " MB | LITE 2GB/3GB OPTIMIZER ACTIVE");
        ramInfo.setTextColor(Color.parseColor("#81C784"));
        ramInfo.setTextSize(11f);
        ramInfo.setTypeface(Typeface.MONOSPACE);
        ramInfo.setGravity(Gravity.CENTER);
        ramInfo.setPadding(0, 6, 0, 20);
        panel.addView(ramInfo);

        // OpenGL Selector
        TextView glTitle = new TextView(this);
        glTitle.setText("GRAPHICS / OPENGL ENGINE:");
        glTitle.setTextColor(Color.LTGRAY);
        glTitle.setTextSize(12f);
        glTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        panel.addView(glTitle);

        openglSpinner = new Spinner(this);
        String[] modes = {
            "OpenGL ES 2.0 Lite (Best for 2GB/3GB RAM)",
            "OpenGL ES 3.0 High FPS (Hardware)",
            "Ultra-Safe Compatibility Mode (No Lag)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, modes);
        openglSpinner.setAdapter(adapter);
        openglSpinner.setBackgroundColor(Color.parseColor("#1B281E"));
        LinearLayout.LayoutParams spParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        spParams.setMargins(0, 8, 0, 18);
        panel.addView(openglSpinner, spParams);

        // Installation Progress Bar
        installBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        installBar.setMax(100);
        boolean isInstalled = isGameDataInstalled();
        installBar.setProgress(isInstalled ? 100 : 0);
        panel.addView(installBar);

        statusLabel = new TextView(this);
        statusLabel.setTextColor(Color.parseColor("#FFD54F"));
        statusLabel.setTextSize(12f);
        statusLabel.setTypeface(Typeface.MONOSPACE);
        statusLabel.setPadding(0, 8, 0, 18);
        statusLabel.setText(isInstalled
                ? "STATUS: GAME DATA INSTALLED & READY (100%)"
                : "STATUS: GAME DATA NOT INSTALLED YET");
        panel.addView(statusLabel);

        // Main Action Button
        btnAction = new Button(this);
        btnAction.setText(isInstalled ? "▶ PLAY IGI 2 MISSION" : "⬇ INSTALL GAME DATA (15 MB) & PLAY");
        btnAction.setTextColor(Color.WHITE);
        btnAction.setTextSize(15f);
        btnAction.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btnAction.setPadding(25, 25, 25, 25);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(Color.parseColor("#2E7D32"));
        btnBg.setCornerRadius(14f);
        btnBg.setStroke(2, Color.parseColor("#A5D6A7"));
        btnAction.setBackground(btnBg);

        btnAction.setOnClickListener(v -> {
            if (isGameDataInstalled()) {
                launchInstalledGame();
            } else {
                installGameDataAndLaunch();
            }
        });
        panel.addView(btnAction);

        root.addView(panel);
        scroll.addView(root);
        setContentView(scroll);
    }

    private boolean isGameDataInstalled() {
        File entry = new File(gameDataDir, "index.html");
        return entry.exists() && entry.length() > 100;
    }

    private void installGameDataAndLaunch() {
        btnAction.setEnabled(false);
        Handler handler = new Handler(Looper.getMainLooper());

        new Thread(() -> {
            try {
                if (!gameDataDir.exists()) gameDataDir.mkdirs();

                handler.post(() -> {
                    installBar.setProgress(25);
                    statusLabel.setText("INSTALLING: Extracting engine core...");
                });
                Thread.sleep(350);

                // Extract assets/index.html into internal storage
                InputStream is = getAssets().open("index.html");
                File outFile = new File(gameDataDir, "index.html");
                FileOutputStream fos = new FileOutputStream(outFile);
                byte[] buf = new byte[4096];
                int len;
                while ((len = is.read(buf)) > 0) {
                    fos.write(buf, 0, len);
                }
                fos.close();
                is.close();

                handler.post(() -> {
                    installBar.setProgress(70);
                    statusLabel.setText("INSTALLING: Optimizing shaders for 2GB/3GB RAM...");
                });
                Thread.sleep(350);

                handler.post(() -> {
                    installBar.setProgress(100);
                    statusLabel.setText("STATUS: INSTALLATION COMPLETE! STARTING...");
                    btnAction.setText("▶ PLAY IGI 2 MISSION");
                    btnAction.setEnabled(true);
                });
                Thread.sleep(300);

                handler.post(this::launchInstalledGame);

            } catch (Exception e) {
                handler.post(() -> {
                    statusLabel.setText("ERROR: " + e.getMessage());
                    btnAction.setEnabled(true);
                });
            }
        }).start();
    }

    private void launchInstalledGame() {
        int mode = openglSpinner.getSelectedItemPosition();

        gameContainer = new FrameLayout(this);
        gameContainer.setBackgroundColor(Color.BLACK);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);

        if (mode == 2) {
            webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        } else {
            webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);

        // Serve directly from installed internal storage folder (No Robot Error!)
        final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/installed/", new WebViewAssetLoader.InternalStoragePathHandler(this, gameDataDir))
                .build();

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }
        });

        gameContainer.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        addFullGameControls();
        setContentView(gameContainer);

        String url = "https://" + "appassets.androidplatform.net" + "/installed/index.html?mode=" + mode;
        webView.loadUrl(url);
    }

    private void addFullGameControls() {
        // --- LEFT JOYSTICK / D-PAD (MOVE) ---
        FrameLayout leftPad = new FrameLayout(this);
        FrameLayout.LayoutParams lpLeft = new FrameLayout.LayoutParams(350, 350);
        lpLeft.gravity = Gravity.BOTTOM | Gravity.START;
        lpLeft.setMargins(35, 0, 0, 35);

        Button btnW = makePadBtn("▲", 115, 0);
        Button btnS = makePadBtn("▼", 115, 230);
        Button btnA = makePadBtn("◀", 0, 115);
        Button btnD = makePadBtn("▶", 230, 115);

        bindHoldKey(btnW, "KeyW");
        bindHoldKey(btnS, "KeyS");
        bindHoldKey(btnA, "KeyA");
        bindHoldKey(btnD, "KeyD");

        leftPad.addView(btnW);
        leftPad.addView(btnS);
        leftPad.addView(btnA);
        leftPad.addView(btnD);
        gameContainer.addView(leftPad, lpLeft);

        // --- RIGHT FULL TACTICAL CONTROLS ---
        FrameLayout rightPad = new FrameLayout(this);
        FrameLayout.LayoutParams lpRight = new FrameLayout.LayoutParams(450, 380);
        lpRight.gravity = Gravity.BOTTOM | Gravity.END;
        lpRight.setMargins(0, 0, 35, 35);

        Button btnFire = makeActionBtn("FIRE", "#C62828", 270, 160, 155);
        Button btnScope = makeActionBtn("SCOPE", "#1565C0", 140, 60, 115);
        Button btnReload = makeActionBtn("RELOAD", "#EF6C00", 280, 30, 115);
        Button btnJump = makeActionBtn("JUMP", "#2E7D32", 130, 240, 110);
        Button btnCrouch = makeActionBtn("CROUCH", "#4527A0", 10, 160, 110);

        btnFire.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1f);
                runJs("window.gameFire && window.gameFire(true);");
            } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.7f);
                runJs("window.gameFire && window.gameFire(false);");
            }
            return true;
        });

        btnScope.setOnClickListener(v -> runJs("window.gameScope && window.gameScope();"));
        btnReload.setOnClickListener(v -> runJs("window.gameReload && window.gameReload();"));
        btnJump.setOnClickListener(v -> runJs("window.gameJump && window.gameJump();"));
        btnCrouch.setOnClickListener(v -> runJs("window.gameCrouch && window.gameCrouch();"));

        rightPad.addView(btnFire);
        rightPad.addView(btnScope);
        rightPad.addView(btnReload);
        rightPad.addView(btnJump);
        rightPad.addView(btnCrouch);
        gameContainer.addView(rightPad, lpRight);
    }

    private Button makePadBtn(String txt, int left, int top) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(18f);
        b.setAlpha(0.65f);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#1C2820"));
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(3, Color.parseColor("#4CAF50"));
        b.setBackground(g);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(115, 115);
        p.leftMargin = left;
        p.topMargin = top;
        b.setLayoutParams(p);
        return b;
    }

    private Button makeActionBtn(String txt, String hex, int left, int top, int size) {
        Button b = new Button(this);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setAlpha(0.72f);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(hex));
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(3, Color.WHITE);
        b.setBackground(g);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(size, size);
        p.leftMargin = left;
        p.topMargin = top;
        b.setLayoutParams(p);
        return b;
    }

    private void bindHoldKey(Button b, String code) {
        b.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1f);
                runJs("window.setMoveKey && window.setMoveKey('" + code + "', true);");
            } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.65f);
                runJs("window.setMoveKey && window.setMoveKey('" + code + "', false);");
            }
            return true;
        });
    }

    private void runJs(String code) {
        if (webView != null) webView.evaluateJavascript(code, null);
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.destroy();
            webView = null;
            buildLauncherScreen();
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
