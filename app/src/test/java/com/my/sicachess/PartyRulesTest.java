package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class PartyRulesTest {
    @Test
    public void dealsRoles() {
        for (int n = 5; n <= 12; n++) {
            List<String> r = PartyRules.werewolfRoles(n, new Random(n));
            assertEquals(n, r.size());
            assertEquals(Math.max(1, n / 4), Collections.frequency(r, PartyRules.WOLF));
            assertEquals(1, Collections.frequency(r, PartyRules.SEER));
            assertEquals(1, Collections.frequency(r, PartyRules.DOCTOR));
        }
        assertEquals(1, Collections.frequency(PartyRules.oneOdd(6, PartyRules.SPY, PartyRules.PLAYER,
                new Random(1)), PartyRules.SPY));
        List<String> u = PartyRules.undercoverRoles(8, 1, new Random(2));
        assertEquals(2, Collections.frequency(u, PartyRules.UNDERCOVER));
        assertEquals(1, Collections.frequency(u, PartyRules.WHITE));
    }

    @Test
    public void countsVotes() {
        assertEquals(1, PartyRules.mostVoted(new int[]{1, 3, 1}));
        assertEquals(-1, PartyRules.mostVoted(new int[]{2, 2, 1}));
        assertEquals(-1, PartyRules.mostVoted(new int[]{0, 0}));
    }

    @Test
    public void findsTheWinner() {
        List<String> r = Arrays.asList(PartyRules.WOLF, PartyRules.VILLAGER, PartyRules.SEER, PartyRules.DOCTOR);
        assertNull(PartyRules.werewolfWinner(r, new boolean[4]));
        assertEquals("Villagers", PartyRules.werewolfWinner(r, new boolean[]{true, false, false, false}));
        assertEquals("Werewolves", PartyRules.werewolfWinner(r, new boolean[]{false, true, true, false}));
        List<String> u = Arrays.asList(PartyRules.UNDERCOVER, PartyRules.WHITE, PartyRules.CIVILIAN, PartyRules.CIVILIAN);
        assertNull(PartyRules.undercoverWinner(u, new boolean[4]));
        assertEquals("Civilians", PartyRules.undercoverWinner(u, new boolean[]{true, true, false, false}));
        assertEquals("Undercover", PartyRules.undercoverWinner(u, new boolean[]{false, false, true, false}));
        assertEquals("Mr. White", PartyRules.undercoverWinner(u, new boolean[]{true, false, true, false}));
        assertTrue(PartyRules.sameWord(" Coffee! ", "coffee"));
    }

    @Test
    public void givesPoints() {
        List<String> r = Arrays.asList(PartyRules.IMPOSTOR, PartyRules.PLAYER, PartyRules.PLAYER);
        org.junit.Assert.assertArrayEquals(new int[]{0, 1, 1}, PartyRules.points(r, "The players"));
        org.junit.Assert.assertArrayEquals(new int[]{2, 0, 0}, PartyRules.points(r, "The Impostor"));
        List<String> w = Arrays.asList(PartyRules.WOLF, PartyRules.SEER, PartyRules.VILLAGER);
        org.junit.Assert.assertArrayEquals(new int[]{0, 1, 1}, PartyRules.points(w, "Villagers"));
        org.junit.Assert.assertArrayEquals(new int[]{1, 0, 0}, PartyRules.points(w, "Werewolves"));
        List<String> u = Arrays.asList(PartyRules.UNDERCOVER, PartyRules.WHITE, PartyRules.CIVILIAN);
        org.junit.Assert.assertArrayEquals(new int[]{0, 0, 1}, PartyRules.points(u, "Civilians"));
        org.junit.Assert.assertArrayEquals(new int[]{0, 2, 0}, PartyRules.points(u, "Mr. White"));
    }

    @Test
    public void ordersTheWinnersBoard() {
        java.util.Map<String, Integer> wins = new java.util.HashMap<>();
        wins.put("Asha", 1);
        wins.put("Ravi", 3);
        assertEquals("1. Ravi: 3 wins\n2. Asha: 1 wins", Winners.board(wins));
    }
}
