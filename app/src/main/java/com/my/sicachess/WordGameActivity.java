package com.my.sicachess;

import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Forbidden Words, Quiz Battle and Word Chain. */
public class WordGameActivity extends GameBase {
    static final String[] NAMES = {"Forbidden Words", "Quiz Battle", "Word Chain"};
    static final String[] RULES = {HowTo.FORBIDDEN, HowTo.QUIZ, HowTo.CHAIN};

    /** {word to describe, words you may not say} */
    private static final String[][] CARDS = {{"School", "class, teacher, study"}, {"Rain", "water, cloud, umbrella"},
            {"Doctor", "hospital, medicine, sick"}, {"Mango", "fruit, yellow, summer"},
            {"Elephant", "big, trunk, animal"}, {"Cricket", "bat, ball, wicket"}, {"Train", "rail, station, engine"},
            {"Mobile", "phone, call, screen"}, {"Sun", "light, hot, sky"}, {"Library", "book, read, quiet"},
            {"Birthday", "cake, candle, age"}, {"Fish", "water, swim, sea"}, {"Temple", "god, pray, bell"},
            {"Bicycle", "wheel, pedal, ride"}, {"Clock", "time, hour, watch"}, {"Farmer", "field, crop, plough"},
            {"Ice cream", "cold, sweet, cone"}, {"Moon", "night, sky, round"}, {"Police", "thief, uniform, arrest"},
            {"Computer", "keyboard, mouse, screen"}, {"Tiger", "stripes, forest, cat"}, {"Bus", "road, driver, ticket"},
            {"Bed", "sleep, pillow, night"}, {"Pongal", "harvest, sweet, festival"}, {"Kite", "fly, string, wind"},
            {"Mirror", "face, glass, see"}, {"Tree", "leaf, branch, wood"}, {"Football", "kick, goal, team"},
            {"Pencil", "write, draw, lead"}, {"Aeroplane", "fly, pilot, airport"}};

    /** {question, right answer, three wrong answers} */
    private static final String[][] QUESTIONS = {
            {"Capital of Tamil Nadu?", "Chennai", "Madurai", "Coimbatore", "Salem"},
            {"Capital of India?", "New Delhi", "Mumbai", "Kolkata", "Chennai"},
            {"Which planet is called the Red Planet?", "Mars", "Venus", "Jupiter", "Saturn"},
            {"Which is the largest planet?", "Jupiter", "Saturn", "Earth", "Neptune"},
            {"Chemical formula of water?", "H2O", "CO2", "O2", "NaCl"},
            {"Which gas do plants take in to make food?", "Carbon dioxide", "Oxygen", "Nitrogen", "Hydrogen"},
            {"12 × 12 = ?", "144", "124", "154", "132"}, {"15% of 200 = ?", "30", "15", "25", "35"},
            {"Square root of 196?", "14", "16", "12", "18"}, {"Angles in a triangle add up to?", "180°", "90°", "360°", "270°"},
            {"Which is the smallest prime number?", "2", "1", "3", "5"},
            {"Who wrote the Thirukkural?", "Thiruvalluvar", "Kambar", "Bharathiyar", "Avvaiyar"},
            {"National animal of India?", "Tiger", "Lion", "Elephant", "Peacock"},
            {"National bird of India?", "Peacock", "Parrot", "Sparrow", "Eagle"},
            {"Which organ pumps blood?", "Heart", "Lungs", "Liver", "Kidney"},
            {"The powerhouse of the cell is the?", "Mitochondria", "Nucleus", "Ribosome", "Vacuole"},
            {"Unit of force?", "Newton", "Joule", "Watt", "Pascal"}, {"Unit of electric current?", "Ampere", "Volt", "Ohm", "Watt"},
            {"Symbol for gold?", "Au", "Ag", "Go", "Gd"}, {"Symbol for iron?", "Fe", "Ir", "In", "I"},
            {"Who is called the Father of the Nation in India?", "Mahatma Gandhi", "Jawaharlal Nehru", "B. R. Ambedkar", "Subhas Chandra Bose"},
            {"In which year did India become independent?", "1947", "1950", "1942", "1930"},
            {"Who led the making of the Indian Constitution?", "B. R. Ambedkar", "Mahatma Gandhi", "Sardar Patel", "Rajendra Prasad"},
            {"Largest ocean?", "Pacific", "Atlantic", "Indian", "Arctic"},
            {"How many continents are there?", "7", "5", "6", "8"},
            {"Past tense of \"go\"?", "went", "goed", "gone", "going"},
            {"Plural of \"child\"?", "children", "childs", "childes", "childrens"},
            {"Which is a noun?", "river", "quickly", "run", "bright"},
            {"1 kilometre = how many metres?", "1000", "100", "10000", "10"},
            {"Which part of a plant takes in water?", "Root", "Leaf", "Flower", "Fruit"}};

