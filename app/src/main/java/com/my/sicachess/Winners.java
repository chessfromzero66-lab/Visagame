package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Counts wins for each name across all games on this phone. */
final class Winners {
    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("winners", Context.MODE_PRIVATE);
    }

    static void add(Context context, String name) {
        store(context).edit().putInt(name.trim(), store(context).getInt(name.trim(), 0) + 1).apply();
    }

    static String board(Map<String, ?> wins) {
        List<String> names = new ArrayList<>(wins.keySet());
        names.sort((a, b) -> (Integer) wins.get(b) - (Integer) wins.get(a));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            out.append(i + 1).append(". ").append(names.get(i)).append(": ")
                    .append(wins.get(names.get(i))).append(" wins\n");
        }
        return out.length() == 0 ? "No winners yet. Play a game!" : out.toString().trim();
    }

    static void show(Activity activity) {
        new AlertDialog.Builder(activity).setTitle("🏆 Winners board")
                .setMessage(board(store(activity).getAll()))
                .setPositiveButton("OK", null)
                .setNeutralButton("Clear", (d, w) -> new AlertDialog.Builder(activity)
                        .setMessage("Clear all wins?")
                        .setPositiveButton("Clear", (x, y) -> store(activity).edit().clear().apply())
                        .setNegativeButton("Keep", null).show())
                .show();
    }

    /** The name saved for a side, "White" or "Black". */
    static String chessName(Context context, boolean white) {
        SharedPreferences names = context.getSharedPreferences("chess_names", Context.MODE_PRIVATE);
        return names.getString(white ? "white" : "black", white ? "White" : "Black");
    }

    /** Asks for the chess players' names. With one player only that side is asked. */
    static void askChessNames(Activity activity, boolean two, boolean whiteSide, Runnable then) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText[] fields = new EditText[2];
        for (int i = 0; i < 2; i++) {
            boolean white = i == 0;
            if (!two && white != whiteSide) continue;
            fields[i] = new EditText(activity);
            fields[i].setHint(two ? (white ? "White player's name" : "Black player's name") : "Your name");
            fields[i].setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            fields[i].setText(chessName(activity, white));
            box.addView(fields[i]);
        }
        new AlertDialog.Builder(activity).setTitle("Who is playing?").setView(box)
                .setPositiveButton("Play", (d, w) -> {
                    SharedPreferences.Editor names = activity
                            .getSharedPreferences("chess_names", Context.MODE_PRIVATE).edit();
                    for (int i = 0; i < 2; i++) {
                        if (fields[i] == null) continue;
                        String name = fields[i].getText().toString().trim();
                        names.putString(i == 0 ? "white" : "black", name.isEmpty() ? (i == 0 ? "White" : "Black") : name);
                    }
                    names.apply();
                    if (then != null) then.run();
                })
                .show();
    }

    /** "Winner: A. Out: B." after a checkmate, and notes the win. The computer is not noted. */
    static String chessResult(Context context, boolean whiteWon, boolean computer, boolean computerWhite) {
        String winner = computer && whiteWon == computerWhite ? "Computer" : chessName(context, whiteWon);
        String loser = computer && !whiteWon == computerWhite ? "Computer" : chessName(context, !whiteWon);
        if (!winner.equals("Computer")) add(context, winner);
        return "Winner: " + winner + ". Out: " + loser + ".";
    }
}
