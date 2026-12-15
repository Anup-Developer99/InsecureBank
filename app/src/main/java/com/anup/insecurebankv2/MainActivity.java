package com.anup.insecurebankv2;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    // Android Emulator -> host machine loopback. For a phone, use adb reverse (see README).
    private static final String API = "http://10.0.2.2:5000";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private SharedPreferences demoPrefs;
    private int accountId = -1;
    private String accountName = "Guest";
    private LinearLayout root;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        demoPrefs = getSharedPreferences("bank_session", MODE_PRIVATE); // Deliberately plain preferences.
        showLogin();
    }

    private void base(String heading) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 34, 28, 24);
        root.setBackgroundColor(Color.rgb(245, 247, 251));
        TextView title = new TextView(this);
        title.setText(heading);
        title.setTextSize(26);
        title.setTextColor(Color.rgb(18, 42, 78));
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title);
        status = new TextView(this);
        status.setText("LOCAL TRAINING DEMO — NOT A REAL BANK");
        status.setTextColor(Color.rgb(170, 65, 35));
        status.setPadding(0, 8, 0, 18);
        root.addView(status);
        setContentView(root);
    }

    private EditText field(String hint, boolean number) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        if (number) e.setInputType(2);
        root.addView(e);
        return e;
    }

    private void action(String label, Runnable click) {
        Button b = new Button(this);
        b.setText(label);
        root.addView(b);
        b.setOnClickListener(v -> click.run());
    }

    private void showLogin() {
        base("InsecureBankv2");
        TextView note = new TextView(this);
        note.setText("Practice banking-app security with fictional accounts.\n\nDemo 1: student / 1234\nDemo 2: analyst / 0000");
        root.addView(note);
        EditText user = field("Username", false);
        EditText pin = field("PIN", true);
        action("Sign in", () -> login(user.getText().toString(), pin.getText().toString()));
        action("Open WebView lab", () -> startActivity(new Intent(this, LabWebActivity.class)));
    }

    private void login(String user, String pin) {
        status.setText("Connecting to local training server...");
        JSONObject body = new JSONObject();
        try { body.put("username", user); body.put("pin", pin); }
        catch (Exception ignored) { }
        request("POST", "/api/login", body, result -> {
            try {
                accountId = result.getInt("account_id");
                accountName = result.getString("name");
                // Deliberately insecure storage: demo session values in ordinary SharedPreferences.
                demoPrefs.edit().putInt("account_id", accountId).putString("username", user).apply();
                Log.i("InsecureBankLab", "Demo login event for account " + accountId);
                showDashboard();
            } catch (Exception ex) { status.setText("Login failed: " + result.optString("error", "Invalid demo credentials")); }
        });
    }

    private void showDashboard() {
        base("Hello, " + accountName);
        TextView balance = new TextView(this);
        balance.setTextSize(22);
        balance.setTextColor(Color.rgb(20, 70, 110));
        balance.setText("Balance: loading...");
        root.addView(balance);
        action("Refresh balance", () -> request("GET", "/api/accounts/" + accountId, null,
                r -> balance.setText("Available balance: ₹" + r.optString("balance", "—"))));
        EditText to = field("Recipient username", false);
        EditText amount = field("Amount in INR", true);
        EditText pin = field("Confirm demo PIN", true);
        action("Transfer", () -> {
            JSONObject b = new JSONObject();
            try { b.put("from_id", accountId); b.put("to_username", to.getText().toString());
                b.put("amount", Integer.parseInt(amount.getText().toString())); b.put("pin", pin.getText().toString()); }
            catch (Exception ex) { status.setText("Enter a valid amount."); return; }
            request("POST", "/api/transfer", b, r -> status.setText(r.optString("message", r.optString("error", "Transfer complete"))));
        });
        EditText newPin = field("New demo PIN", true);
        action("Change PIN", () -> {
            JSONObject b = new JSONObject();
            try { b.put("account_id", accountId); b.put("new_pin", newPin.getText().toString()); }
            catch (Exception ignored) { }
            request("POST", "/api/change-pin", b, r -> status.setText(r.optString("message", r.optString("error", "Request complete"))));
        });
        action("Transaction history", () -> request("GET", "/api/transactions/" + accountId, null, r -> {
            JSONArray rows = r.optJSONArray("transactions");
            StringBuilder text = new StringBuilder("Recent demo transactions:\n");
            if (rows != null) for (int i = 0; i < rows.length(); i++) text.append("• ").append(rows.optString(i)).append("\n");
            status.setText(text.toString());
        }));
        action("Open WebView lab", () -> startActivity(new Intent(this, LabWebActivity.class)));
        action("Log out", () -> { accountId = -1; demoPrefs.edit().clear().apply(); showLogin(); });
        request("GET", "/api/accounts/" + accountId, null,
                r -> balance.setText("Available balance: ₹" + r.optString("balance", "—")));
    }

    private interface ResultHandler { void done(JSONObject result); }

    private void request(String method, String path, JSONObject body, ResultHandler handler) {
        worker.execute(() -> {
            JSONObject result = new JSONObject();
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(API + path).openConnection();
                c.setRequestMethod(method);
                c.setConnectTimeout(4000);
                c.setReadTimeout(4000);
                c.setRequestProperty("Content-Type", "application/json");
                if (body != null) {
                    c.setDoOutput(true);
                    try (OutputStream out = c.getOutputStream()) {
                        out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
                InputStream stream = c.getResponseCode() < 400 ? c.getInputStream() : c.getErrorStream();
                StringBuilder text = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
                    String line; while ((line = reader.readLine()) != null) text.append(line);
                }
                result = new JSONObject(text.toString());
            } catch (Exception ex) {
                try { result.put("error", "Cannot reach local server. Start backend/server.py first."); }
                catch (Exception ignored) { }
            } finally { if (c != null) c.disconnect(); }
            JSONObject finalResult = result;
            runOnUiThread(() -> handler.done(finalResult));
        });
    }

    @Override protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }
}
