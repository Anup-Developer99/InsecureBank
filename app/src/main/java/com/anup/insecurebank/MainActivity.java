package com.anup.insecurebank;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int PICK_APK = 10, SAVE_REPORT = 11;
    private LinearLayout content;
    private ScanReport lastReport;
    private String exportText;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(10, 16, 30)); getWindow().setNavigationBarColor(Color.rgb(10, 16, 30));
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(Color.rgb(10, 16, 30));
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(22, 28, 22, 28);
        scroll.addView(content); setContentView(scroll); renderHome();
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); t.setPadding(0, 8, 0, 8); return t;
    }
    private Button button(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = 10; content.addView(b, p); return b;
    }
    private void renderHome() {
        content.removeAllViews();
        content.addView(text("INSECUREBANK", 27, Color.WHITE, true));
        content.addView(text("Android APK Security Analyzer", 15, Color.rgb(119, 190, 255), true));
        content.addView(text("Select an APK to run local static checks. The selected file is analyzed on this device and is not uploaded.", 14, Color.LTGRAY, false));
        button("Select APK and Scan", () -> { Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("application/vnd.android.package-archive"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i, PICK_APK); });
        content.addView(text("CHECKS INCLUDED", 17, Color.WHITE, true));
        content.addView(text("• Debuggable and backup flags\n• Target SDK and cleartext policy indicators\n• Sensitive permission review\n• Exported activities, services, receivers and providers\n• Heuristic DEX string indicators for HTTP, TLS, legacy crypto and secret markers\n• JSON and text report export", 14, Color.LTGRAY, false));
        content.addView(text("Static analysis has limitations. Findings require manual verification and do not establish exploitability.", 12, Color.GRAY, false));
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == PICK_APK) {
            Toast.makeText(this, "Analyzing APK…", Toast.LENGTH_SHORT).show();
            new Thread(() -> {
                try {
                    String name = uri.getLastPathSegment() == null ? "selected.apk" : uri.getLastPathSegment();
                    ScanReport report = ApkAnalyzer.analyze(this, uri, name);
                    runOnUiThread(() -> { lastReport = report; renderReport(); });
                } catch (Exception e) { runOnUiThread(() -> Toast.makeText(this, "Scan failed: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
            }).start();
        } else if (requestCode == SAVE_REPORT) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) { if (out != null) out.write(exportText.getBytes(StandardCharsets.UTF_8)); Toast.makeText(this, "Report saved", Toast.LENGTH_SHORT).show(); }
            catch (Exception e) { Toast.makeText(this, "Could not save report", Toast.LENGTH_LONG).show(); }
        }
    }

    private void renderReport() {
        content.removeAllViews();
        content.addView(text("SCAN REPORT", 24, Color.WHITE, true));
        content.addView(text(lastReport.fileName + "\n" + lastReport.packageName + "\nVersion: " + lastReport.versionName, 14, Color.LTGRAY, false));
        content.addView(text("Findings: " + lastReport.findings.size() + "   HIGH: " + lastReport.count("HIGH") + "   MEDIUM: " + lastReport.count("MEDIUM") + "   LOW: " + lastReport.count("LOW"), 14, Color.rgb(119, 190, 255), true));
        for (Finding f : lastReport.findings) {
            TextView card = text("[" + f.severity + "] " + f.title + "\n" + f.detail + "\nRecommendation: " + f.recommendation, 14, Color.WHITE, false);
            card.setBackgroundColor(Color.rgb(24, 34, 54)); card.setPadding(16, 14, 16, 14);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = 9; content.addView(card, p);
        }
        button("Export JSON", () -> save("application/json", lastReport.fileName + ".json", safeJson()));
        button("Export Text Report", () -> save("text/plain", lastReport.fileName + "-report.txt", ReportExporter.toText(lastReport)));
        button("Scan Another APK", this::renderHome);
    }
    private String safeJson() { try { return ReportExporter.toJson(lastReport); } catch (Exception e) { return "{}"; } }
    private void save(String mime, String name, String data) {
        exportText = data; Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT); i.setType(mime); i.addCategory(Intent.CATEGORY_OPENABLE); i.putExtra(Intent.EXTRA_TITLE, name); startActivityForResult(i, SAVE_REPORT);
    }
}
