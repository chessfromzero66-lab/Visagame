package com.my.sicachess;

import java.util.Locale;

public final class SecretWordRules {
    public static final class CalloutResult {
        public final boolean targetEliminated;
        public final int callerChances;
        public final boolean callerEliminated;

        private CalloutResult(boolean targetEliminated, int callerChances, boolean callerEliminated) {
            this.targetEliminated = targetEliminated;
            this.callerChances = callerChances;
            this.callerEliminated = callerEliminated;
        }
    }

    private SecretWordRules() { }

    public static CalloutResult resolveCallout(String guess, String targetWord,
                                               int callerChances, boolean eliminateAtZero) {
        if (callerChances < 0 || callerChances > 2) {
            throw new IllegalArgumentException("Call-out chances must be between 0 and 2.");
        }
        if (guess == null || guess.trim().isEmpty() || targetWord == null || targetWord.isEmpty()) {
            throw new IllegalArgumentException("A guess and target word are required.");
        }
        // "Penguin!" must count as "penguin": ignore punctuation around the guess.
        String cleaned = guess.replaceAll("[^\\p{L}\\p{M}\\p{N} -]", "").trim();
        if (cleaned.equalsIgnoreCase(targetWord.trim())) {
            return new CalloutResult(true, callerChances, false);
        }
        int remaining = Math.max(0, callerChances - 1);
        return new CalloutResult(false, remaining, eliminateAtZero && remaining == 0);
    }

    public static int countWordOccurrences(String transcript, String secretWord) {
        if (transcript == null || secretWord == null || secretWord.trim().isEmpty()) return 0;
        String normalized = transcript.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 -]", " ");
        String target = secretWord.toLowerCase(Locale.ROOT);
        int count = 0;
        for (String token : normalized.trim().split("\\s+")) {
            if (token.equals(target)) count++;
        }
        return count;
    }

    public static int winnerIndex(boolean[] eliminated, int[] wordCounts) {
        if (eliminated == null || wordCounts == null || eliminated.length != wordCounts.length
                || eliminated.length == 0) {
            throw new IllegalArgumentException("Player state arrays must have matching, nonzero lengths.");
        }
        int winner = -1;
        for (int i = 0; i < eliminated.length; i++) {
            if (!eliminated[i] && (winner < 0 || wordCounts[i] > wordCounts[winner])) winner = i;
        }
        if (winner >= 0) return winner;
        for (int i = 0; i < wordCounts.length; i++) {
            if (winner < 0 || wordCounts[i] > wordCounts[winner]) winner = i;
        }
        return winner;
    }
}
