package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Quiz Battle. */
public class WordGameActivity extends GameBase {
    static final String[] NAMES = {"Quiz Battle"};
    static final String[] RULES = {HowTo.QUIZ};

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

    private int asked;
    private int[] scores;
    private final List<String[]> deck = new ArrayList<>();
    private final Random random = new Random();

    @Override String game() { return NAMES[0]; }
    @Override String rules() { return RULES[0]; }
    @Override int min() { return 2; }
    @Override int max() { return 8; }

    @Override
    void start() {
        scores = new int[names.size()];
        asked = 0;
        deck.clear();
        Collections.addAll(deck, QUESTIONS);
        Collections.shuffle(deck);
        question();
    }

    private String[] card() {
        String[] next = deck.remove(0);
        deck.add(next);
        return next;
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
}
