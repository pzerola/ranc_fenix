package sk.rancfenix.app;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // Lokálny HTTPS hostiteľ zabezpečí, že crypto.subtle (SHA-256 PIN zámok),
    // localStorage aj sessionStorage fungujú presne ako na zabezpečenom webe.
    private static final String APP_HOST = "appassets.androidplatform.net";
    private static final String START_URL = "https://" + APP_HOST + "/assets/www/index.html";

    private WebView webView;
    private WebViewAssetLoader assetLoader;

    private ValueCallback<Uri[]> filePathCallback;
    private Uri cameraPhotoUri;
    private File cameraPhotoFile;

    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (filePathCallback == null) {
                    return;
                }

                Uri[] results = null;
                if (result.getResultCode() == RESULT_OK) {
                    Intent data = result.getData();
                    if (data != null && data.getClipData() != null) {
                        ClipData clipData = data.getClipData();
                        List<Uri> uris = new ArrayList<>();
                        for (int i = 0; i < clipData.getItemCount(); i++) {
                            Uri uri = clipData.getItemAt(i).getUri();
                            if (uri != null) {
                                uris.add(uri);
                            }
                        }
                        if (!uris.isEmpty()) {
                            results = uris.toArray(new Uri[0]);
                        }
                    } else if (data != null && data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    } else if (cameraPhotoUri != null && cameraPhotoFile != null
                            && cameraPhotoFile.exists() && cameraPhotoFile.length() > 0) {
                        results = new Uri[]{cameraPhotoUri};
                    }
                }

                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
                if (results == null) {
                    cleanupEmptyCameraFile();
                }
                cameraPhotoUri = null;
                cameraPhotoFile = null;
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Edge-to-edge zobrazenie (plná kompatibilita s Android 15 / API 35)
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);

        configureSystemBarsAndInsets();
        setupWebView();
        setupBackNavigation();

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(START_URL);
        }
    }

    private void configureSystemBarsAndInsets() {
        View rootContainer = findViewById(R.id.root_container);
        View statusBarBg = findViewById(R.id.status_bar_bg);
        View navBarBg = findViewById(R.id.nav_bar_bg);

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        // Svetlé ikony na tmavohnedej hlavičke (#422817)
        controller.setAppearanceLightStatusBars(false);
        // Tmavé ikony na svetlom pergamenovom pozadí (#F5EFE1)
        controller.setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());

            ViewGroup.LayoutParams topParams = statusBarBg.getLayoutParams();
            topParams.height = systemBars.top;
            statusBarBg.setLayoutParams(topParams);

            ViewGroup.LayoutParams bottomParams = navBarBg.getLayoutParams();
            bottomParams.height = Math.max(systemBars.bottom, ime.bottom);
            navBarBg.setLayoutParams(bottomParams);

            v.setPadding(systemBars.left, 0, systemBars.right, 0);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        webView = findViewById(R.id.webview);

        assetLoader = new WebViewAssetLoader.Builder()
                .setDomain(APP_HOST)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        webView.setWebViewClient(new WebViewClientCompat() {
            @Nullable
            @Override
            public WebResourceResponse shouldInterceptRequest(
                    @NonNull WebView view,
                    @NonNull WebResourceRequest request
            ) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                    @NonNull WebView view,
                    @NonNull WebResourceRequest request
            ) {
                return handleExternalUri(request.getUrl());
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                    WebView webView,
                    ValueCallback<Uri[]> filePathCallback,
                    FileChooserParams fileChooserParams
            ) {
                return launchImageChooser(filePathCallback, fileChooserParams);
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                if (isFinishing() || isDestroyed()) {
                    result.cancel();
                    return true;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_ok, (dialog, which) -> result.confirm())
                        .setOnCancelListener(dialog -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                if (isFinishing() || isDestroyed()) {
                    result.cancel();
                    return true;
                }
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton(R.string.dialog_ok, (dialog, which) -> result.confirm())
                        .setNegativeButton(R.string.dialog_cancel, (dialog, which) -> result.cancel())
                        .setOnCancelListener(dialog -> result.cancel())
                        .show();
                return true;
            }

            @Override
            public boolean onJsPrompt(
                    WebView view,
                    String url,
                    String message,
                    String defaultValue,
                    JsPromptResult result
            ) {
                if (isFinishing() || isDestroyed()) {
                    result.cancel();
                    return true;
                }
                final EditText input = new EditText(MainActivity.this);
                input.setText(defaultValue);
                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setView(input)
                        .setPositiveButton(R.string.dialog_ok,
                                (dialog, which) -> result.confirm(input.getText().toString()))
                        .setNegativeButton(R.string.dialog_cancel,
                                (dialog, which) -> result.cancel())
                        .setOnCancelListener(dialog -> result.cancel())
                        .show();
                return true;
            }
        });
    }

    private boolean handleExternalUri(@Nullable Uri uri) {
        if (uri == null) {
            return false;
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return false;
        }
        String lowerScheme = scheme.toLowerCase(Locale.ROOT);
        if ("about".equals(lowerScheme) || "data".equals(lowerScheme) || "blob".equals(lowerScheme)) {
            return false;
        }
        if (APP_HOST.equalsIgnoreCase(uri.getHost())) {
            return false;
        }

        // Externé odkazy (napr. Google Mapy v poznámkach pastviny) otvoríme mimo aplikácie
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.open_link_error, Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private boolean launchImageChooser(
            ValueCallback<Uri[]> callback,
            WebChromeClient.FileChooserParams params
    ) {
        if (this.filePathCallback != null) {
            this.filePathCallback.onReceiveValue(null);
            this.filePathCallback = null;
        }
        cleanupEmptyCameraFile();
        cameraPhotoUri = null;
        cameraPhotoFile = null;
        this.filePathCallback = callback;

        Intent contentIntent = new Intent(Intent.ACTION_GET_CONTENT);
        contentIntent.addCategory(Intent.CATEGORY_OPENABLE);
        contentIntent.setType("image/*");
        if (params != null && params.getMode() == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
            contentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }

        List<Intent> extraIntents = new ArrayList<>();
        Intent cameraIntent = createCameraIntent();
        if (cameraIntent != null) {
            extraIntents.add(cameraIntent);
        }

        Intent chooser = Intent.createChooser(contentIntent, getString(R.string.choose_photo));
        if (!extraIntents.isEmpty()) {
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, extraIntents.toArray(new Intent[0]));
        }

        try {
            fileChooserLauncher.launch(chooser);
            return true;
        } catch (ActivityNotFoundException e) {
            if (this.filePathCallback != null) {
                this.filePathCallback.onReceiveValue(null);
                this.filePathCallback = null;
            }
            cleanupEmptyCameraFile();
            cameraPhotoUri = null;
            cameraPhotoFile = null;
            return false;
        }
    }

    @Nullable
    private Intent createCameraIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) == null) {
            return null;
        }
        try {
            File photoDir = new File(getCacheDir(), "camera_photos");
            if (!photoDir.exists() && !photoDir.mkdirs()) {
                return null;
            }
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File photoFile = File.createTempFile("horse_" + timestamp + "_", ".jpg", photoDir);
            Uri uri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile
            );
            cameraPhotoFile = photoFile;
            cameraPhotoUri = uri;
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            return takePictureIntent;
        } catch (IOException | IllegalArgumentException e) {
            cameraPhotoFile = null;
            cameraPhotoUri = null;
            return null;
        }
    }

    private void cleanupEmptyCameraFile() {
        if (cameraPhotoFile != null && cameraPhotoFile.exists() && cameraPhotoFile.length() == 0) {
            //noinspection ResultOfMethodCallIgnored
            cameraPhotoFile.delete();
        }
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView == null) {
                    finish();
                    return;
                }
                String js = "(function() {"
                        + "var modals = ['modal-pin','modal-confirm','modal-pasture-period','modal-pasture','modal-horse-calendar','modal-horse'];"
                        + "for (var i = 0; i < modals.length; i++) {"
                        + "  var el = document.getElementById(modals[i]);"
                        + "  if (el && !el.classList.contains('hidden')) {"
                        + "    if (modals[i] === 'modal-pin' && typeof closePinModal === 'function') {"
                        + "      closePinModal();"
                        + "    } else if (typeof closeModal === 'function') {"
                        + "      closeModal(modals[i]);"
                        + "    } else {"
                        + "      el.classList.add('hidden');"
                        + "    }"
                        + "    var anyOpen = modals.some(function(id) {"
                        + "      var m = document.getElementById(id);"
                        + "      return m && !m.classList.contains('hidden');"
                        + "    });"
                        + "    if (anyOpen) document.body.classList.add('overflow-hidden');"
                        + "    return 'handled';"
                        + "  }"
                        + "}"
                        + "if (typeof currentTab !== 'undefined' && currentTab !== 'prehlad' && typeof switchTab === 'function') {"
                        + "  switchTab('prehlad');"
                        + "  return 'handled';"
                        + "}"
                        + "return 'exit';"
                        + "})();";

                webView.evaluateJavascript(js, value -> {
                    if ("\"exit\"".equals(value) || value == null || "null".equals(value)) {
                        finish();
                    }
                });
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onPause() {
        CookieManager.getInstance().flush();
        if (webView != null) {
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }
        cleanupEmptyCameraFile();
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
