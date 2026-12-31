package com.my.sicachess;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class RatingBook {
    private static final int K_FACTOR = 32;
    private final SharedPreferences preferences;

    public RatingBook(Context context) {
        preferences = context.getSharedPreferences("sica_ratings", Context.MODE_PRIVATE);
    }

    public int rating(String name) {
        return preferences.getInt(key(name), 1200);
    }

    public void record(String name, String opponent, double score) {
        int current = rating(name);
        int updated = updateRating(current, rating(opponent), score);
        preferences.edit().putInt(key(name), updated).apply();
    }

    public void recordAgainstRating(String name, int opponentRating, double score) {
        int updated = updateRating(rating(name), opponentRating, score);
        preferences.edit().putInt(key(name), updated).apply();
    }

    public void recordLocalGame(String whiteName, String blackName, double whiteScore) {
        int white = rating(whiteName);
        int black = rating(blackName);
        int newWhite = updateRating(white, black, whiteScore);
        int newBlack = updateRating(black, white, 1.0 - whiteScore);
        preferences.edit().putInt(key(whiteName), newWhite)
                .putInt(key(blackName), newBlack).apply();
    }

    public List<String> leaderboard() {
        Map<String, ?> values = preferences.getAll();
        List<String> rows = new ArrayList<>();
        rows.add("Player — " + rating("Player"));
        rows.add("Player 1 — " + rating("Player 1"));
        rows.add("Player 2 — " + rating("Player 2"));
        for (Map.Entry<String, ?> entry : values.entrySet()) {
            if (entry.getKey().startsWith("elo.") && entry.getValue() instanceof Integer) {
                String name = entry.getKey().substring(4);
                boolean known = false;
                for (String row : rows) {
                    if (row.startsWith(name + " — ")) {
                        known = true;
                        break;
                    }
                }
                if (!known) rows.add(name + " — " + entry.getValue());
            }
        }
        rows.sort(Comparator.comparingInt(RatingBook::scoreFromRow).reversed());
        return rows;
    }

    public static int updateRating(int rating, int opponentRating, double score) {
        if (score < 0 || score > 1) throw new IllegalArgumentException("Score must be between 0 and 1");
        double expected = 1.0 / (1.0 + Math.pow(10.0, (opponentRating - rating) / 400.0));
        return (int) Math.round(rating + K_FACTOR * (score - expected));
    }

    private static int scoreFromRow(String row) {
        int separator = row.lastIndexOf(" — ");
        return Integer.parseInt(row.substring(separator + 3));
    }

    private static String key(String name) {
        return "elo." + name;
    }
}
