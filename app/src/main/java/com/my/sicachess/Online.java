package com.my.sicachess;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Sica's own online chess server, kept in a Firebase Realtime Database. Each phone signs in without
 * an email or password. Call everything from one background thread.
 */
final class Online {
    /** Filled in once the owner's server exists, so that players do not have to type them. */
    static final String DATABASE = "";
    static final String API_KEY = "";

    private final SharedPreferences store;
    private final FirebaseConfig shared;
    private String token = "";
    private long tokenAt;

    Online(Context context) {
        store = context.getSharedPreferences("online", Context.MODE_PRIVATE);
        shared = new FirebaseConfig(context);
    }

    String database() {
        return DATABASE.isEmpty() ? store.getString("database", shared.databaseUrl()) : DATABASE;
    }

    String apiKey() {
        return API_KEY.isEmpty() ? store.getString("key", shared.webApiKey()) : API_KEY;
    }

    boolean configured() {
        return validDatabase(database()) && !apiKey().isEmpty();
    }

    /** Only Firebase's own addresses are accepted. */
    static boolean validDatabase(String address) {
        return address.matches("https://[a-z0-9-]+(\\.[a-z0-9-]+)?\\.(firebaseio\\.com|firebasedatabase\\.app)/?");
    }

    void setup(String address, String key) {
        store.edit().clear().putString("database", address).putString("key", key).apply();
        token = "";
    }

    String uid() {
        return store.getString("uid", "");
    }

    String pending() {
        return store.getString("pending", "");
    }

    void pending(String game) {
        store.edit().putString("pending", game).apply();
    }

