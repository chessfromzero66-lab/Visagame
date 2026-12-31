package com.my.sicachess;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ClassicChessTest {
    @Test
    public void playsLegalChess() {
        assertEquals(8902, new Chess().count(3));
        // A position full of castling, pins, promotions and en passant.
        assertEquals(97862, new Chess("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq -").count(3));
        assertEquals(43238, new Chess("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - -").count(4));
        Chess mate = new Chess("6k1/5ppp/8/8/8/8/8/R6K w - -");
        Chess.Move best = mate.best(3, 5000, 0, new java.util.Random(1));
        assertEquals("a1-a8", best.toString());
        assertEquals("Checkmate. White wins.", mate.after(best).result());
    }

    @Test
    public void findsDraws() {
        java.util.List<Chess> game = new java.util.ArrayList<>();
        Chess now = new Chess();
        game.add(now);
        for (String move : "g1-f3 g8-f6 f3-g1 f6-g8 g1-f3 g8-f6 f3-g1 f6-g8".split(" ")) {
            now = now.after(now.find(move));
            game.add(now);
        }
        assertEquals("Draw by repeating the position three times.", Chess.outcome(game));
        assertEquals("Draw. Not enough pieces to checkmate.", Chess.outcome(
                java.util.Collections.singletonList(new Chess("8/8/4k3/8/8/3NK3/8/8 w - -"))));
    }

    @Test
    public void reviewsGamesAndPlacesPictures() {
        java.util.List<Chess.Move> played = new java.util.ArrayList<>();
        Chess game = new Chess();
        for (String text : "f2-f3 e7-e5 g2-g4 d8-h4".split(" ")) {
            Chess.Move m = game.find(text);
            played.add(m);
            game = game.after(m);
        }
        org.junit.Assert.assertTrue(Chess.report(played, true, 3).contains("you played g2-g4"));
        org.junit.Assert.assertTrue(Chess.report(played, false, 3).startsWith("Black: 2 good"));
        String page = Builder.atTop("<body class=a><img src=\"SICA_LOGO\"></body>", true, true);
        org.junit.Assert.assertTrue(page.startsWith("<body class=a><img src=\"SICA_HERO\""));
        assertEquals("<body></body>", Builder.without("<body><img alt=x src=\"SICA_LOGO\"></body>", 0));
    }

    @Test
    public void puzzlesCanBeSolvedOnlyAsStated() {
        for (String[] puzzle : Puzzles.ALL) {
            Chess game = new Chess(puzzle[1]);
            int moves = Integer.parseInt(puzzle[0]);
            assertEquals(puzzle[1], true, game.mating(moves) != null);
            if (moves == 2) assertEquals(puzzle[1], true, game.mating(1) == null);
        }
    }

    @Test
    public void secretQueenRules() {
        // A pawn move keeps it hidden.
        Chess game = new Chess();
        game.secret[0] = 52;
        Chess quiet = game.after(game.find("e2-e4"));
        assertEquals(36, quiet.secret[0]);
        assertEquals('P', quiet.board[36]);
        // A queen move reveals it.
        Chess open = new Chess("4k3/8/8/8/8/8/4P3/K7 w - -");
        open.secret[0] = 52;
        Chess shown = open.after(open.find("e2-b5=X"));
        assertEquals('Q', shown.board[25]);
        assertEquals(-1, shown.secret[0]);
        // A pawn move that gives check as a queen reveals it too.
        Chess check = open.after(open.find("e2-e3"));
        assertEquals('Q', check.board[44]);
        // The other king may not step where the hidden queen looks, though it seems allowed.
        Chess trap = new Chess("7k/8/8/8/8/8/2P5/K7 b - -");
        trap.secret[0] = 50;
        assertEquals(null, trap.find("h8-h7"));
        assertEquals(true, trap.seen(false).find("h8-h7") != null);
        // Capturing it while hidden is remembered for the end of the game.
        Chess taken = new Chess("4k3/8/8/8/8/5p2/4P3/K7 b - -");
        taken.secret[0] = 52;
        Chess after = taken.after(taken.find("f3-e2"));
        assertEquals(true, after.lost[0]);
        assertEquals(-1, after.secret[0]);
    }

    @Test
    public void gradesMoves() {
        Chess start = new Chess();
        java.util.List<Chess.Move> none = new java.util.ArrayList<>();
        assertEquals(Grade.BOOK, Grade.of(start, none, start.find("e2-e4"), null, 2));
        // Leaving the queen to be taken.
        Chess hang = new Chess("4k3/8/2p5/8/8/8/3Q4/4K3 w - -");
        assertEquals(Grade.BLUNDER, Grade.of(hang, none, hang.find("d2-d5"), null, 2));
        // Mate in one that is not played.
        Chess mate = new Chess("6k1/5ppp/8/8/8/8/8/R3K3 w - -");
        assertEquals(Grade.MISS, Grade.of(mate, none, mate.find("e1-d2"), null, 2));
        assertEquals(Grade.BEST, Grade.of(mate, none, mate.find("a1-a8"), null, 2));
    }

    @Test
    public void ratesGames() {
        assertEquals(1216, Elo.after(1200, 1200, 1));
        assertEquals(1184, Elo.after(1200, 1200, 0));
        assertEquals(1200, Elo.after(1200, 1200, 0.5));
        assertEquals(true, Elo.after(1200, 1800, 1) > 1230);
        assertEquals(0.0, Elo.whiteScore("Checkmate. Black wins."), 0.001);
        assertEquals(0.5, Elo.whiteScore("Draw by stalemate."), 0.001);
    }

    @Test
    public void tellsWhichQueenWasRevealed() {
        Chess open = new Chess("4k3/8/8/8/8/8/4P3/K7 w - -");
        open.secret[0] = 52;
        Chess.Move queen = open.find("e2-b5=X");
        assertEquals(25, SecretQueenActivity.revealed(open, queen, open.after(queen))[0]);
        Chess.Move quiet = new Chess().find("e2-e4");
        assertEquals(-1, SecretQueenActivity.revealed(new Chess(), quiet, new Chess().after(quiet))[0]);
    }

    @Test
    public void suggestsFreeNames() {
        assertEquals("IC", Ratings.free(java.util.Arrays.asList("Ravi"), "IC"));
        assertEquals("IC1", Ratings.free(java.util.Arrays.asList("ic"), "IC"));
        assertEquals("IC2", Ratings.free(java.util.Arrays.asList("IC", "IC1"), "IC"));
    }

    @Test
    public void onlineGamesCountOnlyProperMoves() throws Exception {
        org.json.JSONObject game = new org.json.JSONObject("{\"white\":\"a\",\"black\":\"b\",\"moves\":{"
                + "\"m0\":{\"by\":\"a\",\"m\":\"e2-e4\"},\"m1\":{\"by\":\"a\",\"m\":\"e7-e5\"}}}");
        // The second move was written by the wrong player.
        assertEquals(2, Online.replay(game, null).size());
        assertEquals("ic", Online.key("I C"));
        assertEquals(true, Online.validDatabase("https://sica-chess-default-rtdb.asia-southeast1.firebasedatabase.app"));
        assertEquals(false, Online.validDatabase("https://example.com"));
    }

    @Test
    public void playsSecretQueenOnline() throws Exception {
        org.json.JSONObject game = new org.json.JSONObject("{\"white\":\"a\",\"black\":\"b\",\"secret\":true,\"moves\":{"
                + "\"m0\":{\"by\":\"a\",\"m\":\"secret e2\"},\"m1\":{\"by\":\"b\",\"m\":\"secret d7\"},"
                + "\"m2\":{\"by\":\"a\",\"m\":\"reveal\"},\"m3\":{\"by\":\"a\",\"m\":\"a2-a3\"}}}");
        java.util.List<Chess> positions = Online.replay(game, null);
        assertEquals(2, positions.size());
        Chess now = positions.get(1);
        assertEquals(52, now.secret[0]);
        assertEquals(-1, now.secret[1]);
        assertEquals('q', now.board[11]);
        assertEquals(-1, Online.secretSquare("secret e7", 0));
    }

    @Test
    public void explainsServerRefusals() {
        assertEquals("ADMIN_ONLY_OPERATION", Online.reason("{\"error\":{\"code\":400,\"message\":\"ADMIN_ONLY_OPERATION\"}}"));
        assertEquals("Permission denied", Online.reason("{\"error\":\"Permission denied\"}"));
        assertEquals(true, Online.advice("ADMIN_ONLY_OPERATION").contains("Anonymous"));
    }
}
