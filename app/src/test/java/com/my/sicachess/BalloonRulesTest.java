package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BalloonRulesTest {
    private static BalloonRules open() {
        BalloonRules r = new BalloonRules(900, 1, false, 1);
        r.huts.clear();
        return r;
    }

    @Test public void soloPlayerIsOutAtOnceAndOtherTeamWins() {
        BalloonRules r = open();
        BalloonRules.Player a = r.add("A", 0, 0, true, 300, 300);
        BalloonRules.Player b = r.add("B", 1, 1, true, 400, 300);
        r.soak(b, 200, a);
        assertTrue(b.out);
        assertEquals(1, a.soaks);
        r.step(0.03f);
        assertEquals(0, r.winner);
    }

    @Test public void knockedFriendCanBeRevived() {
        BalloonRules r = open();
        BalloonRules.Player a = r.add("A", 0, 0, true, 300, 300);
        BalloonRules.Player friend = r.add("F", 0, 2, true, 300, 300);
        BalloonRules.Player b = r.add("B", 1, 2, true, 800, 800);
        r.soak(a, 200, b);
        assertTrue(a.down);
        assertFalse(a.out);
        for (int i = 0; i < 120; i++) r.step(0.03f);
        assertTrue(a.standing());
        r.soak(a, 200, b);
        r.soak(friend, 200, b);
        assertTrue(a.out && friend.out);
    }

    @Test public void balloonHitsRivalButNotFriend() {
        BalloonRules r = open();
        BalloonRules.Player a = r.add("A", 0, 0, true, 300, 300);
        BalloonRules.Player b = r.add("B", 1, 0, true, 300, 300);
        a.x = 300; a.y = 300; b.x = 450; b.y = 300;
        assertTrue(r.throwAt(a, 1, 0));
        assertFalse(r.throwAt(a, 1, 0));
        for (int i = 0; i < 30; i++) r.step(0.03f);
        assertEquals(83, b.dry, 0.1);
    }

    @Test public void shopSpendsCoins() {
        BalloonRules.Gear g = new BalloonRules.Gear();
        assertFalse(g.buy(2));
        assertTrue(g.buy(3));
        assertFalse(g.buy(3));
        assertEquals(100, g.coins);
        assertFalse(g.buy(5));
    }

    @Test public void iceWallBlocksWaterAndWalkingButNotBombs() {
        BalloonRules r = open();
        BalloonRules.Player a = r.add("A", 0, 0, true, 300, 300);
        BalloonRules.Player b = r.add("B", 1, 0, true, 300, 300);
        a.x = 300; a.y = 300; b.x = 450; b.y = 300;
        assertTrue(r.buildWall(a));
        assertTrue(r.throwAt(b, -1, 0));
        for (int i = 0; i < 30; i++) r.step(0.03f);
        assertEquals(100, a.dry, 0.1);
        for (int i = 0; i < 60; i++) r.move(a, 1, 0, 0.03f);
        assertTrue(a.x < 342);
        assertTrue(r.throwBomb(b, a.x, a.y));
        for (int i = 0; i < 40; i++) r.step(0.03f);
        assertEquals(40, a.dry, 0.1);
    }

    @Test public void thunderTideStunsAndSoaksRivals() {
        BalloonRules r = open();
        BalloonRules.Player a = r.add("A", 0, 5, true, 450, 450);
        BalloonRules.Player b = r.add("B", 1, 0, true, 450, 450);
        a.x = 450; a.y = 450; b.x = 330; b.y = 450;
        assertTrue(r.useSkill(a));
        assertFalse(r.throwAt(b, 1, 0));
        for (int i = 0; i < 20; i++) r.step(0.03f);
        assertEquals(40, b.dry, 0.1);
        assertEquals(40, a.gear.coat, 0.1);
    }

    @Test public void computerSurvivalMatchesFinish() {
        for (int teamSize : new int[] {1, 2, 4}) {
            for (int seed = 0; seed < 4; seed++) {
                BalloonRules r = new BalloonRules(3600, 1, true, seed);
                r.addCrates(90);
                for (int i = 0; i < 32; i++) {
                    r.add("P" + i, i / teamSize, i % 5, false, 300 + (i % 6) * 600, 300 + (i / 6) * 600);
                }
                for (int step = 0; step < 30 * 500 && r.winner == -1; step++) r.step(1 / 30f);
                assertTrue("match did not end", r.winner != -1);
            }
        }
    }
}
