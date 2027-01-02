package com.my.sicachess;

import android.widget.EditText;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Dumb Charades, Two Truths and a Lie, and a tournament of both. */
public class ShowGameActivity extends GameBase {
    static final String[] NAMES = {"Dumb Charades", "Two Truths and a Lie", "Mini-Tournament"};
    static final String[] RULES = {HowTo.CHARADES, HowTo.TRUTHS, HowTo.TOURNAMENT};
    private static final int CHARADES = 0, TRUTHS = 1, TOURNAMENT = 2;

    /** {word to act, emoji clue for the computer's turns} */
    private static final String[][] WORDS = {{"Cricket", "🏏🧢"}, {"Swimming", "🏊💦"}, {"Cooking", "👩‍🍳🍳"},
            {"Sleeping", "😴🛏️"}, {"Elephant", "🐘"}, {"Doctor", "🩺🏥"}, {"Driving a bus", "🚌🛞"},
            {"Brushing teeth", "🪥🦷"}, {"Flying a kite", "🪁💨"}, {"Fishing", "🎣🐟"}, {"Dancing", "💃🎶"},
            {"Reading a book", "📖👀"}, {"Riding a bicycle", "🚲"}, {"Taking a photo", "📸😁"},
            {"Playing guitar", "🎸"}, {"Watering plants", "🚿🌱"}, {"Birthday party", "🎂🎈"},
            {"Rainy day", "🌧️☔"}, {"Police officer", "👮"}, {"Farmer", "👨‍🌾🌾"}, {"Monkey", "🐒🍌"},
            {"Robot", "🤖"}, {"Boxing", "🥊"}, {"Painting", "🎨🖌️"}, {"Climbing a mountain", "🧗⛰️"},
            {"Astronaut", "👨‍🚀🚀"}, {"Football goalkeeper", "🧤⚽"}, {"Eating ice cream", "🍦😋"}};

    /** {true, true, lie} for the computer's turns. */
    private static final String[][] FACTS = {
            {"An octopus has three hearts.", "A day on Venus is longer than its year.", "Spiders have six legs."},
            {"Honey can stay good for many years.", "Bats can fly.", "The Sun goes round the Earth."},
            {"Chess began in India.", "Water boils at 100°C at sea level.", "A whale is a fish."},
            {"India has a peacock as its national bird.", "Bananas grow on a plant without a woody trunk.", "Penguins live at the North Pole."},
            {"A triangle's angles add to 180 degrees.", "Sharks existed before dinosaurs.", "Humans have 300 bones as adults."},
            {"Sound cannot travel through empty space.", "The Nile is a river in Africa.", "Gold is made from copper in nature."},
            {"Giraffes have long dark tongues.", "Mars is called the Red Planet.", "Lightning never strikes the same place twice."},
            {"Tamil is one of the oldest living languages.", "The Pacific is the largest ocean.", "Camels store water in their humps."}};

    private final Random random = new Random();
    private final List<String[]> words = new ArrayList<>(), facts = new ArrayList<>();
    private boolean teams;
    private int kind, round, turn;
    /** One score for each player, or one for each of the two teams. */
    private int[] scores;

    @Override String game() {
        kind = getIntent().getIntExtra("game", 0);
        return NAMES[kind];
    }
    @Override String rules() { return RULES[kind]; }
    @Override int min() { return 2; }
    @Override int max() { return 10; }

    @Override
    void start() {
        screen("Choose the mode");
        button("Every player for themselves", 0xff28785d, () -> begin(false));
        button("Team Mode: Team A and Team B", 0xff2563eb, () -> begin(true));
    }

    private void begin(boolean inTeams) {
        teams = inTeams;
        scores = new int[teams ? 2 : names.size()];
        round = kind == TOURNAMENT ? CHARADES : kind;
        turn = 0;
        words.clear();
        Collections.addAll(words, WORDS);
        Collections.shuffle(words);
        facts.clear();
        Collections.addAll(facts, FACTS);
        Collections.shuffle(facts);
        next();
    }