    private int kind, turn, asked;
    private int[] scores;
    private final List<String[]> deck = new ArrayList<>();
    private List<Integer> alive;
    private final Set<String> used = new HashSet<>();
    private final List<String> gone = new ArrayList<>();
    private final Set<String> dictionary = new HashSet<>();
    private final List<String> common = new ArrayList<>();
    private final Random random = new Random();
    private String last = "";
    private int lastPlayer = -1;

    @Override String game() {
        kind = getIntent().getIntExtra("game", 0);
        return NAMES[kind];
    }
    @Override String rules() { return RULES[kind]; }
    @Override int min() { return 2; }
    // A computer cannot listen to a description, so Forbidden Words needs real people.
    @Override boolean computerAllowed() { return kind != 0; }
    @Override int max() { return 8; }

    @Override
    void start() {
        scores = new int[names.size()];
        turn = 0;
        asked = 0;
        deck.clear();
        Collections.addAll(deck, kind == 0 ? CARDS : QUESTIONS);
        Collections.shuffle(deck);
        alive = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) alive.add(i);
        used.clear();
        gone.clear();
        last = "";
        lastPlayer = -1;
        if (kind == 2 && dictionary.isEmpty()) {
            dictionary.addAll(words("words.txt"));
            common.addAll(words("words-common.txt"));
        }
        if (kind == 0) ready();
        else if (kind == 1) question();
        else chain();
    }

    private String[] card() {
        String[] next = deck.remove(0);
        deck.add(next);
        return next;
    }

    // ---- Forbidden Words ----

    private void ready() {
        screen("Give the phone to " + names.get(turn));
        say("Only you look. Describe each word to the others. You have 60 seconds.", 17);
        button("Start my turn", 0xff28785d, () -> {
            screen(names.get(turn) + " is describing");
            timer(60, this::nextDescriber);
            TextView word = say("", 30), banned = say("", 18);
            TextView points = say("Points: " + scores[turn], 16);
            Runnable show = () -> {
                String[] c = card();
                word.setText(c[0]);
                banned.setText("Do not say: " + c[1]);
            };
            show.run();
            button("✅ Guessed", 0xff28785d, () -> {
                points.setText("Points: " + ++scores[turn]);
                show.run();
            });
            button("❌ Said a forbidden word", 0xff9f1239, () -> {
                points.setText("Points: " + --scores[turn]);
                show.run();
            });
        });
    }

    private void nextDescriber() {
        if (++turn < names.size()) ready();
        else results(scores, "points");
    }

    // ---- Quiz Battle ----

    private void question() {
        if (asked >= names.size() * 5) {
            results(scores, "correct");
            return;
        }
        int player = asked % names.size();
        String[] q = card();
        screen(names.get(player) + "'s question");
        say("Question " + (asked / names.size() + 1) + " of 5", 14);
        say(q[0], 22);
        if (isBot(player)) {
            say("🤖 Thinking…", 18);
            // Right about six times in ten, so a person can beat it.
            later(() -> answered(player, q[1], random.nextInt(10) < 6));
            return;
        }
        List<String> choices = new ArrayList<>();
        for (int i = 1; i < q.length; i++) choices.add(q[i]);
        Collections.shuffle(choices);
        for (String choice : choices) button(choice, 0xff303746, () -> answered(player, q[1], choice.equals(q[1])));
        timer(20, () -> answered(player, q[1], false));
    }

    private void answered(int player, String right, boolean correct) {
        asked++;
        if (correct) scores[player]++;
        screen(correct ? "✅ Correct!" : "❌ The answer is " + right);
        button("Next", 0xff28785d, this::question);
    }

    // ---- Word Chain ----

    private List<String> words(String file) {
        List<String> list = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(getAssets().open(file), "UTF-8"))) {
            String line;
            while ((line = in.readLine()) != null) list.add(line);
        } catch (IOException e) {
            Toast.makeText(this, "Could not open the word list.", Toast.LENGTH_LONG).show();
        }
        return list;
    }

    private void play(String w, int player) {
        used.add(w);
        last = w;
        lastPlayer = player;
        turn++;
        chain();
    }

    private void botTurn(int player) {
        // The computer checks the word before it, just as a person could.
        if (lastPlayer >= 0 && !isBot(lastPlayer) && !dictionary.isEmpty() && !dictionary.contains(last)) {
            say("🤖 \"" + last + "\" is not a real word!", 18);
            int wrong = lastPlayer;
            later(() -> out(wrong));
            return;
        }
        say("🤖 Thinking…", 18);
        later(() -> {
            List<String> fits = new ArrayList<>();
            for (String w : common) {
                if (!used.contains(w) && (last.isEmpty() || w.charAt(0) == last.charAt(last.length() - 1))) fits.add(w);
            }
            // Now and then the computer gets stuck.
            if (fits.isEmpty() || random.nextInt(100) < 8) out(player);
            else play(fits.get(random.nextInt(fits.size())), player);
        });
    }

    private void chain() {
        boolean people = false;
        for (int p : alive) people |= !isBot(p);
        if (alive.size() == 1 || !people) {
            playing = false;
            String winner = people ? names.get(alive.get(0)) : "Computer";
            if (people) Winners.add(this, winner);
            screen("🏆 " + winner + " wins!");
            say("Out, in order: " + String.join(", ", gone), 18);
            again();
            return;
        }
        int player = alive.get(turn % alive.size());
        screen(names.get(player) + "'s turn");
        say(last.isEmpty() ? "Say any English word." : "Last word: " + last + "\nStart with: "
                + last.substring(last.length() - 1).toUpperCase(Locale.ROOT), 22);
        if (isBot(player)) {
            botTurn(player);
            return;
        }
        EditText word = new EditText(this);
        word.setHint("Your word");
        word.setTextColor(0xffffffff);
        word.setHintTextColor(0xff8c93a5);
        word.setSingleLine();
        page.addView(word);
        button("Enter", 0xff28785d, () -> {
            String w = word.getText().toString().trim().toLowerCase(Locale.ROOT);
            String wrong = !w.matches("[a-z]{2,}") ? "Type one English word."
                    : used.contains(w) ? "That word was already used."
                    : !last.isEmpty() && w.charAt(0) != last.charAt(last.length() - 1) ? "Wrong first letter." : null;
            if (wrong != null) {
                Toast.makeText(this, wrong, Toast.LENGTH_SHORT).show();
                return;
            }
            play(w, player);
        });
        if (lastPlayer >= 0 && alive.contains(lastPlayer) && lastPlayer != player) {
            Button challenge = button("\"" + last + "\" is not a real word", 0xff9f1239, () -> { });
            challenge.setOnClickListener(v -> {
                // SicaGames checks its own word list. A wrong word puts its writer out.
                if (dictionary.isEmpty() || dictionary.contains(last)) {
                    challenge.setText("✅ \"" + last + "\" is a real word. Carry on.");
                    challenge.setEnabled(false);
                } else {
                    Toast.makeText(this, "\"" + last + "\" is not in the word list.", Toast.LENGTH_LONG).show();
                    out(lastPlayer);
                }
            });
        }
        timer(30, () -> out(player));
    }

    private void out(int player) {
        int at = alive.indexOf(player);
        int current = turn % alive.size();
        alive.remove(at);
        gone.add(names.get(player));
        turn = at < current ? current - 1 : current;
        lastPlayer = -1;
        screen(names.get(player) + " is out!");
        button("Continue", 0xff28785d, this::chain);
    }
}
