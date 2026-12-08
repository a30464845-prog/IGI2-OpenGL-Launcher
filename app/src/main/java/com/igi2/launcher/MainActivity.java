package com.igi2.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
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
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.documentfile.provider.DocumentFile;
import androidx.webkit.WebViewAssetLoader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_FOLDER_REQUEST = 101;
    private WebView webView;
    private FrameLayout gameContainer;
    private TextView folderStatusText;
    private Spinner openglSpinner;
    private CheckBox touchControlsCheck;
    private Uri selectedFolderUri = null;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();

        prefs = getSharedPreferences("IGI2_PREFS", MODE_PRIVATE);
        String savedUri = prefs.getString("folder_uri", null);
        if (savedUri != null) {
            selectedFolderUri = Uri.parse(savedUri);
        }

        buildCustomLauncherUI();
    }

    private void buildCustomLauncherUI() {
        ScrollView rootScroll = new ScrollView(this);
        rootScroll.setFillViewport(true);
        rootScroll.setBackgroundColor(Color.parseColor("#0B0F0C"));

        LinearLayout launcherMenu = new LinearLayout(this);
        launcherMenu.setOrientation(LinearLayout.VERTICAL);
        launcherMenu.setGravity(Gravity.CENTER);
        launcherMenu.setPadding(50, 30, 50, 30);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(45, 35, 45, 35);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#141D16"));
        cardBg.setCornerRadius(24f);
        cardBg.setStroke(3, Color.parseColor("#2E7D32"));
        card.setBackground(cardBg);

        // Title
        TextView title = new TextView(this);
        title.setText("PROJECT I.G.I 2 : COVERT STRIKE");
        title.setTextColor(Color.parseColor("#4CAF50"));
        title.setTextSize(21f);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("OPENGL / WEBGL TACTICAL MOBILE LAUNCHER");
        subtitle.setTextColor(Color.parseColor("#81C784"));
        subtitle.setTextSize(12f);
        subtitle.setTypeface(Typeface.MONOSPACE);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 6, 0, 24);
        card.addView(subtitle);

        // OpenGL Mode Label
        TextView glLabel = new TextView(this);
        glLabel.setText("SELECT OPENGL / RENDERER ENGINE:");
        glLabel.setTextColor(Color.parseColor("#CCCCCC"));
        glLabel.setTextSize(13f);
        glLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        card.addView(glLabel);

        openglSpinner = new Spinner(this);
        String[] glModes = {
            "OpenGL ES 3.0 / WebGL 2.0 (Hardware High FPS)",
            "OpenGL ES 2.0 / WebGL 1.0 (Balanced)",
            "Compatibility Mode (Software Render)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, glModes);
        openglSpinner.setAdapter(adapter);
        openglSpinner.setBackgroundColor(Color.parseColor("#1E2B21"));
        openglSpinner.setPadding(20, 12, 20, 12);
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        spinnerParams.setMargins(0, 8, 0, 18);
        card.addView(openglSpinner, spinnerParams);

        // Touch Controls Checkbox
        touchControlsCheck = new CheckBox(this);
        touchControlsCheck.setText("ENABLE ON-SCREEN JOYSTICK & ACTION BUTTONS");
        touchControlsCheck.setTextColor(Color.parseColor("#A5D6A7"));
        touchControlsCheck.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        touchControlsCheck.setChecked(true);
        touchControlsCheck.setPadding(10, 10, 10, 18);
        card.addView(touchControlsCheck);

        // Folder Status
        folderStatusText = new TextView(this);
        folderStatusText.setTextColor(Color.parseColor("#FFD54F"));
        folderStatusText.setTextSize(12f);
        folderStatusText.setTypeface(Typeface.MONOSPACE);
        updateFolderText();
        card.addView(folderStatusText);

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 12, 0, 16);

        // Select Game Folder Button
        Button btnSelectFolder = createTacticalButton("📂 SELECT GAME FOLDER (WHERE HTML/GAME IS)", "#1B5E20", "#4CAF50");
        btnSelectFolder.setOnClickListener(v -> openFolderPicker());
        card.addView(btnSelectFolder, btnParams);

        // Launch Game Button
        Button btnLaunch = createTacticalButton("▶ LAUNCH IGI 2 MISSION", "#2E7D32", "#A5D6A7");
        btnLaunch.setOnClickListener(v -> startGameEngine());
        card.addView(btnLaunch, btnParams);

        launcherMenu.addView(card);
        rootScroll.addView(launcherMenu);
        setContentView(rootScroll);
    }

    private Button createTacticalButton(String text, String bgHex, String borderHex) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(14f);
        btn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btn.setPadding(25, 22, 25, 22);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(bgHex));
        bg.setCornerRadius(14f);
        bg.setStroke(2, Color.parseColor(borderHex));
        btn.setBackground(bg);
        return btn;
    }

    private void openFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_FOLDER_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FOLDER_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            selectedFolderUri = data.getData();
            if (selectedFolderUri != null) {
                getContentResolver().takePersistableUriPermission(
                        selectedFolderUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                prefs.edit().putString("folder_uri", selectedFolderUri.toString()).apply();
                updateFolderText();
                Toast.makeText(this, "Game Folder Linked!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateFolderText() {
        if (selectedFolderUri != null) {
            folderStatusText.setText("SELECTED FOLDER: " + selectedFolderUri.getLastPathSegment());
        } else {
            folderStatusText.setText("SELECTED FOLDER: None (Will check internal assets)");
        }
    }

    private String findEntryHtmlInFolder() {
        if (selectedFolderUri == null) return null;
        DocumentFile dir = DocumentFile.fromTreeUri(this, selectedFolderUri);
        if (dir == null || !dir.exists()) return null;

        // First look for index.html
        if (dir.findFile("index.html") != null) return "index.html";

        // Otherwise find ANY .html file in the folder
        for (DocumentFile file : dir.listFiles()) {
            String name = file.getName();
            if (name != null && name.toLowerCase().endsWith(".html")) {
                return name;
            }
        }
        return null;
    }

    private void startGameEngine() {
        int glChoice = openglSpinner.getSelectedItemPosition();

        gameContainer = new FrameLayout(this);
        gameContainer.setBackgroundColor(Color.BLACK);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);

        if (glChoice == 2) {
            webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        } else {
            webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);

        final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (selectedFolderUri != null && url.getPath() != null && url.getPath().startsWith("/game/")) {
                    String relPath = url.getPath().substring("/game/".length());
                    return loadFromPickedFolder(relPath);
                }
                return assetLoader.shouldInterceptRequest(url);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Force OpenGL / WebGL version based on user selection
                if (glChoice == 1) {
                    webView.evaluateJavascript(
                        "const origGetContext = HTMLCanvasElement.prototype.getContext;" +
                        "HTMLCanvasElement.prototype.getContext = function(type, attrs) {" +
                        "  if (type === 'webgl2') return null;" +
                        "  return origGetContext.call(this, type, attrs);" +
                        "};", null);
                }
            }
        });

        gameContainer.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Add On-Screen Joystick & Buttons if enabled
        if (touchControlsCheck.isChecked()) {
            addVirtualControlsOverlay();
        }

        setContentView(gameContainer);

        String baseHost = "https://" + "appassets.androidplatform.net";
        if (selectedFolderUri != null) {
            String htmlName = findEntryHtmlInFolder();
            if (htmlName != null) {
                webView.loadUrl(baseHost + "/game/" + htmlName);
            } else {
                String msg = "<html><body style='background:#111;color:#4CAF50;font-family:monospace;padding:30px;'>"
                        + "<h2>⚠ NO .HTML GAME FILE FOUND IN SELECTED FOLDER!</h2>"
                        + "<p>Aap ne jo folder select kiya hai us mein koi <b>index.html</b> ya <b>.html</b> game file nahi hai.</p>"
                        + "<p>Back button daba kar wo folder select karein jis mein game ki HTML aur JS/WASM files pari hain.</p>"
                        + "</body></html>";
                webView.loadData(msg, "text/html", "UTF-8");
            }
        } else {
            // Check if internal assets has index.html
            try {
                getAssets().open("index.html").close();
                webView.loadUrl(baseHost + "/assets/index.html");
            } catch (Exception e) {
                String msg = "<html><body style='background:#111;color:#FFD54F;font-family:monospace;padding:30px;'>"
                        + "<h2>📂 PLEASE SELECT YOUR IGI 2 GAME FOLDER</h2>"
                        + "<p>Internal assets mein koi game file nahi hai.</p>"
                        + "<p>Mobile ka <b>Back</b> button dabayein aur <b>SELECT GAME FOLDER</b> par click karke apna IGI 2 game folder chunein.</p>"
                        + "</body></html>";
                webView.loadData(msg, "text/html", "UTF-8");
            }
        }
    }

    private void addVirtualControlsOverlay() {
        // --- LEFT SIDE: D-PAD / JOYSTICK (W, A, S, D) ---
        FrameLayout dpadLayout = new FrameLayout(this);
        FrameLayout.LayoutParams dpadParams = new FrameLayout.LayoutParams(360, 360);
        dpadParams.gravity = Gravity.BOTTOM | Gravity.START;
        dpadParams.setMargins(40, 0, 0, 40);

        Button btnUp = createControlBtn("W", 120, 0);
        Button btnDown = createControlBtn("S", 120, 240);
        Button btnLeft = createControlBtn("A", 0, 120);
        Button btnRight = createControlBtn("D", 240, 120);

        bindKeyTouch(btnUp, "w", "KeyW", 87);
        bindKeyTouch(btnDown, "s", "KeyS", 83);
        bindKeyTouch(btnLeft, "a", "KeyA", 65);
        bindKeyTouch(btnRight, "d", "KeyD", 68);

        dpadLayout.addView(btnUp);
        dpadLayout.addView(btnDown);
        dpadLayout.addView(btnLeft);
        dpadLayout.addView(btnRight);
        gameContainer.addView(dpadLayout, dpadParams);

        // --- RIGHT SIDE: ACTION BUTTONS (FIRE, JUMP, CROUCH, RELOAD) ---
        FrameLayout actionLayout = new FrameLayout(this);
        FrameLayout.LayoutParams actionParams = new FrameLayout.LayoutParams(420, 360);
        actionParams.gravity = Gravity.BOTTOM | Gravity.END;
        actionParams.setMargins(0, 0, 40, 40);

        Button btnFire = createActionCircle("FIRE", "#B71C1C", 240, 140, 150);
        Button btnJump = createActionCircle("JUMP", "#1B5E20", 110, 220, 110);
        Button btnCrouch = createActionCircle("CROUCH", "#0D47A1", 0, 140, 110);
        Button btnReload = createActionCircle("RELOAD", "#E65100", 120, 30, 110);

        // Fire sends Mouse Click + Enter/Space
        btnFire.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1.0f);
                sendMouseFire("mousedown");
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.65f);
                sendMouseFire("mouseup");
            }
            return true;
        });

        bindKeyTouch(btnJump, " ", "Space", 32);
        bindKeyTouch(btnCrouch, "c", "KeyC", 67);
        bindKeyTouch(btnReload, "r", "KeyR", 82);

        actionLayout.addView(btnFire);
        actionLayout.addView(btnJump);
        actionLayout.addView(btnCrouch);
        actionLayout.addView(btnReload);
        gameContainer.addView(actionLayout, actionParams);
    }

    private Button createControlBtn(String label, int leftMargin, int topMargin) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(16f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setAlpha(0.65f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#263238"));
        bg.setShape(GradientDrawable.OVAL);
        bg.setStroke(3, Color.parseColor("#4CAF50"));
        b.setBackground(bg);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(115, 115);
        lp.leftMargin = leftMargin;
        lp.topMargin = topMargin;
        b.setLayoutParams(lp);
        return b;
    }

    private Button createActionCircle(String label, String colorHex, int leftMargin, int topMargin, int size) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(11f);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setAlpha(0.70f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(colorHex));
        bg.setShape(GradientDrawable.OVAL);
        bg.setStroke(3, Color.WHITE);
        b.setBackground(bg);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
        lp.leftMargin = leftMargin;
        lp.topMargin = topMargin;
        b.setLayoutParams(lp);
        return b;
    }

    private void bindKeyTouch(Button btn, String key, String code, int keyCode) {
        btn.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.setAlpha(1.0f);
                sendKeyEvent("keydown", key, code, keyCode);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.setAlpha(0.65f);
                sendKeyEvent("keyup", key, code, keyCode);
            }
            return true;
        });
    }

    private void sendKeyEvent(String type, String key, String code, int keyCode) {
        if (webView == null) return;
        String js = "document.dispatchEvent(new KeyboardEvent('" + type + "', {"
                + "key: '" + key + "', code: '" + code + "', keyCode: " + keyCode + ", which: " + keyCode + ", bubbles: true"
                + "}));";
        webView.evaluateJavascript(js, null);
    }

    private void sendMouseFire(String type) {
        if (webView == null) return;
        String js = "var c = document.querySelector('canvas') || document.body;"
                + "c.dispatchEvent(new MouseEvent('" + type + "', {bubbles: true, cancelable: true, button: 0}));";
        webView.evaluateJavascript(js, null);
    }

    private WebResourceResponse loadFromPickedFolder(String relativePath) {
        try {
            DocumentFile dir = DocumentFile.fromTreeUri(this, selectedFolderUri);
            if (dir == null) return null;

            String[] parts = relativePath.split("/");
            DocumentFile current = dir;
            for (String part : parts) {
                if (part.isEmpty()) continue;
                current = current.findFile(part);
                if (current == null) return null;
            }

            InputStream is = getContentResolver().openInputStream(current.getUri());
            String mime = getMimeType(relativePath);
            return new WebResourceResponse(mime, "UTF-8", is);
        } catch (Exception e) {
            return null;
        }
    }

    private String getMimeType(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".js")) return "application/javascript";
        if (path.endsWith(".css")) return "text/css";
        if (path.endsWith(".wasm")) return "application/wasm";
        if (path.endsWith(".json")) return "application/json";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".mp3")) return "audio/mpeg";
        if (path.endsWith(".ogg")) return "audio/ogg";
        if (path.endsWith(".wav")) return "audio/wav";
        return "application/octet-stream";
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.destroy();
            webView = null;
            buildCustomLauncherUI();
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

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) webView.onPause();
    }
}
