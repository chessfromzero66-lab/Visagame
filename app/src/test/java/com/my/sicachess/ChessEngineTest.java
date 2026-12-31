package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ChessEngineTest {
    @Test
    public void startPositionPerftDepthThree() {
        assertEquals(8902, new ChessEngine().perft(3));
    }

    @Test
    public void kiwipetePerftDepthThree() {
        ChessEngine position = new ChessEngine(
                "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq -");
        assertEquals(97862, position.perft(3));
    }

    @Test
    public void endgamePerftDepthFour() {
        ChessEngine position = new ChessEngine("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - -");
        assertEquals(43238, position.perft(4));
    }

    @Test
    public void supportsCastlingEnPassantAndPromotion() {
        ChessEngine castle = new ChessEngine("r3k2r/8/8/8/8/8/8/R3K2R w KQkq -");
        assertTrue(castle.playUci("e1g1"));
        assertEquals('R', castle.pieceAt(ChessEngine.square("f1")));
        assertTrue(castle.playUci("e8c8"));
        assertEquals('r', castle.pieceAt(ChessEngine.square("d8")));

        ChessEngine enPassant = new ChessEngine("4k3/8/8/3pP3/8/8/8/4K3 w - d6");
        assertTrue(enPassant.playUci("e5d6"));
        assertEquals('\0', enPassant.pieceAt(ChessEngine.square("d5")));
        assertEquals('P', enPassant.pieceAt(ChessEngine.square("d6")));

        ChessEngine promotion = new ChessEngine("4k3/P7/8/8/8/8/8/4K3 w - -");
        assertTrue(promotion.playUci("a7a8n"));
        assertEquals('N', promotion.pieceAt(ChessEngine.square("a8")));
    }

    @Test
    public void rejectsPinnedMoveAndAllowsCheckEvasion() {
        ChessEngine pinned = new ChessEngine("k3r3/8/8/8/8/8/4R3/4K3 w - -");
        assertFalse(pinned.playUci("e2d2"));
        assertTrue(pinned.legalMoves().contains(new ChessEngine.Move(
                ChessEngine.square("e2"), ChessEngine.square("e8"))));
    }

    @Test
    public void identifiesMateStalemateAndDrawRules() {
        ChessEngine mate = new ChessEngine("7k/6Q1/6K1/8/8/8/8/8 b - -");
        assertEquals(ChessEngine.Result.CHECKMATE, mate.result());

        ChessEngine stalemate = new ChessEngine("7k/5Q2/6K1/8/8/8/8/8 b - -");
        assertEquals(ChessEngine.Result.STALEMATE, stalemate.result());

        ChessEngine fiftyMove = new ChessEngine("4k3/8/8/8/8/8/8/4K3 w - - 100 1");
        assertEquals(ChessEngine.Result.FIFTY_MOVE_DRAW, fiftyMove.result());

        ChessEngine repeated = new ChessEngine();
        for (int i = 0; i < 2; i++) {
            assertTrue(repeated.playUci("g1f3"));
            assertTrue(repeated.playUci("g8f6"));
            assertTrue(repeated.playUci("f3g1"));
            assertTrue(repeated.playUci("f6g8"));
        }
        assertEquals(ChessEngine.Result.THREEFOLD_DRAW, repeated.result());

        ChessEngine bareKings = new ChessEngine("4k3/8/8/8/8/8/8/4K3 w - -");
        assertEquals(ChessEngine.Result.INSUFFICIENT_MATERIAL, bareKings.result());
    }

    @Test
    public void engineFindsALegalMove() {
        ChessEngine engine = new ChessEngine();
        ChessEngine.Move move = engine.bestMove(2);
        assertNotNull(move);
        assertTrue(engine.legalMoves().contains(move));
    }

    @Test
    public void everyOfflinePuzzleHasAForcedMate() {
        assertTrue(PuzzleCatalog.all().size() >= 20);
        for (PuzzleCatalog.Puzzle puzzle : PuzzleCatalog.all()) {
            ChessEngine position = new ChessEngine(puzzle.fen);
            assertTrue(position.legalMoves().contains(puzzle.solution));
            assertTrue(position.play(puzzle.solution));
            if (puzzle.mateIn == 1) {
                assertEquals(ChessEngine.Result.CHECKMATE, position.result());
            } else {
                assertTrue(position.result() == ChessEngine.Result.CHECK
                        || position.result() == ChessEngine.Result.PLAYING);
                for (ChessEngine.Move defense : position.legalMoves()) {
                    ChessEngine afterDefense = position.copy();
                    assertTrue(afterDefense.play(defense));
                    boolean forcedMate = false;
                    for (ChessEngine.Move finish : afterDefense.legalMoves()) {
                        ChessEngine afterFinish = afterDefense.copy();
                        assertTrue(afterFinish.play(finish));
                        if (afterFinish.result() == ChessEngine.Result.CHECKMATE) {
                            forcedMate = true;
                            break;
                        }
                    }
                    assertTrue("Puzzle has a defense without mate: " + puzzle.fen, forcedMate);
                }
            }
        }
    }

    @Test
    public void eloUsesKFactorThirtyTwo() {
        assertEquals(1216, RatingBook.updateRating(1200, 1200, 1.0));
        assertEquals(1200, RatingBook.updateRating(1200, 1200, 0.5));
        assertEquals(1184, RatingBook.updateRating(1200, 1200, 0.0));
    }

    @Test
    public void secretWordCalloutsAndCountingFollowRules() {
        SecretWordRules.CalloutResult correct =
                SecretWordRules.resolveCallout("Penguin!", "penguin", 2, true);
        assertTrue(correct.targetEliminated);
        assertEquals(2, correct.callerChances);
        assertFalse(correct.callerEliminated);

        SecretWordRules.CalloutResult firstWrong =
                SecretWordRules.resolveCallout("parrot", "penguin", 2, true);
        assertFalse(firstWrong.targetEliminated);
        assertEquals(1, firstWrong.callerChances);
        assertFalse(firstWrong.callerEliminated);

        SecretWordRules.CalloutResult lastWrong =
                SecretWordRules.resolveCallout("parrot", "penguin", 1, true);
        assertEquals(0, lastWrong.callerChances);
        assertTrue(lastWrong.callerEliminated);
        assertEquals(2, SecretWordRules.countWordOccurrences(
                "PENGUIN, a penguin-like toy, and penguin!", "penguin"));
        assertEquals(2, SecretWordRules.winnerIndex(
                new boolean[] {true, false, false}, new int[] {20, 2, 8}));
    }
}
