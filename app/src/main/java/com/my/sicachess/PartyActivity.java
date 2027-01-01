package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Five party games on one phone that is passed round, with names and points shared between them. */
public class PartyActivity extends Activity {
    static final String[] NAMES = {"Werewolf", "Spy Hunt", "Undercover / Mr. White", "Hidden Faker", "Impostor"};
    static final String[] RULES = {HowTo.WEREWOLF + HowTo.SCORING, HowTo.SPY + HowTo.SCORING,
            HowTo.UNDERCOVER + HowTo.SCORING, HowTo.FAKER + HowTo.SCORING, HowTo.IMPOSTOR + HowTo.SCORING};
    private static final int[] MIN = {5, 3, 4, 3, 3};
    private static final int[] MAX = {10, 10, 10, 10, 10};
    private static final int WOLVES = 0, SPY = 1, UNDER = 2, FAKE = 3, IMPOSTOR = 4;

    private static final String[] PLACES = {"Airport", "Bank", "Beach", "Bus stand", "Circus", "Cinema",
            "School", "Hospital", "Hotel", "Library", "Temple", "Market", "Zoo", "Museum", "Restaurant",
            "Police station", "Fire station", "Railway station", "Supermarket", "Stadium", "Farm", "Factory",
            "Space station", "Submarine", "Ship", "Wedding hall", "Park", "Post office", "Bakery",
            "Swimming pool", "Film studio", "Petrol station", "Dentist", "Toy shop"};
    private static final String[][] PAIRS = {{"Tea", "Coffee"}, {"Dog", "Wolf"}, {"Idli", "Dosa"},
            {"Bus", "Train"}, {"Sun", "Moon"}, {"River", "Sea"}, {"Pen", "Pencil"}, {"Cricket", "Hockey"},
            {"Mango", "Banana"}, {"Doctor", "Nurse"}, {"Guitar", "Violin"}, {"Rose", "Lotus"},
            {"Bike", "Scooter"}, {"Rain", "Snow"}, {"Laptop", "Tablet"}, {"Lion", "Tiger"},
            {"Butter", "Cheese"}, {"Chair", "Sofa"}, {"Teacher", "Coach"}, {"Kite", "Balloon"}};
    private static final String[][] TOPICS = {
            {"Animals", "Lion", "Tiger", "Elephant", "Monkey", "Deer", "Zebra", "Giraffe", "Bear", "Wolf",
                    "Fox", "Horse", "Cow", "Goat", "Camel", "Rabbit", "Snake"},
            {"Food", "Idli", "Dosa", "Biryani", "Pongal", "Vada", "Chapati", "Noodles", "Pizza", "Burger",
                    "Rice", "Upma", "Parotta", "Samosa", "Cake", "Ice cream", "Soup"},
            {"Sports", "Cricket", "Football", "Hockey", "Tennis", "Badminton", "Kabaddi", "Chess", "Carrom",
                    "Volleyball", "Basketball", "Swimming", "Running", "Boxing", "Archery", "Cycling", "Golf"},
            {"At school", "Bag", "Book", "Pencil", "Eraser", "Ruler", "Bell", "Bench", "Board", "Chalk",
                    "Library", "Lab", "Uniform", "Exam", "Homework", "Playground", "Lunch box"}};

    private final Random random = new Random();
    private final List<String> names = new ArrayList<>();
    private List<String> roles;
    private boolean[] out;
    private int[] picks, votes;
    private int game, count, turn, saved, whites = 1, minutes = 3, round;
    private boolean muted, playing;
    private String word = "", otherWord = "", ownPlace = "";
    private String[] topic;
    private LinearLayout page;
    private CountDownTimer clock;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        game = getIntent().getIntExtra("game", 0);
        count = Math.max(MIN[game], Math.min(MAX[game],
                getSharedPreferences("party", MODE_PRIVATE).getInt("count", 5)));
        muted = getSharedPreferences("party", MODE_PRIVATE).getBoolean("muted", false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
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
        super.onDestroy();
    }

    // ---- screen pieces ----

