package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Roles, votes and winning for the four party games. No Android here, so the tests can check it. */
final class PartyRules {
    static final String WOLF = "Werewolf", SEER = "Seer", DOCTOR = "Doctor", VILLAGER = "Villager",
            SPY = "Spy", CIVILIAN = "Civilian", UNDERCOVER = "Undercover", WHITE = "Mr. White",
            FAKER = "Faker", PLAYER = "Player",
            IMPOSTOR = "Impostor";

    /**
     * Points for one round. Each player on a winning team gets 1. A hidden player who wins
     * (Spy, Faker, Impostor, Undercover or Mr. White) gets 2.
     */
    static int[] points(List<String> roles, String winner) {
        int[] points = new int[roles.size()];
        for (int i = 0; i < points.length; i++) {
            String role = roles.get(i);
            boolean hidden = role.equals(SPY) || role.equals(FAKER) || role.equals(IMPOSTOR)
                    || role.equals(UNDERCOVER) || role.equals(WHITE);
            boolean won;
            switch (winner) {
                case "Werewolves": won = role.equals(WOLF); break;
                case "Villagers": won = !role.equals(WOLF); break;
                case "Civilians": won = role.equals(CIVILIAN); break;
                case "Undercover": won = role.equals(UNDERCOVER); break;
                case "Mr. White": won = role.equals(WHITE); break;
                case "The Spy":
                case "The Faker":
                case "The Impostor": won = hidden; break;
                default: won = !hidden;
            }
            points[i] = won ? (hidden ? 2 : 1) : 0;
        }
        return points;
    }

    static List<String> werewolfRoles(int players, Random random) {
        List<String> roles = new ArrayList<>();
        int wolves = Math.max(1, players / 4);
        for (int i = 0; i < wolves; i++) roles.add(WOLF);
        roles.add(SEER);
        roles.add(DOCTOR);
        while (roles.size() < players) roles.add(VILLAGER);
        Collections.shuffle(roles, random);
        return roles;
    }

    /** One player gets the odd role and everyone else the other. */
    static List<String> oneOdd(int players, String odd, String rest, Random random) {
        List<String> roles = new ArrayList<>(Collections.nCopies(players, rest));
        roles.set(random.nextInt(players), odd);
        return roles;
    }

    static List<String> undercoverRoles(int players, int whites, Random random) {
        List<String> roles = new ArrayList<>();
        int undercover = players >= 7 ? 2 : 1;
        for (int i = 0; i < undercover; i++) roles.add(UNDERCOVER);
        for (int i = 0; i < whites; i++) roles.add(WHITE);
        while (roles.size() < players) roles.add(CIVILIAN);
        Collections.shuffle(roles, random);
        return roles;
    }

    /** The player with the most votes, or -1 for a tie or no votes. */
    static int mostVoted(int[] votes) {
        int best = -1, most = 0;
        boolean tie = false;
        for (int i = 0; i < votes.length; i++) {
            if (votes[i] > most) {
                most = votes[i];
                best = i;
                tie = false;
            } else if (votes[i] == most && most > 0) {
                tie = true;
            }
        }
        return tie ? -1 : best;
    }

    private static int alive(List<String> roles, boolean[] out, String role) {
        int n = 0;
        for (int i = 0; i < roles.size(); i++) if (!out[i] && roles.get(i).equals(role)) n++;
        return n;
    }

    /** "Villagers", "Werewolves", or null while the game goes on. */
    static String werewolfWinner(List<String> roles, boolean[] out) {
        int wolves = alive(roles, out, WOLF), others = 0;
        for (int i = 0; i < roles.size(); i++) if (!out[i] && !roles.get(i).equals(WOLF)) others++;
        if (wolves == 0) return "Villagers";
        return wolves >= others ? "Werewolves" : null;
    }

    static String undercoverWinner(List<String> roles, boolean[] out) {
        int civilians = alive(roles, out, CIVILIAN);
        int undercover = alive(roles, out, UNDERCOVER), white = alive(roles, out, WHITE);
        if (undercover + white == 0) return "Civilians";
        if (civilians > 1) return null;
        return undercover > 0 ? "Undercover" : "Mr. White";
    }

    static boolean sameWord(String guess, String word) {
        return clean(guess).equals(clean(word));
    }

    private static String clean(String s) {
        return s.replaceAll("[^\\p{L}\\p{M}\\p{N}]", "").toLowerCase(java.util.Locale.ROOT);
    }
}
