package com.my.sicachess;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class FirebaseConfig {
    private static final String PREFS = "firebase_config";
    private final SharedPreferences preferences;

    public FirebaseConfig(Context context) {
        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String databaseUrl() {
        return preferences.getString("database_url", "");
    }

    public String webApiKey() {
        return preferences.getString("web_api_key", "");
    }

    public String nickname() {
        return preferences.getString("nickname", "");
    }

    public void save(String databaseUrl, String webApiKey, String nickname) {
        String normalizedUrl = databaseUrl.trim().replaceAll("/+$", "");
        if (!normalizedUrl.isEmpty()
                && !(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://"))) {
            throw new IllegalArgumentException("Database URL must start with https://");
        }
        preferences.edit().putString("database_url", normalizedUrl)
                .putString("web_api_key", webApiKey.trim())
                .putString("nickname", nickname.trim()).apply();
    }

    public boolean isConfigured() {
        return !databaseUrl().isEmpty() && !webApiKey().isEmpty();
    }

    public String verifyConnection() throws Exception {
        if (!isConfigured()) throw new IllegalStateException("Enter the database URL and Web API key first.");
        HttpURLConnection auth = open("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key="
                + webApiKey(), "POST");
        auth.setDoOutput(true);
        auth.setRequestProperty("Content-Type", "application/json");
        byte[] body = "{\"returnSecureToken\":true}".getBytes(StandardCharsets.UTF_8);
        try (OutputStream output = auth.getOutputStream()) {
            output.write(body);
        }
        String authResponse = response(auth);
        if (auth.getResponseCode() < 200 || auth.getResponseCode() >= 300) {
            throw new IllegalStateException(authError(authResponse));
        }
        String token = new JSONObject(authResponse).optString("idToken", "");
        if (token.isEmpty()) throw new IllegalStateException("Firebase did not return a sign-in token.");

        HttpURLConnection database = open(databaseUrl() + "/.json?auth=" + token, "GET");
        String databaseResponse = response(database);
        if (database.getResponseCode() < 200 || database.getResponseCode() >= 300) {
            throw new IllegalStateException("Firebase sign-in worked, but the database rejected its read. "
                    + "Check the database URL and rules. " + authError(databaseResponse));
        }
        return "Connected to Firebase. Anonymous sign-in and database read both worked.";
    }

    private static HttpURLConnection open(String address, String method) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(12_000);
        connection.setReadTimeout(12_000);
        return connection;
    }

    private static String response(HttpURLConnection connection) throws Exception {
        InputStream stream = connection.getResponseCode() >= 400
                ? connection.getErrorStream() : connection.getInputStream();
        StringBuilder text = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) text.append(line);
            }
        }
        return text.toString();
    }

    private static String authError(String response) {
        try {
            JSONObject root = new JSONObject(response);
            String message = root.optJSONObject("error") == null ? ""
                    : root.getJSONObject("error").optString("message", "");
            if (!message.isEmpty()) return message.replace('_', ' ').toLowerCase();
        } catch (Exception ignored) {
            // Return the safe, general response below when Firebase sends a non-JSON error.
        }
        return "Firebase returned an error. Check that Anonymous Authentication is enabled.";
    }
}
