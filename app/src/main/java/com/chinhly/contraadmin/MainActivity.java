package com.chinhly.contraadmin;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.Color;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String SUPABASE_URL = "https://sfibzrpvfbvscbghbnjv.supabase.co";
    private static final String SUPABASE_KEY = "sb_publishable_Bsm_P8Cs6Nt32ajDPImNZw_lFOyd2dS";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String accessToken;
    private String adminUserId;
    private String selectedAccountId;

    private LinearLayout root;
    private LinearLayout loginPanel;
    private LinearLayout dashboard;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText accountInput;
    private EditText adminCodeInput;
    private TextView statusText;
    private TextView resultText;
    private Button grantButton;
    private Button lookupButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(244, 244, 245));
        getWindow().setNavigationBarColor(Color.rgb(244, 244, 245));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(24), dp(22), dp(30));
        root.setBackgroundColor(Color.rgb(244, 244, 245));
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = new TextView(this);
        brand.setText("C   ConTra Admin");
        brand.setTextSize(23);
        brand.setTextColor(Color.rgb(24, 24, 27));
        brand.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(brand, matchWrap());
        TextView subtitle = new TextView(this);
        subtitle.setText("QUẢN TRỊ PRO TEXT TO SPEECH");
        subtitle.setTextSize(11);
        subtitle.setTextColor(Color.rgb(113, 113, 122));
        subtitle.setPadding(0, dp(5), 0, dp(25));
        root.addView(subtitle);

        // Temporary test mode: no sign-in screen. Public read-only lookup remains available.
        loginPanel = panel();
        loginPanel.setVisibility(View.GONE);

        dashboard = panel();
        dashboard.setVisibility(View.VISIBLE);
        root.addView(dashboard, matchWrap());
        addTitle(dashboard, "Quản lý PRO Text To Speech");
        addHint(dashboard, "Tra cứu mã tài khoản và cấp quyền Text To Speech PRO vĩnh viễn.");
        accountInput = edit("Mã định danh tài khoản", InputType.TYPE_CLASS_TEXT);
        dashboard.addView(accountInput, matchWrap());
        adminCodeInput = edit("Mã quản trị cấp PRO (không phải mật khẩu đăng nhập)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams codeParams = matchWrap();
        codeParams.topMargin = dp(10);
        dashboard.addView(adminCodeInput, codeParams);
        lookupButton = button("Kiểm tra tài khoản", false);
        LinearLayout.LayoutParams lookupParams = matchWrap();
        lookupParams.topMargin = dp(12);
        dashboard.addView(lookupButton, lookupParams);
        lookupButton.setOnClickListener(v -> lookupAccount());

        resultText = new TextView(this);
        resultText.setTextSize(14);
        resultText.setTextColor(Color.rgb(39, 39, 42));
        resultText.setPadding(0, dp(20), 0, dp(10));
        dashboard.addView(resultText, matchWrap());

        grantButton = button("Cấp PRO TTS vĩnh viễn", true);
        LinearLayout.LayoutParams grantParams = matchWrap();
        grantParams.topMargin = dp(10);
        dashboard.addView(grantButton, grantParams);
        grantButton.setEnabled(false);
        grantButton.setOnClickListener(v -> grantPro());

        statusText = new TextView(this);
        statusText.setText("Chế độ thử nghiệm · Không cần đăng nhập · Cấp PRO có mã quản trị");
        statusText.setTextSize(13);
        statusText.setTextColor(Color.rgb(113, 113, 122));
        statusText.setPadding(dp(2), dp(16), dp(2), 0);
        root.addView(statusText);
    }

    private void login() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            showStatus("Nhập email và mật khẩu Admin.", true);
            return;
        }
        setBusy(true, "Đang đăng nhập…");
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email);
                body.put("password", password);
                JSONObject response = request("POST", "/auth/v1/token?grant_type=password", body, null, false);
                JSONObject user = response.getJSONObject("user");
                JSONObject appMetadata = user.optJSONObject("app_metadata");
                if (appMetadata == null || !"admin".equals(appMetadata.optString("role"))) {
                    throw new Exception("Tài khoản chưa được cấp quyền Admin.");
                }
                accessToken = response.getString("access_token");
                adminUserId = user.getString("id");
                runOnUiThread(() -> {
                    loginPanel.setVisibility(View.GONE);
                    dashboard.setVisibility(View.VISIBLE);
                    showStatus("Đã đăng nhập Admin.", false);
                    setBusy(false, null);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setBusy(false, null);
                    showStatus("Đăng nhập thất bại: " + e.getMessage(), true);
                });
            }
        });
    }

    private void lookupAccount() {
        String id = accountInput.getText().toString().trim();
        if (id.isEmpty()) {
            showStatus("Vui lòng nhập mã tài khoản.", true);
            return;
        }
        selectedAccountId = id;
        setBusy(true, "Đang kiểm tra tài khoản…");
        executor.execute(() -> {
            try {
                String encoded = URLEncoder.encode(id, "UTF-8");
                JSONArray rows = request("GET",
                        "/rest/v1/contra_entitlements?select=account_id,pro_forever,granted_at&account_id=eq." + encoded,
                        null, accessToken, true).getJSONArray("rows");
                boolean isPro = rows.length() > 0 && rows.getJSONObject(0).optBoolean("pro_forever");
                String grantedAt = rows.length() > 0 ? rows.getJSONObject(0).optString("granted_at", "—") : "Chưa cấp";
                runOnUiThread(() -> {
                    resultText.setText("ID: " + id + "\nTrạng thái: " + (isPro ? "PRO TTS VĨNH VIỄN" : "FREE") + "\nNgày cấp: " + grantedAt);
                    grantButton.setEnabled(!isPro);
                    grantButton.setText(isPro ? "Đã có PRO TTS vĩnh viễn" : "Cấp PRO TTS vĩnh viễn");
                    showStatus(isPro ? "Tài khoản đã có PRO Text To Speech." : "Đã tìm thấy tài khoản để cấp PRO Text To Speech.", false);
                    setBusy(false, null);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setBusy(false, null);
                    showStatus("Tra cứu thất bại: " + e.getMessage(), true);
                });
            }
        });
    }

    private void grantPro() {
        String id = selectedAccountId;
        String adminCode = adminCodeInput.getText().toString();
        if (id == null || id.isEmpty()) {
            showStatus("Hãy kiểm tra tài khoản trước khi cấp PRO.", true);
            return;
        }
        if (adminCode.length() < 20) {
            showStatus("Nhập mã quản trị hợp lệ để cấp PRO.", true);
            return;
        }
        setBusy(true, "Đang cấp PRO vĩnh viễn…");
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(SUPABASE_URL + "/functions/v1/contra-admin-grant-pro");
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);
                connection.setRequestProperty("apikey", SUPABASE_KEY);
                connection.setRequestProperty("x-admin-grant-secret", adminCode);
                connection.setRequestProperty("Content-Type", "application/json");
                JSONObject body = new JSONObject();
                body.put("account_id", id);
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseText = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) responseText.append(line);
                    }
                }
                if (code < 200 || code >= 300) {
                    String detail = "HTTP " + code;
                    try { detail = new JSONObject(responseText.toString()).optString("error", detail); } catch (Exception ignored) { }
                    throw new Exception(detail);
                }
                JSONObject response = new JSONObject(responseText.toString());
                if (!response.optBoolean("ok")) throw new Exception("Máy chủ chưa xác nhận cấp PRO.");
                runOnUiThread(() -> {
                    adminCodeInput.setText("");
                    showStatus("Đã cấp PRO Text To Speech vĩnh viễn cho " + id + ".", false);
                    setBusy(false, null);
                    lookupAccount();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setBusy(false, null);
                    showStatus("Cấp PRO thất bại: " + e.getMessage(), true);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private JSONObject request(String method, String path, JSONObject body, String token, boolean arrayResponse) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(SUPABASE_URL + path).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("apikey", SUPABASE_KEY);
        connection.setRequestProperty("Authorization", "Bearer " + (token == null ? SUPABASE_KEY : token));
        connection.setRequestProperty("Content-Type", "application/json");
        if ("POST".equals(method)) {
            connection.setDoOutput(true);
            if (path.startsWith("/rest/")) {
                connection.setRequestProperty("Prefer", "resolution=merge-duplicates,return=representation");
            }
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
        }
        int code = connection.getResponseCode();
        InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) text.append(line);
            }
        }
        connection.disconnect();
        if (code < 200 || code >= 300) {
            String detail = text.toString();
            try { detail = new JSONObject(detail).optString("message", detail); } catch (Exception ignored) { }
            throw new Exception("HTTP " + code + ": " + detail);
        }
        String result = text.toString();
        if (result.isEmpty()) return new JSONObject();
        if (result.startsWith("[")) {
            JSONObject wrapper = new JSONObject();
            wrapper.put("rows", new JSONArray(result));
            return wrapper;
        }
        return new JSONObject(result);
    }

    private void logout() {
        accessToken = null;
        adminUserId = null;
        selectedAccountId = null;
        accountInput.setText("");
        resultText.setText("");
        grantButton.setEnabled(false);
        dashboard.setVisibility(View.GONE);
        loginPanel.setVisibility(View.VISIBLE);
        passwordInput.setText("");
        showStatus("Đã đăng xuất.", false);
    }

    private LinearLayout panel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        box.setBackgroundColor(Color.WHITE);
        return box;
    }

    private void addTitle(LinearLayout parent, String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(21);
        title.setTextColor(Color.rgb(24, 24, 27));
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        parent.addView(title);
    }

    private void addHint(LinearLayout parent, String text) {
        TextView hint = new TextView(this);
        hint.setText(text);
        hint.setTextSize(13);
        hint.setTextColor(Color.rgb(113, 113, 122));
        hint.setPadding(0, dp(7), 0, dp(16));
        parent.addView(hint);
    }

    private EditText edit(String hint, int inputType) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        input.setBackgroundColor(Color.rgb(250, 250, 250));
        return input;
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(primary ? Color.WHITE : Color.rgb(24, 24, 27));
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                primary ? Color.rgb(24, 24, 27) : Color.rgb(228, 228, 231)));
        return button;
    }

    private void showStatus(String text, boolean error) {
        statusText.setText(text);
        statusText.setTextColor(error ? Color.rgb(185, 28, 28) : Color.rgb(63, 63, 70));
    }

    private void setBusy(boolean busy, String message) {
        if (message != null) showStatus(message, false);
        if (lookupButton != null) lookupButton.setEnabled(!busy);
        if (grantButton != null && busy) grantButton.setEnabled(false);
        // Sign-in is intentionally disabled in temporary test mode.
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
