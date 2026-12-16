package com.genesis.life;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.webkit.*;

import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> picker;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private volatile boolean closed;

    private static final int PICK_IMAGE = 100;
    private static final int CREATE_BACKUP = 101;
    private static final int RESTORE_BACKUP = 102;

    private static final String API_KEY_ALIAS = "genesis_api_key_aes_v1";
    private static final String DATA_KEY_ALIAS = "genesis_data_aes_v1";
    private static final String PREFS_API = "genesis_api_secure_v1";
    private static final String PREFS_DATA = "genesis_data_secure_v1";
    private static final String BACKUP_AAD = "GENESIS_BACKUP_V1";
    private static final int BACKUP_ITERATIONS = 310000;
    private static final int MAX_STATE_BYTES = 10 * 1024 * 1024;
    private static final int MAX_BACKUP_BYTES = 15 * 1024 * 1024;

    private String pendingCallbackId;
    private String pendingPassphrase;
    private String pendingStateJson;
    private int pendingRequestCode;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        WebView.setWebContentsDebuggingEnabled(false);
        web.addJavascriptInterface(new Bridge(), "GenesisNative");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if ("https://appassets.androidplatform.net/index.html".equals(request.getUrl().toString())) {
                    try {
                        return new WebResourceResponse("text/html", "UTF-8", getAssets().open("index.html"));
                    } catch (IOException ex) {
                        byte[] message = "App asset missing".getBytes(StandardCharsets.UTF_8);
                        return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(message));
                    }
                }
                String scheme = request.getUrl().getScheme();
                if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
                    return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (picker != null) picker.onReceiveValue(null);
                picker = callback;
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("image/*");
                    startActivityForResult(intent, PICK_IMAGE);
                    return true;
                } catch (Exception ex) {
                    picker.onReceiveValue(null);
                    picker = null;
                    return true;
                }
            }
        });

        web.loadUrl("https://appassets.androidplatform.net/index.html");
        ReminderService.refresh(this);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE && picker != null) {
            picker.onReceiveValue(resultCode == RESULT_OK && data != null && data.getData() != null
                    ? new Uri[]{data.getData()} : null);
            picker = null;
            return;
        }

        if (requestCode == CREATE_BACKUP || requestCode == RESTORE_BACKUP) {
            String callbackId = pendingCallbackId;
            String passphrase = pendingPassphrase;
            String stateJson = pendingStateJson;
            clearPendingBackup();

            if (callbackId == null) return;
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                deliverBackup(callbackId, -1, "작업이 취소됐어요.");
                return;
            }

            Uri uri = data.getData();
            if (requestCode == CREATE_BACKUP) {
                executor.execute(() -> {
                    try {
                        byte[] backup = encryptBackup(stateJson, passphrase);
                        try (OutputStream output = getContentResolver().openOutputStream(uri, "w")) {
                            if (output == null) throw new IOException("백업 파일을 저장할 수 없어요.");
                            output.write(backup);
                            output.flush();
                        }
                        deliverBackup(callbackId, 0, "암호화 백업 파일을 저장했어요.");
                    } catch (Exception ex) {
                        deliverBackup(callbackId, -2, safeMessage(ex, "백업 파일을 만들지 못했어요."));
                    }
                });
            } else {
                executor.execute(() -> {
                    try {
                        byte[] fileBytes = readLimited(uri, MAX_BACKUP_BYTES);
                        String restored = decryptBackup(fileBytes, passphrase);
                        deliverBackup(callbackId, 1, restored);
                    } catch (Exception ex) {
                        deliverBackup(callbackId, -2, safeMessage(ex, "백업을 복원하지 못했어요."));
                    }
                });
            }
        }
    }

    private static synchronized SecretKey getOrCreateKeystoreKey(String alias) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(alias)) {
            return (SecretKey) store.getKey(alias, null);
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    private String readApiKey() { return readApiKey(this); }

    static String readApiKey(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_API, MODE_PRIVATE);
            String ivText = prefs.getString("api_iv", null);
            String encryptedText = prefs.getString("api_ciphertext", null);
            if (ivText == null || encryptedText == null) return "";
            byte[] iv = Base64.decode(ivText, Base64.NO_WRAP);
            byte[] encrypted = Base64.decode(encryptedText, Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(API_KEY_ALIAS), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return "";
        }
    }

    private static boolean validStorageKey(String key) {
        return key != null && key.matches("[A-Za-z0-9._-]{1,128}");
    }

    private String getSecureValue(String key) { return getSecureValue(this, key); }

    static String getSecureValue(Context context, String key) {
        if (!validStorageKey(key)) return "__GENESIS_STORAGE_ERROR__";
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_DATA, MODE_PRIVATE);
            String stored = prefs.getString("value_" + key, null);
            if (stored == null) return null;
            byte[] combined = Base64.decode(stored, Base64.NO_WRAP);
            if (combined.length < 29) return "__GENESIS_STORAGE_ERROR__";
            byte[] iv = new byte[12];
            byte[] ciphertext = new byte[combined.length - 12];
            System.arraycopy(combined, 0, iv, 0, 12);
            System.arraycopy(combined, 12, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(DATA_KEY_ALIAS), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return "__GENESIS_STORAGE_ERROR__";
        }
    }

    private synchronized boolean setSecureValue(String key, String value) {
        if (!validStorageKey(key) || value == null) return false;
        byte[] plain = value.getBytes(StandardCharsets.UTF_8);
        if (plain.length > MAX_STATE_BYTES) return false;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey(DATA_KEY_ALIAS));
            byte[] ciphertext = cipher.doFinal(plain);
            byte[] combined = new byte[cipher.getIV().length + ciphertext.length];
            System.arraycopy(cipher.getIV(), 0, combined, 0, cipher.getIV().length);
            System.arraycopy(ciphertext, 0, combined, cipher.getIV().length, ciphertext.length);
            return getSharedPreferences(PREFS_DATA, MODE_PRIVATE).edit()
                    .putString("value_" + key, Base64.encodeToString(combined, Base64.NO_WRAP))
                    .commit();
        } catch (Exception ex) {
            return false;
        }
    }

    private synchronized boolean removeSecureValue(String key) {
        if (!validStorageKey(key)) return false;
        return getSharedPreferences(PREFS_DATA, MODE_PRIVATE).edit().remove("value_" + key).commit();
    }

    private void deliverCalendar(String id, int status, String body) {
        runOnUiThread(() -> {
            if (!closed && web != null) web.evaluateJavascript("window.nativeCalendarReply(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(body) + ")", null);
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 201 && web != null) web.evaluateJavascript("window.refreshCalendarPermission && window.refreshCalendarPermission()", null);
    }

    public class Bridge {
        @JavascriptInterface
        public boolean calendarAllowed() { return checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED; }

        @JavascriptInterface
        public void requestCalendarPermission() {
            runOnUiThread(() -> {
                if (calendarAllowed()) return;
                if (getPreferences(MODE_PRIVATE).getBoolean("calendar_asked", false) && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) {
                    try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } catch (Exception ignored) {}
                } else {
                    getPreferences(MODE_PRIVATE).edit().putBoolean("calendar_asked", true).apply();
                    requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, 201);
                }
            });
        }

        @JavascriptInterface
        public boolean readCalendar(String id, int days) {
            if (id == null || !id.matches("[0-9]{1,12}") || (days != 7 && days != 30 && days != 90) || !calendarAllowed() || closed) return false;
            try {
                executor.execute(() -> {
                    try { deliverCalendar(id, 1, DeviceCalendar.upcoming(MainActivity.this, days).toString()); }
                    catch (SecurityException ex) { deliverCalendar(id, 0, "캘린더 읽기 권한을 확인해 주세요."); }
                    catch (Exception ex) { deliverCalendar(id, 0, "기기 캘린더를 읽을 수 없어요."); }
                });
                return true;
            } catch (RuntimeException ex) { return false; }
        }

        @JavascriptInterface
        public boolean exportCalendar(String id, String title, String date, String time, int minutes) {
            if (id == null || !id.matches("[0-9]{1,12}") || title == null || title.trim().isEmpty() || title.length() > 300 || closed) return false;
            final Intent intent;
            try { intent = DeviceCalendar.createIntent(title, date, time, minutes); }
            catch (Exception ex) { return false; }
            runOnUiThread(() -> {
                try { startActivity(intent); deliverCalendar(id, 2, "캘린더에서 내용을 확인하고 직접 저장해 주세요."); }
                catch (Exception ex) { deliverCalendar(id, 0, "일정을 저장할 캘린더 앱이 없거나 열 수 없어요."); }
            });
            return true;
        }

        @JavascriptInterface
        public boolean notificationsAllowed() { return ReminderService.allowed(MainActivity.this); }

        @JavascriptInterface
        public void requestNotifications() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        && !getPreferences(MODE_PRIVATE).getBoolean("notification_asked", false)) {
                    getPreferences(MODE_PRIVATE).edit().putBoolean("notification_asked", true).apply();
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 200);
                } else {
                    Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
                    startActivity(i);
                }
            });
        }

        @JavascriptInterface
        public boolean testNotification() { return ReminderService.test(MainActivity.this); }

        @JavascriptInterface
        public boolean remindersScheduled() { return ReminderService.isScheduled(MainActivity.this); }

        @JavascriptInterface
        public String getSecureValue(String key) {
            return MainActivity.this.getSecureValue(key);
        }

        @JavascriptInterface
        public boolean setSecureValue(String key, String value) {
            boolean ok = MainActivity.this.setSecureValue(key, value);
            if (ok && "genesis.life.v1".equals(key)) ReminderService.refresh(MainActivity.this, value);
            return ok;
        }

        @JavascriptInterface
        public boolean removeSecureValue(String key) {
            boolean ok = MainActivity.this.removeSecureValue(key);
            if (ok && "genesis.life.v1".equals(key)) ReminderService.refresh(MainActivity.this);
            return ok;
        }

        @JavascriptInterface
        public boolean hasApiKey() {
            return !readApiKey().isEmpty();
        }

        @JavascriptInterface
        public boolean setApiKey(String value) {
            if (value == null) return false;
            if (value.trim().isEmpty()) return clearApiKey();
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey(API_KEY_ALIAS));
                byte[] encrypted = cipher.doFinal(value.trim().getBytes(StandardCharsets.UTF_8));
                SharedPreferences prefs = getSharedPreferences(PREFS_API, MODE_PRIVATE);
                return prefs.edit()
                        .putString("api_iv", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                        .putString("api_ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                        .commit();
            } catch (Exception ex) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean clearApiKey() {
            return getSharedPreferences(PREFS_API, MODE_PRIVATE).edit().clear().commit();
        }

        @JavascriptInterface
        public void request(String id, String model, String method, String body) {
            if (id == null || !id.matches("[0-9]+")) return;
            String key = readApiKey();
            if (model == null || !model.matches("[A-Za-z0-9._-]{1,100}")
                    || !("generateContent".equals(method) || "embedContent".equals(method))
                    || key.isEmpty() || body == null || body.length() > 12000000) {
                deliver(id, 400, "잘못된 요청 또는 API 키가 없습니다.");
                return;
            }
            executor.execute(() -> {
                HttpURLConnection connection = null;
                try {
                    URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":" + method);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setInstanceFollowRedirects(false);
                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(20000);
                    connection.setReadTimeout(60000);
                    connection.setRequestProperty("Content-Type", "application/json");
                    connection.setRequestProperty("x-goog-api-key", key);
                    connection.setDoOutput(true);
                    try (OutputStream output = connection.getOutputStream()) {
                        output.write(body.getBytes(StandardCharsets.UTF_8));
                    }
                    int status = connection.getResponseCode();
                    InputStream input = status >= 200 && status < 300
                            ? connection.getInputStream() : connection.getErrorStream();
                    String response = "";
                    if (input != null) {
                        try (InputStream stream = input; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                            byte[] chunk = new byte[4096];
                            int count;
                            while ((count = stream.read(chunk)) != -1) {
                                buffer.write(chunk, 0, count);
                                if (buffer.size() > 4000000) throw new IOException("response too large");
                            }
                            response = buffer.toString("UTF-8");
                        }
                    }
                    deliver(id, status, response);
                } catch (Exception ex) {
                    deliver(id, 0, "네트워크 요청 실패. 연결 상태를 확인해 주세요.");
                } finally {
                    if (connection != null) connection.disconnect();
                }
            });
        }

        @JavascriptInterface
        public boolean startBackup(String passphrase, String stateJson, String callbackId) {
            if (!validPassphrase(passphrase) || stateJson == null || callbackId == null
                    || !callbackId.matches("[0-9]+")
                    || stateJson.getBytes(StandardCharsets.UTF_8).length > MAX_STATE_BYTES) return false;
            synchronized (MainActivity.this) {
                if (pendingRequestCode != 0) return false;
                pendingRequestCode = CREATE_BACKUP;
                pendingCallbackId = callbackId;
                pendingPassphrase = passphrase;
                pendingStateJson = stateJson;
            }
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("application/octet-stream");
                    String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
                    intent.putExtra(Intent.EXTRA_TITLE, "GENESIS_backup_" + stamp + ".gbackup");
                    startActivityForResult(intent, CREATE_BACKUP);
                } catch (Exception ex) {
                    String id = pendingCallbackId;
                    clearPendingBackup();
                    if (id != null) deliverBackup(id, -2, "파일 저장 위치를 열지 못했어요.");
                }
            });
            return true;
        }

        @JavascriptInterface
        public boolean startRestore(String passphrase, String callbackId) {
            if (!validPassphrase(passphrase) || callbackId == null || !callbackId.matches("[0-9]+")) return false;
            synchronized (MainActivity.this) {
                if (pendingRequestCode != 0) return false;
                pendingRequestCode = RESTORE_BACKUP;
                pendingCallbackId = callbackId;
                pendingPassphrase = passphrase;
                pendingStateJson = null;
            }
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/octet-stream", "application/json"});
                    startActivityForResult(intent, RESTORE_BACKUP);
                } catch (Exception ex) {
                    String id = pendingCallbackId;
                    clearPendingBackup();
                    if (id != null) deliverBackup(id, -2, "백업 파일 선택 창을 열지 못했어요.");
                }
            });
            return true;
        }
    }

    private static boolean validPassphrase(String passphrase) {
        return passphrase != null && passphrase.length() >= 10 && passphrase.length() <= 128;
    }

    private synchronized void clearPendingBackup() {
        pendingRequestCode = 0;
        pendingCallbackId = null;
        pendingPassphrase = null;
        pendingStateJson = null;
    }

    private byte[] encryptBackup(String stateJson, String passphrase) throws Exception {
        JSONObject envelope = new JSONObject();
        envelope.put("format", "GENESIS_BACKUP");
        envelope.put("schemaVersion", 1);
        envelope.put("createdAt", System.currentTimeMillis());
        envelope.put("data", new JSONObject(stateJson));
        byte[] plain = envelope.toString().getBytes(StandardCharsets.UTF_8);
        if (plain.length > MAX_STATE_BYTES) throw new IOException("백업 데이터가 너무 커요.");

        byte[] salt = new byte[16];
        byte[] iv = new byte[12];
        SecureRandom random = new SecureRandom();
        random.nextBytes(salt);
        random.nextBytes(iv);

        SecretKeySpec key = deriveBackupKey(passphrase, salt, BACKUP_ITERATIONS);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
        cipher.updateAAD(BACKUP_AAD.getBytes(StandardCharsets.UTF_8));
        byte[] ciphertext = cipher.doFinal(plain);

        JSONObject file = new JSONObject();
        file.put("format", "GENESIS_ENCRYPTED_BACKUP");
        file.put("version", 1);
        file.put("kdf", "PBKDF2WithHmacSHA256");
        file.put("iterations", BACKUP_ITERATIONS);
        file.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP));
        file.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP));
        file.put("ciphertext", Base64.encodeToString(ciphertext, Base64.NO_WRAP));
        byte[] result = file.toString().getBytes(StandardCharsets.UTF_8);
        if (result.length > MAX_BACKUP_BYTES) throw new IOException("백업 파일이 너무 커요.");
        return result;
    }

    private String decryptBackup(byte[] fileBytes, String passphrase) throws Exception {
        if (fileBytes == null || fileBytes.length == 0 || fileBytes.length > MAX_BACKUP_BYTES) {
            throw new IOException("올바른 백업 파일이 아니에요.");
        }
        JSONObject file = new JSONObject(new String(fileBytes, StandardCharsets.UTF_8));
        if (!"GENESIS_ENCRYPTED_BACKUP".equals(file.optString("format"))
                || file.optInt("version", -1) != 1
                || !"PBKDF2WithHmacSHA256".equals(file.optString("kdf"))) {
            throw new IOException("지원하지 않는 백업 형식이에요.");
        }
        int iterations = file.optInt("iterations", -1);
        if (iterations < 100000 || iterations > 600000) throw new IOException("백업 보안 설정이 올바르지 않아요.");
        byte[] salt = Base64.decode(file.getString("salt"), Base64.NO_WRAP);
        byte[] iv = Base64.decode(file.getString("iv"), Base64.NO_WRAP);
        byte[] ciphertext = Base64.decode(file.getString("ciphertext"), Base64.NO_WRAP);
        if (salt.length != 16 || iv.length != 12 || ciphertext.length < 16 || ciphertext.length > MAX_STATE_BYTES + 64) {
            throw new IOException("백업 파일의 데이터가 손상됐어요.");
        }

        SecretKeySpec key = deriveBackupKey(passphrase, salt, iterations);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        cipher.updateAAD(BACKUP_AAD.getBytes(StandardCharsets.UTF_8));
        byte[] plain = cipher.doFinal(ciphertext);
        if (plain.length > MAX_STATE_BYTES) throw new IOException("복원할 데이터가 너무 커요.");

        JSONObject envelope = new JSONObject(new String(plain, StandardCharsets.UTF_8));
        if (!"GENESIS_BACKUP".equals(envelope.optString("format"))
                || envelope.optInt("schemaVersion", -1) != 1
                || !(envelope.opt("data") instanceof JSONObject)) {
            throw new IOException("GENESIS 백업 데이터가 아니에요.");
        }
        return envelope.toString();
    }

    private SecretKeySpec deriveBackupKey(String passphrase, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256);
        try {
            byte[] encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(encoded, "AES");
        } finally {
            spec.clearPassword();
        }
    }

    private byte[] readLimited(Uri uri, int limit) throws Exception {
        try (InputStream input = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (input == null) throw new IOException("백업 파일을 읽을 수 없어요.");
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                if (output.size() > limit) throw new IOException("백업 파일 크기가 제한을 초과했어요.");
            }
            return output.toByteArray();
        }
    }

    private static String safeMessage(Exception ex, String fallback) {
        String message = ex.getMessage();
        if (message == null || message.trim().isEmpty()) return fallback;
        if (message.toLowerCase(Locale.ROOT).contains("tag") || message.toLowerCase(Locale.ROOT).contains("mac")) {
            return "비밀번호가 틀렸거나 백업 파일이 손상됐어요.";
        }
        return message.length() > 180 ? message.substring(0, 180) : message;
    }

    private void deliver(String id, int status, String body) {
        runOnUiThread(() -> {
            if (!closed && web != null) {
                web.evaluateJavascript("window.nativeReply(" + id + "," + status + "," + JSONObject.quote(body) + ")", null);
            }
        });
    }

    private void deliverBackup(String id, int status, String body) {
        runOnUiThread(() -> {
            if (!closed && web != null) {
                web.evaluateJavascript("window.nativeBackupReply(" + JSONObject.quote(id) + "," + status + "," + JSONObject.quote(body) + ")", null);
            }
        });
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.goBack()", value -> {
            if ("false".equals(value)) super.onBackPressed();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript("window.refreshNotificationStatus && window.refreshNotificationStatus();window.refreshCalendarPermission && window.refreshCalendarPermission()", null);
    }

    @Override
    protected void onDestroy() {
        closed = true;
        if (picker != null) picker.onReceiveValue(null);
        clearPendingBackup();
        executor.shutdownNow();
        if (web != null) {
            web.removeJavascriptInterface("GenesisNative");
            web.destroy();
        }
        super.onDestroy();
    }
}