    private String label(int side) {
        return teams ? (side == 0 ? "Team A" : "Team B") : names.get(side);
    }

    private int side(int player) {
        return teams ? player % 2 : player;
    }

    private String who(int player) {
        return names.get(player) + (teams ? " (" + label(side(player)) + ")" : "");
    }

    private String board() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < scores.length; i++) s.append(label(i)).append(": ").append(scores[i]).append('\n');
        return s.toString().trim();
    }

    /** Charades gives two turns each on its own; everything else gives one. */
    private int turns() {
        return names.size() * (kind == CHARADES ? 2 : 1);
    }

    private void next() {
        if (turn >= turns()) {
            if (kind == TOURNAMENT && round == CHARADES) {
                screen("Round 1 is over");
                say(board(), 20);
                button("Start round 2: Two Truths and a Lie", 0xff28785d, () -> {
                    round = TRUTHS;
                    turn = 0;
                    next();
                });
                return;
            }
            finishGame();
            return;
        }
        int player = turn % names.size();
        turn++;
        if (round == CHARADES) charades(player);
        else truths(player);
    }

    private void then(String title) {
        screen(title);
        say(board(), 18);
        button("Next", 0xff28785d, this::next);
    }

    private void finishGame() {
        playing = false;
        int best = 0;
        for (int i = 1; i < scores.length; i++) if (scores[i] > scores[best]) best = i;
        int tied = 0;
        for (int s : scores) if (s == scores[best]) tied++;
        if (tied > 1) {
            screen("It is a draw!");
        } else {
            screen("🏆 " + label(best) + " wins!");
            if (teams) Winners.add(this, label(best));
            else if (!isBot(best)) Winners.add(this, label(best));
        }
        say(board(), 20);
        again();
    }

    // ---- Dumb Charades ----

    private String[] word() {
        String[] w = words.remove(0);
        words.add(w);
        return w;
    }

    private void charades(int player) {
        String[] word = word();
        if (computer) {
            emoji(player, word);
            return;
        }
        screen("Give the phone to " + who(player));
        say("Only you look. Act it out without speaking.", 17);
        button("Show my word", 0xff28785d, () -> {
            screen(word[0]);
            say("Hide the screen and act!", 17);
            timer(60, () -> then("Time is up. It was " + word[0]));
            button("✅ Guessed", 0xff28785d, () -> guessed(player, word[0]));
            button("Give up", 0xff9f1239, () -> then("It was " + word[0]));
        });
    }

    private void guessed(int actor, String word) {
        if (teams) {
            scores[side(actor)]++;
            then("Point to " + label(side(actor)));
            return;
        }
        screen("Who guessed " + word + "?");
        for (int i = 0; i < names.size(); i++) {
            int guesser = i;
            if (i == actor) continue;
            button(names.get(i), 0xff303746, () -> {
                scores[actor]++;
                scores[guesser]++;
                then(names.get(actor) + " and " + names.get(guesser) + " get 1 point");
            });
        }
    }

    private void emoji(int player, String[] word) {
        screen(who(player) + "'s clue");
        say(word[1], 48);
        if (isBot(player)) {
            say("🤖 Thinking…", 18);
            boolean right = random.nextInt(10) < 6;
            later(() -> {
                if (right) scores[side(player)]++;
                then((right ? "✅ " + names.get(player) + " got it: " : "❌ " + names.get(player) + " missed: ") + word[0]);
            });
            return;
        }
        List<String> choices = new ArrayList<>();
        choices.add(word[0]);
        while (choices.size() < 4) {
            String other = WORDS[random.nextInt(WORDS.length)][0];
            if (!choices.contains(other)) choices.add(other);
        }
        Collections.shuffle(choices);
        for (String c : choices) {
            button(c, 0xff303746, () -> {
                boolean right = c.equals(word[0]);
                if (right) scores[side(player)]++;
                then(right ? "✅ Correct!" : "❌ It was " + word[0]);
            });
        }
        timer(30, () -> then("Time is up. It was " + word[0]));
    }

    // ---- Two Truths and a Lie ----

    private void truths(int player) {
        if (isBot(player)) {
            String[] fact = facts.remove(0);
            facts.add(fact);
            List<String> shown = new ArrayList<>(Arrays.asList(fact));
            Collections.shuffle(shown);
            // The person is player 1 and does the guessing.
            screen(who(player) + " says");
            if (teams && side(player) == side(0)) say("This is your own team's computer, so the other team guesses.", 15);
            ask(shown, shown.indexOf(fact[2]), player);
            return;
        }
        screen("Give the phone to " + who(player));
        say("Write or just think of two truths and one lie. Then tap the lie's number. Keep it secret.", 17);
        List<EditText> fields = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            EditText field = new EditText(this);
            field.setHint("Statement " + (i + 1));
            field.setTextColor(0xffffffff);
            field.setHintTextColor(0xff8c93a5);
            page.addView(field);
            fields.add(field);
        }
        for (int i = 0; i < 3; i++) {
            int lie = i;
            button("Statement " + (i + 1) + " is my lie", 0xff9f1239, () -> {
                List<String> shown = new ArrayList<>();
                for (int k = 0; k < 3; k++) {
                    String words = fields.get(k).getText().toString().trim();
                    shown.add(words.isEmpty() ? "Statement " + (k + 1) + " (say it aloud)" : words);
                }
                screen("Pass the phone to the guessers");
                button("We are ready", 0xff28785d, () -> {
                    screen("Which is " + names.get(player) + "'s lie?");
                    ask(shown, lie, player);
                });
            });
        }
    }

    private void ask(List<String> shown, int lie, int speaker) {
        if (teams) {
            int guessers = 1 - side(speaker);
            // A team made only of computers guesses by chance.
            if (computer && guessers != side(0)) {
                computerGuess(shown, lie, speaker, guessers);
                return;
            }
            say(label(guessers) + ", choose the lie together.", 16);
            choices(shown, picked -> {
                scores[picked == lie ? guessers : side(speaker)]++;
                then((picked == lie ? "✅ " : "❌ ") + "The lie was: " + shown.get(lie));
            });
            return;
        }
        if (computer && !isBot(speaker)) {
            computerGuess(shown, lie, speaker, -1);
            return;
        }
        List<Integer> guessers = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) if (i != speaker && !isBot(i)) guessers.add(i);
        // The other computers guess by chance.
        for (int i = 0; i < names.size(); i++) {
            if (i != speaker && isBot(i)) scores[random.nextInt(3) == 0 ? i : speaker]++;
        }
        vote(shown, lie, speaker, guessers, 0);
    }

    private void computerGuess(List<String> shown, int lie, int speaker, int team) {
        for (int i = 0; i < 3; i++) say((i + 1) + ". " + shown.get(i), 18);
        say("🤖 Guessing…", 18);
        later(() -> {
            if (team >= 0) {
                boolean right = random.nextInt(3) == 0;
                scores[right ? team : side(speaker)]++;
                then((right ? "✅ Computers found it: " : "❌ Computers were fooled. The lie was: ") + shown.get(lie));
                return;
            }
            int found = 0;
            for (int i = 0; i < names.size(); i++) {
                if (i == speaker) continue;
                boolean right = random.nextInt(3) == 0;
                if (right) found++;
                scores[right ? i : speaker]++;
            }
            then(found + " of the computers found your lie");
        });
    }

    private void vote(List<String> shown, int lie, int speaker, List<Integer> guessers, int at) {
        if (at >= guessers.size()) {
            then("The lie was: " + shown.get(lie));
            return;
        }
        int guesser = guessers.get(at);
        screen(names.get(guesser) + ", which is the lie?");
        say("Do not show your answer to the others.", 14);
        choices(shown, picked -> {
            scores[picked == lie ? guesser : speaker]++;
            vote(shown, lie, speaker, guessers, at + 1);
        });
    }

    private void choices(List<String> shown, java.util.function.IntConsumer picked) {
        for (int i = 0; i < shown.size(); i++) {
            int which = i;
            button((i + 1) + ". " + shown.get(i), 0xff303746, () -> picked.accept(which));
        }
    }
}