    private void screen(String title) {
        stopClock();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff12151d);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(18), dp(18), dp(28));
        scroll.addView(page);
        setContentView(scroll);
        say(title, 24);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView say(String words, int size) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(0xffffffff);
        view.setPadding(0, dp(4), 0, dp(10));
        page.addView(view);
        return view;
    }

    private Button button(String label, int color, Runnable tap) {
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

    private Button button(String label, Runnable tap) {
        return button(label, 0xff303746, tap);
    }

    private EditText input(String hint, String value) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setText(value);
        field.setTextColor(0xffffffff);
        field.setHintTextColor(0xff8c93a5);
        field.setSingleLine();
        page.addView(field);
        return field;
    }

    private void buzz() {
        if (muted) return;
        try {
            new ToneGenerator(AudioManager.STREAM_MUSIC, 80).startTone(ToneGenerator.TONE_PROP_BEEP2, 500);
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null) v.vibrate(400);
        } catch (RuntimeException ignored) { }
    }

    private void stopClock() {
        if (clock != null) clock.cancel();
        clock = null;
    }

    private void timer() {
        TextView left = say("", 34);
        clock = new CountDownTimer(minutes * 60000L, 500) {
            @Override public void onTick(long ms) {
                long s = (ms + 999) / 1000;
                left.setText(String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60));
            }
            @Override public void onFinish() {
                left.setText("Time is up!");
                buzz();
            }
        }.start();
    }

    // ---- setup ----

    private void setup() {
        playing = false;
        screen(NAMES[game]);
        button("📖 How to Play", 0xff2563eb, () -> HowTo.show(this, NAMES[game], RULES[game], null));
        say("Players: " + count + "  (" + MIN[game] + " to " + MAX[game] + ")", 18);
        List<EditText> fields = new ArrayList<>();
        button("− One player less", () -> resize(fields, -1));
        button("+ One more player", () -> resize(fields, 1));
        if (names.isEmpty()) {
            String kept = getSharedPreferences("party", MODE_PRIVATE).getString("names", "");
            if (!kept.isEmpty()) java.util.Collections.addAll(names, kept.split("\n", -1));
        }
        for (int i = 0; i < count; i++) {
            String value = i < names.size() ? names.get(i) : "";
            fields.add(nameRow(i, value, fields));
        }
        if (game == UNDER) button("Mr. White players: " + whites, () -> {
            keepNames(fields);
            whites = whites == 0 ? 1 : whites == 1 && count >= 7 ? 2 : 0;
            setup();
        });
        if (game == SPY) {
            EditText own = input("Your own place (optional)", ownPlace);
            own.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { ownPlace = s.toString().trim(); }
                public void afterTextChanged(android.text.Editable s) { }
            });
        }
        if (game != FAKE) button("Talk timer: " + minutes + " minutes", () -> {
            keepNames(fields);
            minutes = minutes >= 8 ? 2 : minutes + 1;
            setup();
        });
        button(muted ? "Sound and buzz: off" : "Sound and buzz: on", () -> {
            keepNames(fields);
            muted = !muted;
            getSharedPreferences("party", MODE_PRIVATE).edit().putBoolean("muted", muted).apply();
            setup();
        });
        button("Scores and End session", () -> {
            keepNames(fields);
            podium(false);
        });
        button("Start game", 0xff28785d, () -> {
            keepNames(fields);
            start();
        });
    }

    private EditText nameRow(int at, String value, List<EditText> fields) {
        LinearLayout row = new LinearLayout(this);
        EditText field = new EditText(this);
        field.setHint("Player " + (at + 1));
        field.setText(value);
        field.setTextColor(0xffffffff);
        field.setHintTextColor(0xff8c93a5);
        field.setSingleLine();
        row.addView(field, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button up = new Button(this);
        up.setText("▲");
        up.setEnabled(at > 0);
        up.setOnClickListener(v -> {
            keepNames(fields);
            java.util.Collections.swap(names, at, at - 1);
            saveNames();
            setup();
        });
        row.addView(up, new LinearLayout.LayoutParams(dp(52), dp(48)));
        Button remove = new Button(this);
        remove.setText("✕");
        remove.setEnabled(count > MIN[game]);
        remove.setOnClickListener(v -> {
            keepNames(fields);
            names.remove(at);
            count--;
            saveNames();
            setup();
        });
        row.addView(remove, new LinearLayout.LayoutParams(dp(52), dp(48)));
        page.addView(row);
        return field;
    }

    private void resize(List<EditText> fields, int by) {
        keepNames(fields);
        count = Math.max(MIN[game], Math.min(MAX[game], count + by));
        if (game == UNDER && whites > 1 && count < 7) whites = 1;
        setup();
    }

    private void keepNames(List<EditText> fields) {
        for (int i = 0; i < fields.size(); i++) {
            String name = fields.get(i).getText().toString().trim();
            if (i < names.size()) names.set(i, name);
            else names.add(name);
        }
        saveNames();
    }

    private void saveNames() {
        getSharedPreferences("party", MODE_PRIVATE).edit().putString("names", String.join("\n", names))
                .putInt("count", count).apply();
    }

    private String name(int i) {
        return names.get(i).isEmpty() ? "Player " + (i + 1) : names.get(i);
    }

    private void start() {
        for (int i = 0; i < count; i++) {
            for (int j = 0; j < i; j++) {
                if (name(i).equalsIgnoreCase(name(j))) {
                    Toast.makeText(this, "Two players have the same name.", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
        }
        playing = true;
        out = new boolean[count];
        round = 1;
        if (game == WOLVES) {
            roles = PartyRules.werewolfRoles(count, random);
        } else if (game == SPY) {
            roles = PartyRules.oneOdd(count, PartyRules.SPY, PartyRules.PLAYER, random);
            word = ownPlace.isEmpty() ? PLACES[random.nextInt(PLACES.length)] : ownPlace;
        } else if (game == UNDER) {
            roles = PartyRules.undercoverRoles(count, whites, random);
            String[] pair = PAIRS[random.nextInt(PAIRS.length)];
            int first = random.nextInt(2);
            word = pair[first];
            otherWord = pair[1 - first];
        } else if (game == IMPOSTOR) {
            roles = PartyRules.oneOdd(count, PartyRules.IMPOSTOR, PartyRules.PLAYER, random);
            topic = TOPICS[random.nextInt(TOPICS.length)];
            word = topic[1 + random.nextInt(16)];
        } else {
            roles = PartyRules.oneOdd(count, PartyRules.FAKER, PartyRules.PLAYER, random);
            topic = TOPICS[random.nextInt(TOPICS.length)];
            word = topic[1 + random.nextInt(16)];
        }
        turn = 0;
        pass(turn, this::secret);
    }

    // ---- private screens ----

    private interface Step {
        void show(int player);
    }

    /** Nothing secret is on screen until the right player holds the button. */
    private void pass(int player, Step next) {
        screen("Pass the phone to " + name(player));
        say("Only " + name(player) + " should look. Hold the button to continue.", 16);
        Button hold = button("Hold to reveal", 0xff7c3aed, () -> { });
        hold.setOnTouchListener(new View.OnTouchListener() {
            private final Runnable open = () -> next.show(player);
            @Override public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) v.postDelayed(open, 600);
                else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) v.removeCallbacks(open);
                return true;
            }
        });
    }

    private void secret(int player) {
        screen(name(player));
        String role = roles.get(player);
        if (game == WOLVES) {
            say("You are: " + role, 22);
            if (role.equals(PartyRules.WOLF)) say("Werewolves: " + everyone(PartyRules.WOLF), 16);
        } else if (game == SPY) {
            say(role.equals(PartyRules.SPY) ? "You are the SPY. Find out the place!" : "Place: " + word, 22);
        } else if (game == UNDER) {
            // Civilians and Undercover are not told which they are.
            say(role.equals(PartyRules.WHITE) ? "You are Mr. White. You have no word."
                    : "Your word: " + (role.equals(PartyRules.CIVILIAN) ? word : otherWord), 22);
        } else if (game == IMPOSTOR) {
            say("Topic: " + topic[0], 18);
            say(role.equals(PartyRules.IMPOSTOR) ? "You are the IMPOSTOR. Blend in!" : "Secret word: " + word, 22);
        } else {
            say("Topic: " + topic[0], 18);
            say(role.equals(PartyRules.FAKER) ? "You are the FAKER. Blend in!" : "Secret word marked below.", 20);
            grid(role.equals(PartyRules.FAKER) ? "" : word, null);
        }
        button("Hide screen", 0xff28785d, () -> {
            if (++turn < count) pass(turn, this::secret);
            else if (game == WOLVES) night();
            else if (game == SPY) questions();
            else if (game == UNDER) clues();
            else if (game == IMPOSTOR) impostorClues();
            else fakerClues();
        });
    }

    private void grid(String marked, Step tap) {
        for (int row = 0; row < 4; row++) {
            LinearLayout line = new LinearLayout(this);
            for (int col = 0; col < 4; col++) {
                int at = 1 + row * 4 + col;
                Button cell = new Button(this);
                cell.setAllCaps(false);
                cell.setTextSize(11);
                cell.setText(topic[at]);
                cell.setTextColor(0xffffffff);
                cell.setBackgroundColor(topic[at].equals(marked) ? 0xffd97706 : 0xff303746);
                if (tap != null) cell.setOnClickListener(v -> tap.show(at));
                LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, dp(58), 1);
                size.setMargins(dp(2), dp(2), dp(2), dp(2));
                line.addView(cell, size);
            }
            page.addView(line);
        }
    }

    private String everyone(String role) {
        StringBuilder list = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (roles.get(i).equals(role)) list.append(list.length() == 0 ? "" : ", ").append(name(i));
        }
        return list.toString();
    }

    /** Buttons for every player still in, except one (or -1 for nobody). */
    private void choose(int except, Step tap) {
        for (int i = 0; i < count; i++) {
            if (out[i] || i == except) continue;
            int at = i;
            button(name(i), () -> tap.show(at));
        }
    }

    // ---- voting, used by all four ----

    private void vote(Step result) {
        votes = new int[count];
        voter(0, result);
    }

    private void voter(int from, Step result) {
        int i = from;
        while (i < count && out[i]) i++;
        if (i >= count) {
            screen("Votes");
            for (int p = 0; p < count; p++) if (!out[p]) say(name(p) + ": " + votes[p], 18);
            int chosen = PartyRules.mostVoted(votes);
            say(chosen < 0 ? "It is a tie." : "Most votes: " + name(chosen), 20);
            button("Continue", 0xff28785d, () -> result.show(chosen));
            return;
        }
        int voter = i;
        pass(voter, p -> {
            screen(name(p) + ", who do you vote for?");
            choose(p, chosen -> {
                votes[chosen]++;
                voter(voter + 1, result);
            });
        });
    }

    // ---- Werewolf ----

    private void night() {
        picks = new int[count];
        saved = -1;
        screen("Night " + round);
        say("Everyone close your eyes. Pass the phone to each player in turn.", 18);
        button("Start the night", 0xff28785d, () -> nightTurn(0));
    }

    private void nightTurn(int from) {
        int i = from;
        while (i < count && out[i]) i++;
        if (i >= count) {
            morning();
            return;
        }
        int player = i;
        pass(player, p -> {
            String role = roles.get(p);
            screen(name(p) + ": " + role);
            if (role.equals(PartyRules.WOLF)) {
                StringBuilder chosen = new StringBuilder();
                for (int t = 0; t < count; t++) if (picks[t] > 0) chosen.append(name(t)).append(" ");
                say("Pick a victim." + (chosen.length() > 0 ? " Wolves so far: " + chosen : ""), 16);
                choose(p, t -> {
                    if (roles.get(t).equals(PartyRules.WOLF)) {
                        Toast.makeText(this, "That is a wolf.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    picks[t]++;
                    nightTurn(player + 1);
                });
            } else if (role.equals(PartyRules.SEER)) {
                say("Check one player.", 16);
                choose(p, t -> {
                    screen(name(t) + (roles.get(t).equals(PartyRules.WOLF) ? " IS a werewolf." : " is not a werewolf."));
                    button("Hide screen", 0xff28785d, () -> nightTurn(player + 1));
                });
            } else if (role.equals(PartyRules.DOCTOR)) {
                say("Protect one player. You may pick yourself.", 16);
                choose(-1, t -> {
                    saved = t;
                    nightTurn(player + 1);
                });
            } else {
                // Villagers tap too, so nobody can tell roles apart.
                say("You are asleep. Tap any name to pass on.", 16);
                choose(p, t -> nightTurn(player + 1));
            }
        });
    }

    private void morning() {
        int most = 0;
        for (int v : picks) most = Math.max(most, v);
        List<Integer> top = new ArrayList<>();
        for (int i = 0; i < count; i++) if (most > 0 && picks[i] == most) top.add(i);
        int victim = top.isEmpty() ? -1 : top.get(random.nextInt(top.size()));
        screen("Day " + round);
        buzz();
        if (victim < 0 || victim == saved) {
            say("Nobody was taken in the night.", 20);
        } else {
            out[victim] = true;
            say(name(victim) + " was taken in the night.", 20);
        }
        String winner = PartyRules.werewolfWinner(roles, out);
        if (winner != null) {
            button("See results", 0xff28785d, () -> results(winner));
            return;
        }
        say("Talk and accuse.", 16);
        timer();
        button("Vote now", 0xff28785d, () -> vote(chosen -> {
            if (chosen >= 0) out[chosen] = true;
            String won = PartyRules.werewolfWinner(roles, out);
            if (won != null) {
                results(won);
                return;
            }
            screen(chosen < 0 ? "Nobody is voted out." : name(chosen) + " is voted out.");
            round++;
            button("Next night", 0xff28785d, this::night);
        }));
    }

    // ---- Spy Hunt ----

    private void questions() {
        screen("Ask and answer");
        timer();
        TextView asker = say(name(random.nextInt(count)) + " asks first.", 20);
        button("Who asks next?", () -> asker.setText(name(random.nextInt(count)) + " asks next."));
        button("I am the Spy: guess the place", 0xffb45309, () -> {
            stopClock();
            String[] who = new String[count];
            for (int i = 0; i < count; i++) who[i] = name(i);
            new AlertDialog.Builder(this).setTitle("Who is guessing?")
                    .setItems(who, (d, i) -> claim(i))
                    .setOnCancelListener(d -> questions()).show();
        });
        button("Vote for the Spy", 0xff28785d, () -> vote(chosen -> {
            if (chosen >= 0) out[chosen] = true;
            results(chosen >= 0 && roles.get(chosen).equals(PartyRules.SPY) ? "The players" : "The Spy");
        }));
    }

    /** Someone says "I am the Spy". A player who is not the Spy loses the round at once. */
    private void claim(int player) {
        new AlertDialog.Builder(this).setTitle(name(player) + ", are you sure?")
                .setMessage("If you are not the Spy, your side loses this round.")
                .setNegativeButton("Back", (d, w) -> questions())
                .setOnCancelListener(d -> questions())
                .setPositiveButton("I am the Spy", (d, w) -> {
                    if (!roles.get(player).equals(PartyRules.SPY)) {
                        out[player] = true;
                        results("The Spy");
                        page.addView(note(name(player) + " was not the Spy."), 1);
                        return;
                    }
                    guessPlace();
                }).show();
    }

    private TextView note(String words) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(18);
        view.setTextColor(0xfffbbf24);
        return view;
    }

    private void guessPlace() {
            List<String> places = new ArrayList<>();
            java.util.Collections.addAll(places, PLACES);
            if (!places.contains(word)) places.add(word);
            String[] list = places.toArray(new String[0]);
            new AlertDialog.Builder(this).setTitle("Which place?")
                    .setItems(list, (d, which) -> results(list[which].equals(word) ? "The Spy" : "The players"))
                    .setOnCancelListener(d -> questions()).show();
    }

    // ---- Undercover ----

    private void clues() {
        screen("Round " + round + ": clues");
        say("One clue each, in this order:", 16);
        int first = random.nextInt(count);
        for (int k = 0; k < count; k++) {
            int i = (first + k) % count;
            if (!out[i]) say("• " + name(i), 18);
        }
        timer();
        button("Vote now", 0xff28785d, () -> vote(chosen -> {
            if (chosen >= 0) out[chosen] = true;
            if (chosen >= 0 && roles.get(chosen).equals(PartyRules.WHITE)) whiteGuess(chosen);
            else afterVote(chosen);
        }));
    }

    private void whiteGuess(int player) {
        screen(name(player) + " was Mr. White!");
        say("One guess: what is the Civilians' word?", 18);
        EditText guess = input("Word", "");
        button("Guess", 0xff28785d, () -> {
            if (PartyRules.sameWord(guess.getText().toString(), word)) results("Mr. White");
            else afterVote(player);
        });
    }

    private void afterVote(int chosen) {
        String winner = PartyRules.undercoverWinner(roles, out);
        if (winner != null) {
            results(winner);
            return;
        }
        screen(chosen < 0 ? "Nobody is voted out." : name(chosen) + " is voted out.");
        round++;
        button("Next round", 0xff28785d, this::clues);
    }

    // ---- Hidden Faker ----

    private void fakerClues() {
        screen("Topic: " + topic[0]);
        say(name(random.nextInt(count)) + " starts. One word each, going round.", 18);
        grid("", null);
        button("Vote now", 0xff28785d, () -> vote(chosen -> {
            if (chosen >= 0) out[chosen] = true;
            if (chosen < 0 || !roles.get(chosen).equals(PartyRules.FAKER)) {
                results("The Faker");
                return;
            }
            screen("Caught! " + name(chosen) + ", pick the secret word.");
            grid("", at -> results(topic[at].equals(word) ? "The Faker" : "The players"));
        }));
    }

    // ---- Impostor ----

    private void impostorClues() {
        screen("Topic: " + topic[0]);
        say("Give clues in this order:", 16);
        int first = random.nextInt(count);
        for (int k = 0; k < count; k++) say("• " + name((first + k) % count), 18);
        timer();
        button("Vote now", 0xff28785d, () -> vote(chosen -> {
            if (chosen >= 0) out[chosen] = true;
            results(chosen >= 0 && roles.get(chosen).equals(PartyRules.IMPOSTOR) ? "The players" : "The Impostor");
        }));
    }

    // ---- points ----

    private org.json.JSONObject scores() {
        try {
            return new org.json.JSONObject(getSharedPreferences("party", MODE_PRIVATE).getString("scores", "{}"));
        } catch (org.json.JSONException e) {
            return new org.json.JSONObject();
        }
    }

    /** Adds this round's points and remembers who won it. */
    private int[] score(String winner) {
        int[] won = PartyRules.points(roles, winner);
        org.json.JSONObject all = scores();
        try {
            for (int i = 0; i < count; i++) all.put(name(i), all.optInt(name(i)) + won[i]);
        } catch (org.json.JSONException ignored) { }
        android.content.SharedPreferences store = getSharedPreferences("party", MODE_PRIVATE);
        int played = store.getInt("played", 0) + 1;
        store.edit().putString("scores", all.toString()).putInt("played", played)
                .putString("history", store.getString("history", "")
                        + "Round " + played + ": " + NAMES[game] + ", " + winner + " won\n").apply();
        return won;
    }

    private void ranking() {
        org.json.JSONObject all = scores();
        List<String> who = new ArrayList<>();
        java.util.Iterator<String> keys = all.keys();
        while (keys.hasNext()) who.add(keys.next());
        who.sort((x, y) -> all.optInt(y) - all.optInt(x));
        int place = 0, last = -1;
        for (int i = 0; i < who.size(); i++) {
            int points = all.optInt(who.get(i));
            if (points != last) place = i + 1;
            last = points;
            String medal = place == 1 ? "🥇 " : place == 2 ? "🥈 " : place == 3 ? "🥉 " : place + ". ";
            say(medal + who.get(i) + ": " + points, 18);
        }
        if (who.isEmpty()) say("No points yet.", 16);
    }

    private void podium(boolean ended) {
        playing = false;
        screen(ended ? "Final results" : "Scores");
        ranking();
        String history = getSharedPreferences("party", MODE_PRIVATE).getString("history", "");
        if (!history.isEmpty()) say("\n" + history, 14);
        if (ended) {
            button("New session", 0xff28785d, () -> {
                clearSession();
                setup();
            });
        } else {
            button("Back", 0xff28785d, this::setup);
            button("End session", 0xffb45309, () -> podium(true));
        }
    }

    private void clearSession() {
        getSharedPreferences("party", MODE_PRIVATE).edit().remove("scores").remove("history")
                .remove("played").apply();
    }

    // ---- results ----

    private void results(String winner) {
        playing = false;
        screen(winner + " won!");
        buzz();
        if (game == SPY) say("Place: " + word, 18);
        if (game == UNDER) say("Civilians: " + word + "\nUndercover: " + otherWord, 18);
        if (game == FAKE) say("Secret word: " + word, 18);
        if (game == IMPOSTOR) say("Secret word: " + word, 18);
        int[] won = score(winner);
        List<String> winners = new ArrayList<>(), gone = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (won[i] > 0) {
                winners.add(name(i));
                Winners.add(this, name(i));
            }
            if (out[i]) gone.add(name(i));
        }
        say("🏆 Winners: " + String.join(", ", winners), 20);
        say("Out: " + (gone.isEmpty() ? "nobody" : String.join(", ", gone)), 18);
        for (int i = 0; i < count; i++) {
            say(name(i) + ": " + roles.get(i) + (out[i] ? " (out)" : "") + (won[i] > 0 ? "  +" + won[i] : ""), 16);
        }
        say("Total points", 20);
        ranking();
        button("Next round", 0xff28785d, this::start);
        button("End session", 0xffb45309, () -> podium(true));
        button("Change players", this::setup);
        button("Switch game", this::finish);
    }
}
