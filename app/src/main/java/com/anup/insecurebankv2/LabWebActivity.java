package com.anup.insecurebankv2;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** A local-only WebView exercise; it never loads remote pages or handles credentials. */
public class LabWebActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true); // Deliberately enabled for the lab exercise.
        web.setWebViewClient(new WebViewClient());
        web.loadDataWithBaseURL("https://lab.invalid/",
                "<html><body style='font-family:sans-serif;padding:24px'>"
                + "<h2>WebView Security Lab</h2>"
                + "<p>JavaScript is enabled in this isolated local page.</p>"
                + "<p>No credentials, tokens, or banking data are exposed to this page.</p>"
                + "</body></html>", "text/html", "UTF-8", null);
        setContentView(web);
    }
}
