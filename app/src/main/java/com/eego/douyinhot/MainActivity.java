package com.eego.douyinhot;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    private WebView webView;
    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setUserAgentString(UA);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.contains("localhost/hotsearch")) {
                    return fetchDouyin();
                }
                return super.shouldInterceptRequest(view, request);
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.loadUrl("file:///android_asset/index.html");
    }

    private WebResourceResponse fetchDouyin() {
        HttpURLConnection home = null;
        HttpURLConnection list = null;
        try {
            // 1. 先访问首页种 cookie（__ac_nonce 等）
            URL homeUrl = new URL("https://www.douyin.com/");
            home = (HttpURLConnection) homeUrl.openConnection();
            home.setRequestMethod("GET");
            home.setRequestProperty("User-Agent", UA);
            home.setRequestProperty("Accept", "text/html,application/xhtml+xml");
            home.setConnectTimeout(8000);
            home.setReadTimeout(8000);
            home.connect();
            String cookie = collectCookies(home);
            InputStream homeIs = home.getInputStream();
            readAll(homeIs);

            // 2. 带 cookie + 完整参数请求热榜
            String params = "device_platform=webapp&aid=6383&channel=channel_pc_web&detail_list=1"
                    + "&source=6&pc_client_type=1&version_code=170400&version_name=17.4.0"
                    + "&cookie_enabled=true&screen_width=1920&screen_height=1080"
                    + "&browser_language=zh-CN&browser_platform=Win32&browser_name=Chrome"
                    + "&browser_version=131.0.0.0&browser_online=true&engine_name=Blink"
                    + "&engine_version=131.0.0.0&os_name=Windows&os_version=10&platform=PC";
            URL listUrl = new URL("https://www.douyin.com/aweme/v1/web/hot/search/list/?" + params);
            list = (HttpURLConnection) listUrl.openConnection();
            list.setRequestMethod("GET");
            list.setRequestProperty("User-Agent", UA);
            list.setRequestProperty("Referer", "https://www.douyin.com/");
            list.setRequestProperty("Accept", "application/json, text/plain, */*");
            if (cookie != null && cookie.length() > 0) {
                list.setRequestProperty("Cookie", cookie);
            }
            list.setConnectTimeout(8000);
            list.setReadTimeout(8000);
            list.connect();

            int code = list.getResponseCode();
            InputStream is;
            if (code >= 200 && code < 300) {
                is = list.getInputStream();
            } else {
                is = list.getErrorStream();
                if (is == null) is = new ByteArrayInputStream(("HTTP " + code).getBytes("UTF-8"));
            }
            // 关键：先把响应体读进字节数组，再断开连接，避免 WebView 异步读流时 socket 已被关闭
            byte[] body = readAll(is);
            WebResourceResponse resp = new WebResourceResponse("application/json", "UTF-8",
                    new ByteArrayInputStream(body));
            resp.setStatusCodeAndReasonPhrase(code, "OK");
            return resp;
        } catch (Exception e) {
            String err = "{\"error\":\"" + e.getMessage() + "\"}";
            try {
                return new WebResourceResponse("application/json", "UTF-8",
                        new ByteArrayInputStream(err.getBytes("UTF-8")));
            } catch (Exception ex) {
                return null;
            }
        } finally {
            if (home != null) home.disconnect();
            if (list != null) list.disconnect();
        }
    }

    private byte[] readAll(InputStream in) throws Exception {
        if (in == null) return new byte[0];
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }

    private String collectCookies(HttpURLConnection conn) {
        StringBuilder sb = new StringBuilder();
        Map<String, List<String>> headers = conn.getHeaderFields();
        if (headers == null) return "";
        for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
            String k = entry.getKey();
            if (k == null) continue;
            if (k.equalsIgnoreCase("Set-Cookie")) {
                for (String c : entry.getValue()) {
                    if (c == null) continue;
                    String[] parts = c.split(";");
                    String nv = parts[0].trim();
                    if (nv.length() == 0) continue;
                    if (sb.length() > 0) sb.append("; ");
                    sb.append(nv);
                }
            }
        }
        return sb.toString();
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
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
