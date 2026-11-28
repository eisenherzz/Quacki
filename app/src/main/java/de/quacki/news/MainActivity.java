package de.quacki.news;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final String TAG = "Quacki";

    private static final String HOME =
            "https://baedle.com/";

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        configureSystemBars();

        NotificationHelper.createChannel(this);

        initializeWebView();

        if (webView != null) {

            String target = getIntent().getStringExtra("url");

            openUrl(target != null ? target : HOME);
        }

        requestNotificationPermission();

        try {
            NewsScheduler.schedule(this);
        } catch (Exception e) {
            Log.e(TAG, "Scheduler konnte nicht gestartet werden", e);
        }

        // Erster News-Check im Hintergrund
        Thread newsThread = new Thread(() -> {
            try {
                NewsChecker.check(getApplicationContext());
            } catch (Exception e) {
                Log.e(TAG, "News-Check fehlgeschlagen", e);
            }
        });

        newsThread.setName("Quacki-NewsCheck");
        newsThread.start();
    }

    /**
     * Statusleiste und Navigationsleiste konfigurieren.
     */
    private void configureSystemBars() {

        Window window = getWindow();

        window.clearFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        window.setStatusBarColor(Color.WHITE);
        window.setNavigationBarColor(Color.WHITE);

        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }

        if (Build.VERSION.SDK_INT >= 23) {

            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            );
        }
    }

    /**
     * WebView initialisieren.
     */
    private void initializeWebView() {

        try {

            webView = new WebView(this);

            webView.getSettings().setJavaScriptEnabled(true);
            webView.getSettings().setDomStorageEnabled(true);

            webView.getSettings().setAllowFileAccess(false);
            webView.getSettings().setAllowContentAccess(false);

            webView.getSettings().setSupportMultipleWindows(false);

            webView.setBackgroundColor(Color.WHITE);

            webView.setWebViewClient(new WebViewClient() {

                @Override
                public boolean shouldOverrideUrlLoading(
                        WebView view,
                        WebResourceRequest request) {

                    return handleUrl(request.getUrl());
                }

                @Override
                public boolean shouldOverrideUrlLoading(
                        WebView view,
                        String url) {

                    return handleUrl(Uri.parse(url));
                }

                @Override
                public void onReceivedError(
                        WebView view,
                        WebResourceRequest request,
                        WebResourceError error) {

                    if (request.isForMainFrame()) {
                        Log.e(TAG,
                                "WebView-Fehler: "
                                        + error.getDescription());
                    }
                }
            });

            setContentView(webView);

        } catch (RuntimeException | LinkageError e) {

            Log.e(TAG, "WebView konnte nicht gestartet werden", e);

            webView = null;

            showFallback();
        }
    }

    /**
     * Interne und externe Links unterscheiden.
     */
    private boolean handleUrl(Uri uri) {

        if (uri == null) {
            return true;
        }

        String scheme = uri.getScheme();
        String host = uri.getHost();

        boolean internal =
                "https".equalsIgnoreCase(scheme)
                        && host != null
                        && (
                        host.equalsIgnoreCase("baedle.com")
                                || host.toLowerCase().endsWith(".baedle.com")
                );

        if (internal) {
            return false;
        }

        if (scheme == null ||
                !(scheme.equalsIgnoreCase("http")
                        || scheme.equalsIgnoreCase("https")
                        || scheme.equalsIgnoreCase("mailto")
                        || scheme.equalsIgnoreCase("tel"))) {

            return true;
        }

        try {

            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    uri
            );

            startActivity(intent);

        } catch (Exception e) {

            Log.e(TAG, "Externer Link konnte nicht geöffnet werden", e);
        }

        return true;
    }

    /**
     * Webseite laden.
     */
    private void openUrl(String url) {

        if (webView == null) {
            return;
        }

        try {

            Uri uri = Uri.parse(url);

            String host = uri.getHost();

            boolean internal =
                    "https".equalsIgnoreCase(uri.getScheme())
                            && host != null
                            && (
                            host.equalsIgnoreCase("baedle.com")
                                    || host.toLowerCase().endsWith(".baedle.com")
                    );

            if (internal) {
                webView.loadUrl(url);
            } else {
                webView.loadUrl(HOME);
            }

        } catch (Exception e) {

            Log.e(TAG, "URL konnte nicht geöffnet werden", e);

            webView.loadUrl(HOME);
        }
    }

    /**
     * Fallback, falls kein WebView verfügbar ist.
     */
    private void showFallback() {

        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 60, 40, 40);
        layout.setGravity(android.view.Gravity.CENTER);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);

        title.setText("Quacki 🦆");
        title.setTextSize(26);
        title.setTextColor(Color.BLACK);

        TextView message = new TextView(this);

        message.setText(
                "Die Webseite kann leider nicht angezeigt werden.\n\n"
                        + "Möglicherweise ist kein kompatibler "
                        + "Android WebView installiert."
        );

        message.setTextSize(16);
        message.setTextColor(Color.DKGRAY);
        message.setPadding(0, 30, 0, 30);

        Button button = new Button(this);

        button.setText("Im Browser öffnen");

        button.setOnClickListener(v -> {

            try {

                startActivity(new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(HOME)
                ));

            } catch (Exception e) {

                Log.e(TAG, "Browser konnte nicht geöffnet werden", e);
            }
        });

        layout.addView(title);
        layout.addView(message);
        layout.addView(button);

        setContentView(layout);
    }

    /**
     * Benachrichtigungsberechtigung anfordern.
     */
    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.POST_NOTIFICATIONS
                    },
                    100
            );
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {

        super.onNewIntent(intent);

        setIntent(intent);

        String target = intent.getStringExtra("url");

        if (target != null) {
            openUrl(target);
        }
    }

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {

        if (webView != null) {
            webView.onPause();
        }

        super.onPause();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {

        if (webView != null) {

            webView.stopLoading();
            webView.setWebViewClient(null);
            webView.destroy();

            webView = null;
        }

        super.onDestroy();
    }
}
