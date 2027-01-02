package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public class MoreRulesTest {
    @Test
    public void tigersCaptureAndGamesEnd() {
        MoreRules.Goats g = new MoreRules.Goats();
        g.play(new MoreRules.Move(-1, 9, -1));
        boolean captured = false;
        for (MoreRules.Move m : g.moves()) captured |= m.from == 3 && m.over == 9 && m.to == 15;
        assertTrue(captured);
        for (int game = 0; game < 20; game++) {
            MoreRules.Goats play = new MoreRules.Goats();
            Random random = new Random(game);
            for (int i = 0; i < 150 && play.winner() == MoreRules.EMPTY; i++) play.play(play.best(random));
            assertTrue(play.captured <= MoreRules.TO_WIN);
        }
    }

    @Test
    public void computerTakesAndBlocksFour() {
        int[][] board = new int[MoreRules.ROWS][MoreRules.COLS];
        for (int c = 0; c < 3; c++) MoreRules.drop(board, c, 1);
        assertEquals(3, MoreRules.bestColumn(board, 1, new Random(1)));
        assertEquals(3, MoreRules.bestColumn(board, 2, new Random(1)));
        MoreRules.drop(board, 3, 1);
        assertTrue(MoreRules.four(board, 1));
    }
}
