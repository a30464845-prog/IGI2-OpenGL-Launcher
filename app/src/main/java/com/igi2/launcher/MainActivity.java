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
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.documentfile.provider.DocumentFile;
import androidx.webkit.WebViewAssetLoader;
import java.io.InputStream;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_FOLDER_REQUEST = 101;
    private WebView webView;
    private LinearLayout launcherMenu;
    private TextView folderStatusText;
    private Spinner openglSpinner;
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

        launcherMenu = new LinearLayout(this);
        launcherMenu.setOrientation(LinearLayout.VERTICAL);
        launcherMenu.setGravity(Gravity.CENTER);
        launcherMenu.setPadding(60, 40, 60, 40);

        // Tactical Card Container
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(50, 40, 50, 40);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#141D16"));
        cardBg.setCornerRadius(24f);
        cardBg.setStroke(3, Color.parseColor("#2E7D32"));
        card.setBackground(cardBg);

        // Title
        TextView title = new TextView(this);
        title.setText("PROJECT I.G.I 2 : COVERT STRIKE");
        title.setTextColor(Color.parseColor("#4CAF50"));
        title.setTextSize(22f);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("MOBILE OPENGL / WEBGL TACTICAL LAUNCHER");
        subtitle.setTextColor(Color.parseColor("#81C784"));
        subtitle.setTextSize(12f);
        subtitle.setTypeface(Typeface.MONOSPACE);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 30);
        card.addView(subtitle);

        // OpenGL Mode Label
        TextView glLabel = new TextView(this);
        glLabel.setText("SELECT OPENGL / RENDERER ENGINE:");
        glLabel.setTextColor(Color.parseColor("#CCCCCC"));
        glLabel.setTextSize(13f);
        glLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        card.addView(glLabel);

        // OpenGL Dropdown
        openglSpinner = new Spinner(this);
        String[] glModes = {
            "OpenGL ES 3.0 / WebGL 2.0 (Hardware High FPS)",
            "OpenGL ES 2.0 / WebGL 1.0 (Balanced)",
            "Compatibility Mode (Software Render)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, glModes);
        openglSpinner.setAdapter(adapter);
        openglSpinner.setBackgroundColor(Color.parseColor("#1E2B21"));
        openglSpinner.setPadding(20, 15, 20, 15);
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        spinnerParams.setMargins(0, 10, 0, 25);
        card.addView(openglSpinner, spinnerParams);

        // Folder Status
        folderStatusText = new TextView(this);
        folderStatusText.setTextColor(Color.parseColor("#A5D6A7"));
        folderStatusText.setTextSize(12f);
        folderStatusText.setTypeface(Typeface.MONOSPACE);
        updateFolderText();
        card.addView(folderStatusText);

        // Select Game Folder Button
        Button btnSelectFolder = createTacticalButton("📂 SELECT GAME FOLDER (SD / INTERNAL)", "#1B5E20", "#4CAF50");
        btnSelectFolder.setOnClickListener(v -> openFolderPicker());
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 15, 0, 25);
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
        btn.setPadding(30, 25, 30, 25);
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
            folderStatusText.setText("SELECTED PATH: " + selectedFolderUri.getLastPathSegment());
        } else {
            folderStatusText.setText("SELECTED PATH: Default Internal Assets (assets/index.html)");
        }
    }

    private void startGameEngine() {
        int glChoice = openglSpinner.getSelectedItemPosition();

        webView = new WebView(this);
        webView.setBackgroundColor(Color.BLACK);

        // Apply selected OpenGL / Hardware Rendering mode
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
        });

        setContentView(webView);

        String baseHost = "https://" + "appassets.androidplatform.net";
        if (selectedFolderUri != null) {
            webView.loadUrl(baseHost + "/game/index.html");
        } else {
            webView.loadUrl(baseHost + "/assets/index.html");
        }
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
