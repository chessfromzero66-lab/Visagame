package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/** Names, screens and winners that the newer games share. */
abstract class GameBase extends Activity {
    static final int[] COLORS = {0xffef4444, 0xff3b82f6, 0xff22c55e, 0xfff59e0b,
            0xffa855f7, 0xff14b8a6, 0xffec4899, 0xff94a3b8};
    final List<String> names = new ArrayList<>();
    private int count;
    boolean playing;
    LinearLayout page;
    private CountDownTimer clock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** One person against the computer: every seat after the first is a computer. */
    boolean computer;

    abstract String game();
    abstract String rules();
    abstract int min();
    abstract int max();
    abstract void start();

    boolean computerAllowed() {
        return true;
    }

    final boolean isBot(int player) {
        return computer && player > 0;
    }

    /** A computer player's move, after a short pause. Leaving the screen cancels it. */
    final void later(Runnable move) {
        handler.postDelayed(move, 1200);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        count = min();
        setup();
    }

    @Override
    public void onBackPressed() {
        if (!playing) {
            super.onBackPressed();
            return;
        }
        new AlertDialog.Builder(this).setMessage("Leave this game?")
                .setPositiveButton("Leave", (d, w) -> setup())
                .setNegativeButton("Stay", null).show();
    }

    @Override
    protected void onDestroy() {
        stopClock();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    final int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    final void screen(String title) {
        stopClock();
        handler.removeCallbacksAndMessages(null);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff12151d);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(28));
        scroll.addView(page);
        setContentView(scroll);
        say(title, 24);
    }

    final TextView say(String words, int size) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(0xffffffff);
        view.setPadding(0, dp(4), 0, dp(8));
        page.addView(view);
        return view;
    }

    final Button button(String label, int color, Runnable tap) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(0xffffffff);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(14));
        b.setBackground(shape);
        LinearLayout.LayoutParams space = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        space.topMargin = dp(8);
        page.addView(b, space);
        b.setOnClickListener(v -> tap.run());
        return b;
    }

    final void stopClock() {
        if (clock != null) clock.cancel();
        clock = null;
    }

    final void timer(int seconds, Runnable done) {
        TextView left = say("", 32);
        clock = new CountDownTimer(seconds * 1000L, 250) {
            @Override public void onTick(long ms) {
                left.setText((ms + 999) / 1000 + " s");
            }
            @Override public void onFinish() {
                clock = null;
                done.run();
            }
        }.start();
    }

    /** Names are shared with the party games. */
    final void setup() {
        playing = false;
        screen(game());
        button("📖 How to Play", 0xff2563eb, () -> HowTo.show(this, game(), rules(), null));
        String kept = getSharedPreferences("party", MODE_PRIVATE).getString("names", "");
        String[] saved = kept.split("\n", -1);
        say("Players: " + count, 18);
        List<EditText> fields = new ArrayList<>();
        if (computerAllowed()) {
            button(computer ? "🤖 Play against the computer: ON" : "🤖 Play against the computer: OFF",
                    computer ? 0xff7c3aed : 0xff303746, () -> {
                        keep(fields);
                        computer = !computer;
                        setup();
                    });
            if (computer) say("You are player 1. The other " + (count - 1) + " are computers.", 14);
        }
        for (int i = 0; i < (computer ? 1 : count); i++) {
            EditText field = new EditText(this);
            field.setHint("Player " + (i + 1));
            field.setText(i < names.size() ? names.get(i) : i < saved.length ? saved[i] : "");
            field.setTextColor(0xffffffff);
            field.setHintTextColor(0xff8c93a5);
            field.setSingleLine();
            page.addView(field);
            fields.add(field);
        }
        if (min() != max()) {
            button("+ One more player", 0xff303746, () -> resize(fields, 1));
            button("− One player less", 0xff303746, () -> resize(fields, -1));
        }
        button("Start game", 0xff28785d, () -> {
            keep(fields);
            if (computer) {
                String me = names.get(0);
                names.clear();
                names.add(me);
                for (int i = 1; i < count; i++) names.add("Computer " + i);
            }
            for (int i = 0; i < names.size(); i++) {
                for (int j = 0; j < i; j++) {
                    if (names.get(i).equalsIgnoreCase(names.get(j))) {
                        Toast.makeText(this, "Two players have the same name.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
            }
            playing = true;
            start();
        });
    }

    private void resize(List<EditText> fields, int by) {
        keep(fields);
        count = Math.max(min(), Math.min(max(), count + by));
        setup();
    }

    private void keep(List<EditText> fields) {
        names.clear();
        for (int i = 0; i < fields.size(); i++) {
            String name = fields.get(i).getText().toString().trim();
            names.add(name.isEmpty() ? "Player " + (i + 1) : name);
        }
        // Keep the other saved names that this game did not ask for.
        String[] old = getSharedPreferences("party", MODE_PRIVATE).getString("names", "").split("\n", -1);
        List<String> all = new ArrayList<>(names);
        for (int i = names.size(); i < old.length; i++) all.add(old[i]);
        getSharedPreferences("party", MODE_PRIVATE).edit().putString("names", String.join("\n", all)).apply();
    }

    /** Shows the winner, then everyone's score, and notes it on the Winners board. */
    final void results(int[] scores, String what) {
        playing = false;
        int best = scores[0];
        for (int s : scores) best = Math.max(best, s);
        List<String> top = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) if (scores[i] == best) top.add(names.get(i));
        boolean draw = top.size() > 1;
        screen(draw ? "It is a draw!" : "🏆 " + top.get(0) + " wins!");
        if (draw) say("Draw between " + String.join(", ", top), 18);
        else if (!isBot(names.indexOf(top.get(0)))) Winners.add(this, top.get(0));
        for (int i = 0; i < scores.length; i++) say(names.get(i) + ": " + scores[i] + " " + what, 18);
        again();
    }

    final void again() {
        button("Play again", 0xff28785d, () -> {
            playing = true;
            start();
        });
        button("Change players", 0xff303746, this::setup);
        button("Home", 0xff303746, this::finish);
    }
}