    /** How a name is stored, so that IC, ic and I C are the same name. */
    static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replace(" ", "");
    }

    void signIn() throws IOException, JSONException {
        if (!token.isEmpty() && System.currentTimeMillis() - tokenAt < 45 * 60 * 1000) return;
        String refresh = store.getString("refresh", "");
        if (refresh.isEmpty()) {
            JSONObject made = new JSONObject(send("POST",
                    "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=" + apiKey(),
                    "{\"returnSecureToken\":true}"));
            token = made.getString("idToken");
            store.edit().putString("refresh", made.getString("refreshToken"))
                    .putString("uid", made.getString("localId")).apply();
        } else {
            JSONObject fresh = new JSONObject(send("POST",
                    "https://securetoken.googleapis.com/v1/token?key=" + apiKey(),
                    "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refresh, "UTF-8")));
            token = fresh.getString("id_token");
            store.edit().putString("refresh", fresh.getString("refresh_token")).apply();
        }
        tokenAt = System.currentTimeMillis();
    }

    private String address(String path, String query) throws IOException, JSONException {
        signIn();
        StringBuilder out = new StringBuilder(database().replaceAll("/$", ""));
        for (String part : path.split("/")) {
            if (!part.isEmpty()) out.append('/').append(URLEncoder.encode(part, "UTF-8"));
        }
        if (path.isEmpty()) out.append('/');
        return out.append(".json?auth=").append(token).append(query).toString();
    }

    /** The object stored at a path, or null if there is none. */
    JSONObject get(String path, String query) throws IOException, JSONException {
        String text = send("GET", address(path, query), null).trim();
        return text.startsWith("{") ? new JSONObject(text) : null;
    }

    JSONObject get(String path) throws IOException, JSONException {
        return get(path, "");
    }

    void put(String path, Object value) throws IOException, JSONException {
        send("PUT", address(path, ""), value.toString());
    }

    /** Writes several places at once: either all are written or none. */
    void update(JSONObject values) throws IOException, JSONException {
        send("PATCH", address("", ""), values.toString());
    }

    void delete(String path) throws IOException, JSONException {
        send("DELETE", address(path, ""), null);
    }

    static JSONObject now() throws JSONException {
        return new JSONObject().put(".sv", "timestamp");
    }

    /** The server said no. */
    static final class Refused extends IOException {
        final int code;
        /** The server's own words for what is wrong, if it gave any. */
        final String reason;
        Refused(int code, String reason) {
            super("The server said no (" + code + "). " + reason);
            this.code = code;
            this.reason = reason;
        }
    }

    private static String send(String method, String address, String body) throws IOException {
        HttpURLConnection line = (HttpURLConnection) new URL(address).openConnection();
        try {
            line.setConnectTimeout(10000);
            line.setReadTimeout(10000);
            // Java cannot send PATCH itself; Firebase accepts it named in a header.
            line.setRequestMethod(method.equals("PATCH") ? "POST" : method);
            if (method.equals("PATCH")) line.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            if (body != null) {
                line.setDoOutput(true);
                line.setRequestProperty("Content-Type",
                        body.startsWith("grant_type=") ? "application/x-www-form-urlencoded" : "application/json");
                try (OutputStream out = line.getOutputStream()) {
                    out.write(body.getBytes("UTF-8"));
                }
            }
            int code = line.getResponseCode();
            if (code != 200) {
                InputStream wrong = line.getErrorStream();
                throw new Refused(code, wrong == null ? "" : reason(read(wrong)));
            }
            return read(line.getInputStream());
        } finally {
            line.disconnect();
        }
    }

    private static String read(InputStream stream) throws IOException {
        try (InputStream in = stream) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] part = new byte[4096];
            for (int n; (n = in.read(part)) > 0; ) bytes.write(part, 0, n);
            return bytes.toString("UTF-8");
        }
    }

    /** Picks the message out of an error: {"error":{"message":"..."}} or {"error":"..."}. */
    static String reason(String answer) {
        try {
            JSONObject all = new JSONObject(answer);
            JSONObject error = all.optJSONObject("error");
            return error != null ? error.optString("message") : all.optString("error");
        } catch (JSONException e) {
            return "";
        }
    }

    /** What to do about a refusal, in simple words. */
    static String advice(String reason) {
        if (reason.contains("API key not valid")) return "The Web API Key is wrong. Copy it again in Server setup.";
        if (reason.contains("ADMIN_ONLY_OPERATION") || reason.contains("OPERATION_NOT_ALLOWED")) {
            return "Turn on Anonymous: Firebase, Authentication, Sign-in method, Anonymous, Enable, Save.";
        }
        if (reason.contains("CONFIGURATION_NOT_FOUND")) {
            return "Authentication is not started. In Firebase open Authentication, tap Get started, then enable Anonymous.";
        }
        if (reason.contains("Permission denied")) return "Paste the server rules in Realtime Database, Rules, and Publish.";
        return "A parent should check the server setup and rules.";
    }

    /**
     * The positions of a stored game. A move counts only if it was written by the player whose turn
     * it was and is legal. The moves made are added to the list given.
     */
    /** The square in "secret e2", if it is one of that side's starting pawns, else -1. */
    static int secretSquare(String entry, int side) {
        if (!entry.matches("secret [a-h][27]")) return -1;
        String square = entry.substring(7);
        int rank = side == 0 ? 2 : 7;
        if (square.charAt(1) - '0' != rank) return -1;
        return (8 - rank) * 8 + square.charAt(0) - 'a';
    }

    static List<Chess> replay(JSONObject game, List<Chess.Move> played) {
        List<Chess> positions = new ArrayList<>();
        Chess now = new Chess();
        positions.add(now);
        JSONObject moves = game.optJSONObject("moves");
        int first = 0;
        // A Secret Queen game begins with White's and then Black's hidden pawn.
        if (game.optBoolean("secret")) {
            for (int side = 0; side < 2; side++) {
                JSONObject entry = moves == null ? null : moves.optJSONObject("m" + side);
                int square = entry == null ? -1 : secretSquare(entry.optString("m"), side);
                if (square < 0 || !entry.optString("by").equals(game.optString(side == 0 ? "white" : "black"))) break;
                now.secret[side] = square;
                first++;
            }
            if (first < 2) return positions;
        }
        for (int i = first; moves != null; i++) {
            JSONObject entry = moves.optJSONObject("m" + i);
            if (entry == null || !entry.optString("by").equals(game.optString(now.white ? "white" : "black"))) break;
            // An illegal try makes the other side's hidden queen show itself. The turn does not pass.
            if (entry.optString("m").equals("reveal")) {
                now.reveal(now.white ? 1 : 0);
                continue;
            }
            Chess.Move m = now.find(entry.optString("m"));
            if (m == null) break;
            if (played != null) played.add(m);
            now = now.after(m);
            positions.add(now);
        }
        return positions;
    }
}
