package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BattleRulesTest {
    private static BattleRules open() {
        BattleRules r = new BattleRules(1400, 1, 1000, 100, 1);
        r.huts.clear();
        return r;
    }

    private static BattleRules.Player at(BattleRules r, String name, int team, float x, float y) {
        BattleRules.Player p = r.add(name, team, 0, true, x, y);
        p.x = x;
        p.y = y;
        return p;
    }

    @Test public void bulletDamagesAtOnceAndHeadshotIsStronger() {
        BattleRules r = open();
        BattleRules.Player a = at(r, "A", 0, 500, 700);
        BattleRules.Player b = at(r, "B", 1, 700, 712);
        a.gear.gun = 3;
        r.equip(a, a.gear);
        assertTrue(r.shoot(a, 1, 0));
        assertEquals(40, b.hp, 1);
        assertEquals(4, a.ammo);
        BattleRules.Player c = at(r, "C", 1, 700, 900);
        a.wait = 0;
        a.y = 900;
        r.shoot(a, 1, 0);
        assertTrue(c.out || c.down);
    }

    @Test public void knockedEnemyCanBeFinishedAndRoundIsWon() {
        BattleRules r = open();
        BattleRules.Player a = at(r, "A", 0, 500, 700);
        BattleRules.Player b = at(r, "B", 1, 650, 700);
        BattleRules.Player other = at(r, "C", 1, 900, 200);
        // Computer enemies, held still so only the shooting is tested.
        b.human = false;
        other.human = false;
        b.stun = 1000;
        other.stun = 1000;
        for (int i = 0; i < 200 && !b.out; i++) {
            r.shoot(a, 1, 0);
            r.step(0.03f);
        }
        assertTrue(b.out);
        assertEquals(1, a.kills);
        BattleRules.Player c = r.players.get(2);
        r.hurt(c, 500, a, "AK", false);
        r.step(0.03f);
        assertEquals(0, r.winner);
    }

    @Test public void glooWallStopsBulletsAndWalking() {
        BattleRules r = open();
        BattleRules.Player a = at(r, "A", 0, 500, 700);
        BattleRules.Player b = at(r, "B", 1, 700, 700);
        assertTrue(r.buildWall(a));
        assertTrue(r.shoot(b, -1, 0));
        assertEquals(BattleRules.HP, a.hp, 0.1);
        assertFalse(r.canSee(a.x, a.y, b.x, b.y));
        for (int i = 0; i < 60; i++) r.move(a, 1, 0, 0.03f);
        assertTrue(a.x < 542);
    }

    @Test public void knockedPlayerGetsTimeAndCanGetUpAloneOnce() {
        BattleRules r = open();
        BattleRules.Player a = at(r, "A", 0, 500, 700);
        BattleRules.Player b = r.add("B", 1, 0, true, 900, 200);
        b.human = false;
        b.stun = 1000;
        r.hurt(a, 500, b, "AK", false);
        assertTrue(a.down);
        for (int i = 0; i < 300; i++) r.step(0.05f);
        assertFalse(a.out);
        assertEquals(-1, r.winner);
        assertTrue(r.reviveSelf(a));
        for (int i = 0; i < 110; i++) r.step(0.05f);
        assertTrue(a.standing());
        r.hurt(a, 500, b, "AK", false);
        assertTrue(a.out);
    }

    @Test public void emptyMagazineReloads() {
        BattleRules r = open();
        BattleRules.Player a = at(r, "A", 0, 500, 700);
        at(r, "B", 1, 500, 100);
        for (int i = 0; i < BattleRules.MAGAZINE[0]; i++) {
            a.wait = 0;
            assertTrue(r.shoot(a, 1, 0));
        }
        a.wait = 0;
        assertFalse(r.shoot(a, 1, 0));
        for (int i = 0; i < 60; i++) r.step(0.03f);
        assertEquals(BattleRules.MAGAZINE[0], a.ammo);
    }

    @Test public void thunderStrikeHitsNearbyEnemies() {
        BattleRules r = open();
        BattleRules.Player a = at(r, "A", 0, 500, 700);
        BattleRules.Player b = at(r, "B", 1, 500, 500);
        assertTrue(r.usePower(a));
        assertEquals(110, b.hp, 0.1);
        assertFalse(r.shoot(b, 0, 1));
    }

    @Test public void shopSpendsCoins() {
        BattleRules.Gear g = new BattleRules.Gear();
        assertFalse(g.buy(2));
        assertTrue(g.buy(0));
        assertEquals(200, g.coins);
        assertFalse(g.buy(3));
        assertTrue(g.buy(5));
    }

    @Test public void computerMatchesFinish() {
        for (int teamSize : new int[] {1, 2, 4}) {
            for (int seed = 0; seed < 4; seed++) {
                BattleRules r = new BattleRules(3600, 1, 30, 240, seed);
                r.addCrates(90);
                for (int i = 0; i < 32; i++) {
                    r.add("P" + i, i / teamSize, i % 4, false, 300 + (i % 6) * 600, 300 + (i / 6) * 600);
                }
                finish(r);
            }
        }
        for (int seed = 0; seed < 8; seed++) {
            BattleRules r = new BattleRules(1400, 1, 30, 60, seed);
            for (int i = 0; i < 8; i++) r.add("P" + i, i / 4, i % 4, false, i < 4 ? 140 : 1260, 430 + (i % 4) * 180);
            finish(r);
        }
    }

    private static void finish(BattleRules r) {
        for (int step = 0; step < 30 * 500 && r.winner == -1; step++) r.step(1 / 30f);
        assertTrue("match did not end", r.winner != -1);
    }
}
