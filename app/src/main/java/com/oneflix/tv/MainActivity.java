package com.oneflix.tv;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Oneflix TV – FireStick WebView wrapper.
 *
 * Loads app/src/main/assets/index.html inside a full-screen, hardware-
 * accelerated WebView.  All remote-control key events are forwarded to the
 * page so the existing JS focus system works without modification.
 */
public class MainActivity extends Activity {

    private WebView mWebView;

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ── Full-screen / keep-awake flags ───────────────────────────────
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        hideSystemUI();

        // ── Build the WebView ────────────────────────────────────────────
        mWebView = new WebView(this);
        mWebView.setBackgroundColor(Color.BLACK);
        setContentView(mWebView);

        configureWebSettings(mWebView.getSettings());
        setupCookies();
        setupWebViewClient();
        setupWebChromeClient();

        // ── Load the bundled app ─────────────────────────────────────────
        mWebView.loadUrl("file:///android_asset/index.html");
    }

    // ── WebSettings ──────────────────────────────────────────────────────────
    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebSettings(WebSettings s) {
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // localStorage for library/reviews
        s.setDatabaseEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMediaPlaybackRequiresUserGesture(false);  // autoplay video
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);   // lets file:// fetch OMDB
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW); // allow http iframes
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setUserAgentString(
            "Mozilla/5.0 (SMART-TV; Linux; Tizen 6.0) AppleWebKit/538.1 " +
            "(KHTML, like Gecko) Version/6.0 TV Safari/538.1 OnefixTV/1.0"
        );
    }

    // ── Cookie manager ───────────────────────────────────────────────────────
    private void setupCookies() {
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(mWebView, true);
    }

    // ── WebViewClient ────────────────────────────────────────────────────────
    private void setupWebViewClient() {
        mWebView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(WebView view,
                                                    WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();

                // Let file://, http://, https:// load inside the WebView
                if ("file".equals(scheme) ||
                    "http".equals(scheme) ||
                    "https".equals(scheme)) {
                    return false;
                }
                // Block anything else (intent://, market://, etc.)
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                hideSystemUI();
                // Inject a small JS shim that maps MediaSession keys to the
                // app's arrow-key handlers so the remote Play/Pause works
                view.evaluateJavascript(
                    "(function(){" +
                    "  if(navigator.mediaSession){" +
                    "    navigator.mediaSession.setActionHandler('play', function(){" +
                    "      document.activeElement && document.activeElement.click();" +
                    "    });" +
                    "  }" +
                    "})()", null);
            }
        });
    }

    // ── WebChromeClient ──────────────────────────────────────────────────────
    private void setupWebChromeClient() {
        mWebView.setWebChromeClient(new WebChromeClient() {

            // Allow camera/microphone/autoplay permissions requested by the page
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                request.grant(request.getResources());
            }

            // Surface JS console.log to Android logcat (useful while debugging)
            @Override
            public boolean onConsoleMessage(ConsoleMessage msg) {
                android.util.Log.d("OnefixTV",
                    msg.message() + " [" + msg.sourceId() + ":" + msg.lineNumber() + "]");
                return true;
            }

            // Full-screen video support (HTML5 <video> fullscreen button)
            private View mCustomView;
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (mCustomView != null) { callback.onCustomViewHidden(); return; }
                mCustomView = view;
                setContentView(mCustomView);
                hideSystemUI();
            }
            @Override
            public void onHideCustomView() {
                setContentView(mWebView);
                mCustomView = null;
                hideSystemUI();
            }
        });
    }

    // ── D-pad / remote key handling ──────────────────────────────────────────
    // Fire TV remote sends DPAD events; forward them straight to the WebView
    // so the existing JS focus system handles everything.
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (mWebView != null) {
            int kc = event.getKeyCode();
            // Pass d-pad, enter, back, media keys to the WebView
            if (kc == KeyEvent.KEYCODE_DPAD_UP    ||
                kc == KeyEvent.KEYCODE_DPAD_DOWN  ||
                kc == KeyEvent.KEYCODE_DPAD_LEFT  ||
                kc == KeyEvent.KEYCODE_DPAD_RIGHT ||
                kc == KeyEvent.KEYCODE_DPAD_CENTER||
                kc == KeyEvent.KEYCODE_ENTER      ||
                kc == KeyEvent.KEYCODE_NUMPAD_ENTER||
                kc == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                kc == KeyEvent.KEYCODE_MEDIA_PLAY ||
                kc == KeyEvent.KEYCODE_MEDIA_PAUSE||
                kc == KeyEvent.KEYCODE_BACK) {
                return mWebView.dispatchKeyEvent(event);
            }
        }
        return super.dispatchKeyEvent(event);
    }

    // ── Back button ──────────────────────────────────────────────────────────
    @Override
    public void onBackPressed() {
        if (mWebView != null && mWebView.canGoBack()) {
            mWebView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    // ── Lifecycle ────────────────────────────────────────────────────────────
    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();
        if (mWebView != null) mWebView.onResume();
    }

    @Override
    protected void onPause() {
        if (mWebView != null) mWebView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (mWebView != null) {
            mWebView.stopLoading();
            mWebView.destroy();
        }
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        hideSystemUI();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private void hideSystemUI() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY       |
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE          |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN      |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION        |
            View.SYSTEM_UI_FLAG_FULLSCREEN
        );
    }
}
