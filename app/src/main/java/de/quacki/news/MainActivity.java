package de.quacki.news;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView webView;

    private static final String HOME =
            "https://baedle.com/";

    private static boolean isInternal(Uri uri) {

        String host = uri.getHost();

        return "https".equals(uri.getScheme())
                && host != null
                && (host.equals("baedle.com")
                || host.endsWith(".baedle.com"));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);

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
        });

        setContentView(webView);

        String target = getIntent().getStringExtra("url");

        openUrl(target != null ? target : HOME);

        NotificationHelper.createChannel(this);

        requestNotificationPermission();

        NewsScheduler.schedule(this);

        // Sofortiger erster News-Check.
        new Thread(() ->
                NewsChecker.check(getApplicationContext())
        ).start();
    }

    private boolean handleUrl(Uri uri) {

        if (isInternal(uri)) {
            return false;
        }

        try {
            Intent intent = new Intent(
                    Intent.ACTION_VIEW, uri
            );

            startActivity(intent);

        } catch (Exception e) {
            android.util.Log.e(
                    "QuackiNews",
                    "Link konnte nicht geöffnet werden",
                    e
            );
        }

        return true;
    }

    private void openUrl(String url) {

        Uri uri = Uri.parse(url);

        if (isInternal(uri)) {
            webView.loadUrl(url);
        } else {
            webView.loadUrl(HOME);
        }
    }

    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(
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
}
