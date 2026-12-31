package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.List;

/** Ratings of everyone who has played on this phone. Kept only on the phone. */
final class Ratings {
    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("elo", Context.MODE_PRIVATE);
    }

    static String myName(Context context) {
        return context.getSharedPreferences("chess", Context.MODE_PRIVATE).getString("me", "You");
    }

    /** A short name with no characters that would upset the list or the other phone. */
    static String clean(String name, String otherwise) {
        String clean = name.replaceAll("[^\\p{L}\\p{M}\\p{N} ]", "").trim();
        if (clean.length() > 16) clean = clean.substring(0, 16).trim();
        return clean.isEmpty() ? otherwise : clean;
    }

    /** The name itself if nobody has it, otherwise the first free one: IC1, IC2 and so on. */
    static String free(java.util.Collection<String> taken, String name) {
        String choice = name;
        for (int i = 1; has(taken, choice); i++) choice = name + i;
        return choice;
    }

    static boolean has(java.util.Collection<String> taken, String name) {
        for (String other : taken) if (other.equalsIgnoreCase(name)) return true;
        return false;
    }

    /**
     * Asks before reusing a name that is already on the leaderboard: it may be the same person
     * coming back, or someone else who should have a new name.
     */
    static void claim(Activity screen, String name, java.util.function.Consumer<String> then) {
        java.util.Set<String> taken = store(screen).getAll().keySet();
        if (!has(taken, name)) {
            then.accept(name);
            return;
        }
        String same = name;
        for (String other : taken) if (other.equalsIgnoreCase(name)) same = other;
        String known = same;
        String next = free(taken, name);
        new AlertDialog.Builder(screen)
                .setTitle("The name " + known + " is taken")
                .setMessage("Is this the same player? If not, use " + next + ".")
                .setPositiveButton("Same player", (d, w) -> then.accept(known))
                .setNegativeButton("Use " + next, (d, w) -> then.accept(next))
                .show();
    }

    /** {rating, games, wins, draws} */
    private static int[] get(Context context, String name) {
        String[] part = store(context).getString(name, "").split(",");
        int[] value = {Elo.START, 0, 0, 0};
        if (part.length == 4) for (int i = 0; i < 4; i++) value[i] = Integer.parseInt(part[i]);
        return value;
    }

    static int rating(Context context, String name) {
        return get(context, name)[0];
    }

    private static void put(Context context, String name, int rating, int[] old, double score) {
        store(context).edit().putString(name, rating + "," + (old[1] + 1) + ","
                + (old[2] + (score == 1 ? 1 : 0)) + "," + (old[3] + (score == 0.5 ? 1 : 0))).apply();
    }

    /** Records a game between two people and says how their ratings changed. */
    static String game(Context context, String first, int firstRating, String second, int secondRating,
                       double firstScore) {
        int one = Elo.after(firstRating, secondRating, firstScore);
        int two = Elo.after(secondRating, firstRating, 1 - firstScore);
        put(context, first, one, get(context, first), firstScore);
        put(context, second, two, get(context, second), 1 - firstScore);
        return first + ": " + firstRating + " → " + one + "\n" + second + ": " + secondRating + " → " + two;
    }

    /** Records a game against a computer player of a fixed strength. */
    static String against(Context context, String name, int botRating, double score) {
        int[] old = get(context, name);
        int now = Elo.after(old[0], botRating, score);
        put(context, name, now, old, score);
        return name + ": " + old[0] + " → " + now;
    }

    static void board(Activity screen) {
        List<String> names = new ArrayList<>(store(screen).getAll().keySet());
        names.sort((x, y) -> rating(screen, y) - rating(screen, x));
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            int[] v = get(screen, names.get(i));
            text.append(i + 1).append(". ").append(names.get(i)).append("  ").append(v[0])
                    .append("\n     ").append(v[1]).append(" played, ").append(v[2]).append(" won, ")
                    .append(v[3]).append(" drawn\n");
        }
        new AlertDialog.Builder(screen)
                .setTitle("Leaderboard (this phone)")
                .setMessage(names.isEmpty() ? "No rated games yet. Everyone starts at " + Elo.START + "."
                        : text.toString().trim())
                .setPositiveButton("OK", null)
                .setNeutralButton("My name", (d, w) -> rename(screen))
                .show();
    }

    private static void rename(Activity screen) {
        EditText field = new EditText(screen);
        String old = myName(screen);
        field.setText(old);
        new AlertDialog.Builder(screen)
                .setTitle("Your player name")
                .setView(field)
                .setPositiveButton("Save", (d, w) -> {
                    String name = clean(field.getText().toString(), old);
                    screen.getSharedPreferences("chess", Context.MODE_PRIVATE).edit().putString("me", name).apply();
                    // Another player's name is not taken over.
                    if (!name.equalsIgnoreCase(old) && has(store(screen).getAll().keySet(), name)) {
                        String next = free(store(screen).getAll().keySet(), name);
                        screen.getSharedPreferences("chess", Context.MODE_PRIVATE).edit().putString("me", old).apply();
                        new AlertDialog.Builder(screen)
                                .setMessage("The name " + name + " is taken. Try " + next + ".")
                                .setPositiveButton("OK", (x, y) -> rename(screen))
                                .show();
                        return;
                    }
                    // Your rating moves with you.
                    String mine = store(screen).getString(old, null);
                    if (mine != null) {
                        store(screen).edit().remove(old).putString(name, mine).apply();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
