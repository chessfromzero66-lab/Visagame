package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public class BoardRulesTest {
    @Test
    public void pallanguzhiKeepsEverySeedAndEnds() {
        for (int game = 0; game < 200; game++) {
            BoardRules.Pallanguzhi p = new BoardRules.Pallanguzhi();
            Random random = new Random(game);
            int moves = 0;
            while (!p.over() && moves++ < 2000) {
                int pit;
                do pit = p.turn * 7 + random.nextInt(7);
                while (!p.canPlay(pit));
                p.play(pit);
                int total = p.store[0] + p.store[1];
                for (int s : p.pits) total += s;
                assertEquals(70, total);
            }
            assertTrue("game " + game, p.over());
        }
    }

    @Test
    public void computerPlaysWholeGames() {
        Random random = new Random(7);
        BoardRules.Pallanguzhi p = new BoardRules.Pallanguzhi();
        for (int i = 0; i < 2000 && !p.over(); i++) p.play(p.best(random));
        assertTrue(p.over());
        BoardRules.Dots d = new BoardRules.Dots();
        for (int i = 0; i < 60; i++) {
            int[] line = d.best(random);
            assertTrue(d.draw(line[0] == 1, line[1], line[2], 0) >= 0);
        }
        assertTrue(d.full());
    }

    @Test
    public void snakesAndLadders() {
        assertEquals(22, BoardRules.step(0, 3));
        assertEquals(5, BoardRules.step(20, 5));
        assertEquals(97, BoardRules.step(97, 6));
        assertEquals(100, BoardRules.step(97, 3));
    }

    @Test
    public void closesBoxes() {
        BoardRules.Dots d = new BoardRules.Dots();
        assertEquals(0, d.draw(true, 0, 0, 0));
        assertEquals(0, d.draw(true, 1, 0, 1));
        assertEquals(0, d.draw(false, 0, 0, 0));
        assertEquals(1, d.draw(false, 0, 1, 1));
        assertEquals(-1, d.draw(false, 0, 1, 0));
        assertEquals(2, d.owner[0][0]);
    }
}
