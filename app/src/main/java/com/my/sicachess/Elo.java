package com.my.sicachess;

/** The Elo rating sum. Plain Java, so it can be tested. */
final class Elo {
    static final int START = 1200;

    /** The new rating after one game. Score is 1 for a win, 0.5 for a draw and 0 for a loss. */
    static int after(int mine, int other, double score) {
        double expected = 1 / (1 + Math.pow(10, (other - mine) / 400.0));
        return (int) Math.round(mine + 32 * (score - expected));
    }

    /** White's score from the words that end a game. */
    static double whiteScore(String outcome) {
        return outcome.contains("White wins") ? 1 : outcome.contains("Black wins") ? 0 : 0.5;
    }
}
