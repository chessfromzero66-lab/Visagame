package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Who am I?, Timeline Race, History Quiz Battle and Map Hunt. */
public class HistoryGameActivity extends GameBase {
    static final String[] NAMES = {"Who Am I?", "Timeline Race", "History Quiz Battle", "Map Hunt"};
    static final String[] RULES = {HowTo.WHOAMI, HowTo.TIMELINE, HowTo.HISTORY_QUIZ, HowTo.MAP};
    private static final int TURNS = 5;

    private final Random random = new Random();
    private final List<Integer> deck = new ArrayList<>();
    private int kind, asked;
    private int[] scores;

    @Override String game() {
        kind = getIntent().getIntExtra("game", 0);
        return NAMES[kind];
    }
    @Override String rules() { return RULES[kind]; }
    @Override int min() { return 2; }
    @Override int max() { return 8; }

    @Override
    void start() {
        scores = new int[names.size()];
        asked = 0;
        deck.clear();
        next();
    }

    private int turns() {
        return kind == 1 ? 3 : TURNS;
    }

    private void next() {
        if (asked >= names.size() * turns()) {
            results(scores, "points");
            return;
        }
        int player = asked % names.size();
        screen(names.get(player) + "'s turn");
        say("Round " + (asked / names.size() + 1) + " of " + turns(), 14);
        if (kind == 0) who(player, card(HistoryData.PEOPLE.length), 0);
        else if (kind == 1) timeline(player);
        else if (kind == 2) quiz(player);
        else map(player);
    }

    /** A card that has not come up yet, until all have. */
    private int card(int size) {
        if (deck.isEmpty()) {
            for (int i = 0; i < size; i++) deck.add(i);
            Collections.shuffle(deck, random);
        }
        return deck.remove(0);
    }

    private void answered(int player, boolean right, int points, String answer) {
        asked++;
        if (right) scores[player] += points;
        screen(right ? "✅ Correct! +" + points : "❌ The answer is " + answer);
        button("Next", 0xff28785d, this::next);
    }

    private void pick(int player, List<String> choices, String right, int points) {
        if (isBot(player)) {
            say("🤖 Thinking…", 18);
            later(() -> answered(player, random.nextInt(10) < 6, points, right));
            return;
        }
        for (String choice : choices) {
            button(choice, 0xff303746, () -> answered(player, choice.equals(right), points, right));
        }
    }

    // ---- Who am I? ----

    private void who(int player, int person, int clue) {
        screen(names.get(player) + ": who am I?");
        String[] p = HistoryData.PEOPLE[person];
        for (int i = 1; i <= clue + 1; i++) say("Clue " + i + ": " + p[i], 18);
        int worth = 3 - clue;
        say("Worth " + worth + " points now.", 14);
        if (clue < 2 && !isBot(player)) {
            button("💡 One more clue", 0xff7c3aed, () -> who(player, person, clue + 1));
        }
        // The same four names stay while more clues are shown.
        pick(player, HistoryData.choices(HistoryData.PEOPLE, 0, p[0], new Random(person * 31L + asked)), p[0], worth);
    }

    // ---- Timeline race ----

    private void timeline(int player) {
        List<Integer> round = HistoryData.round(random);
        if (isBot(player)) {
            say("🤖 Putting the events in order…", 18);
            later(() -> {
                List<Integer> guess = new ArrayList<>(round);
                if (random.nextInt(10) < 5) guess.sort((a, b) ->
                        (Integer) HistoryData.EVENTS[a][0] - (Integer) HistoryData.EVENTS[b][0]);
                order(player, guess);
            });
            return;
        }
        choose(player, round, new ArrayList<>());
    }

    private void choose(int player, List<Integer> left, List<Integer> picked) {
        screen(names.get(player) + ": oldest first");
        say("Tap the events from the oldest to the newest.", 16);
        for (int i = 0; i < picked.size(); i++) say((i + 1) + ". " + HistoryData.EVENTS[picked.get(i)][1], 16);
        for (int event : left) {
            button((String) HistoryData.EVENTS[event][1], 0xff303746, () -> {
                List<Integer> rest = new ArrayList<>(left), got = new ArrayList<>(picked);
                rest.remove(Integer.valueOf(event));
                got.add(event);
                if (rest.isEmpty()) order(player, got);
                else choose(player, rest, got);
            });
        }
        if (!picked.isEmpty()) {
            button("↩ Start again", 0xff9f1239, () -> {
                List<Integer> all = new ArrayList<>(picked);
                all.addAll(left);
                choose(player, all, new ArrayList<>());
            });
        }
    }

    /** One point for each event in its place. */
    private void order(int player, List<Integer> picked) {
        asked++;
        int right = HistoryData.inPlace(picked);
        scores[player] += right;
        screen(right == 4 ? "✅ All in order! +4" : right + " in the right place. +" + right);
        List<Integer> sorted = new ArrayList<>(picked);
        sorted.sort((a, b) -> (Integer) HistoryData.EVENTS[a][0] - (Integer) HistoryData.EVENTS[b][0]);
        for (int event : sorted) {
            say(HistoryData.year((Integer) HistoryData.EVENTS[event][0]) + " - " + HistoryData.EVENTS[event][1], 17);
        }
        button("Next", 0xff28785d, this::next);
    }

    // ---- Quiz and map ----

    private void quiz(int player) {
        String[] q = HistoryData.QUIZ[card(HistoryData.QUIZ.length)];
        say(q[0], 22);
        List<String> choices = new ArrayList<>();
        for (int i = 1; i < q.length; i++) choices.add(q[i]);
        Collections.shuffle(choices, random);
        pick(player, choices, q[1], 1);
        if (!isBot(player)) timer(20, () -> answered(player, false, 0, q[1]));
    }

    private void map(int player) {
        String[] p = HistoryData.PLACES[card(HistoryData.PLACES.length)];
        say("🗺 In which state is " + p[0] + "?", 22);
        pick(player, HistoryData.choices(HistoryData.PLACES, 1, p[1], random), p[1], 1);
    }
}
