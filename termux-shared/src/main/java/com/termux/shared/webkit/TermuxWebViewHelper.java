package com.termux.shared.webkit;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.net.URI;
import java.util.Objects;

/**
 * Shared WebView configuration, URL scheme validation, and host extraction helpers
 * for Modern Termux in-app documentation/link viewers.
 */
public final class TermuxWebViewHelper {

    public interface Callback {
        void onPageStarted(@Nullable String url, boolean canGoBack);

        void onPageFinished(@Nullable String url, boolean canGoBack);

        void onProgressChanged(int progress);

        void onReceivedTitle(@NonNull String title);

        void onOpenExternalUrl(@NonNull String url);
    }

    private TermuxWebViewHelper() {}

    private static boolean isBlank(@Nullable String value) {
        if (value == null || value.isEmpty()) return true;
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isWhitespace(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Pure-Java check for whether {@code url} uses the {@code http://} or {@code https://} scheme
     * (case-insensitive, ignoring surrounding whitespace) with a non-empty remainder after the scheme.
     */
    public static boolean isHttpOrHttpsUrl(@Nullable String url) {
        if (url == null) return false;
        String trimmed = url.trim();
        return (trimmed.length() > 7 && trimmed.regionMatches(true, 0, "http://", 0, 7))
            || (trimmed.length() > 8 && trimmed.regionMatches(true, 0, "https://", 0, 8));
    }

    /**
     * Pure-Java host extraction for display in WebViewer headers; returns the original trimmed URL
     * (or {@code ""} if null/blank) when no non-blank host is present.
     */
    @NonNull
    public static String extractHostLabel(@Nullable String url) {
        if (url == null) return "";
        String trimmed = url.trim();
        if (trimmed.isEmpty()) return "";
        try {
            String host = new URI(trimmed).getHost();
            if (!isBlank(host)) {
                return host;
            }
        } catch (Exception ignored) {
            // Fall back to trimmed URL when URI syntax is non-standard or opaque.
        }
        return trimmed;
    }

    /**
     * Configure a {@link WebView} with dark background, standard viewer {@link WebSettings},
     * and {@link WebViewClient}/{@link WebChromeClient} forwarding lifecycle events to {@code callback}.
     */
    @SuppressLint("SetJavaScriptEnabled")
    public static void configureWebView(@NonNull WebView webView, @Nullable final Callback callback) {
        Objects.requireNonNull(webView, "webView");
        webView.setBackgroundColor(Color.BLACK);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            settings.setAlgorithmicDarkeningAllowed(true);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri requestUri = request != null ? request.getUrl() : null;
                if (requestUri == null) return false;
                String targetUrl = requestUri.toString();
                if (isHttpOrHttpsUrl(targetUrl)) {
                    if (callback != null) {
                        callback.onPageStarted(targetUrl, view != null && view.canGoBack());
                    }
                    return false;
                }
                if (callback != null) {
                    callback.onOpenExternalUrl(targetUrl);
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (callback != null) {
                    String normalizedUrl = !isBlank(url) ? url : null;
                    callback.onPageStarted(normalizedUrl, view != null && view.canGoBack());
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (callback != null) {
                    String normalizedUrl = !isBlank(url) ? url : null;
                    callback.onPageFinished(normalizedUrl, view != null && view.canGoBack());
                    callback.onProgressChanged(100);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (callback != null) {
                    callback.onProgressChanged(newProgress);
                }
            }

            @Override
            public void onReceivedTitle(WebView view, String title) {
                if (callback != null && !isBlank(title)) {
                    callback.onReceivedTitle(title);
                }
            }
        });
    }
}
