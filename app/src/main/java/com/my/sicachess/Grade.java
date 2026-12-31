package com.my.sicachess;

import java.util.List;

/** How good one move was, as the coach shows it. */
enum Grade {
    BRILLIANT("!!", "Brilliant", 0xFF1BAA9C), GREAT("!", "Great", 0xFF4F86B5),
    BEST("\u2605", "Best move", 0xFF6A9A23), GOOD("\u2713", "Good", 0xFF6A9A23),
    BOOK("B", "Book move", 0xFFA9785A), INACCURACY("?!", "Inaccuracy", 0xFFD89B00),
    MISTAKE("?", "Mistake", 0xFFE07A35), MISS("\u2715", "Missed checkmate", 0xFFD03B30),
    BLUNDER("??", "Blunder", 0xFFB3261E);

    final String mark;
    final String words;
    final int colour;

    Grade(String mark, String words, int colour) {
        this.mark = mark;
        this.words = words;
        this.colour = colour;
    }

    /** Well-known openings. A move is a book move while the game follows one of these. */
    private static final String[] OPENINGS = {
            "e2-e4 e7-e5 g1-f3 b8-c6 f1-b5 a7-a6 b5-a4 g8-f6 e1-g1 f8-e7",
            "e2-e4 e7-e5 g1-f3 b8-c6 f1-c4 f8-c5 c2-c3 g8-f6 d2-d3",
            "e2-e4 e7-e5 g1-f3 b8-c6 f1-c4 g8-f6 d2-d3",
            "e2-e4 e7-e5 g1-f3 b8-c6 d2-d4 e5-d4 f3-d4",
            "e2-e4 e7-e5 g1-f3 g8-f6 f3-e5 d7-d6",
            "e2-e4 e7-e5 b1-c3 g8-f6",
            "e2-e4 c7-c5 g1-f3 d7-d6 d2-d4 c5-d4 f3-d4 g8-f6 b1-c3 a7-a6",
            "e2-e4 c7-c5 g1-f3 b8-c6 d2-d4 c5-d4 f3-d4",
            "e2-e4 c7-c5 g1-f3 e7-e6 d2-d4 c5-d4 f3-d4",
            "e2-e4 e7-e6 d2-d4 d7-d5 b1-c3",
            "e2-e4 c7-c6 d2-d4 d7-d5 b1-c3",
            "e2-e4 d7-d5 e4-d5 d8-d5 b1-c3",
            "d2-d4 d7-d5 c2-c4 e7-e6 b1-c3 g8-f6 c1-g5 f8-e7",
            "d2-d4 d7-d5 c2-c4 c7-c6 g1-f3 g8-f6",
            "d2-d4 d7-d5 c2-c4 d5-c4 g1-f3",
            "d2-d4 d7-d5 c1-f4 g8-f6 e2-e3",
            "d2-d4 g8-f6 c2-c4 g7-g6 b1-c3 f8-g7 e2-e4 d7-d6",
            "d2-d4 g8-f6 c2-c4 e7-e6 b1-c3 f8-b4",
            "c2-c4 e7-e5 b1-c3 g8-f6",
            "g1-f3 d7-d5 g2-g3 g8-f6 f1-g2"};

    static boolean inBook(List<Chess.Move> before, Chess.Move move) {
        StringBuilder line = new StringBuilder();
        for (Chess.Move m : before) line.append(m).append(' ');
        String played = line.append(move).append(' ').toString();
        for (String opening : OPENINGS) if ((opening + " ").startsWith(played)) return true;
        return false;
    }

    /**
     * Grades a move made in this position. The suggestion is the move the coach showed, if any.
     * Takes a second or two, so call from a background thread.
     */
    static Grade of(Chess at, List<Chess.Move> before, Chess.Move played, Chess.Move suggested, int depth) {
        if (inBook(before, played)) return BOOK;
        Chess next = at.after(played);
        if (next.moves().isEmpty() && next.inCheck(next.white)) return BEST;
        if (at.mating(1) != null) return MISS;
        int mine = at.rate(played, depth);
        int top = mine, second = -Chess.MATE * 2;
        for (Chess.Move m : at.moves()) {
            if (m.same(played)) continue;
            int score = at.rate(m, depth);
            top = Math.max(top, score);
            second = Math.max(second, score);
        }
        int lost = top - mine;
        boolean best = lost < 15 || played.same(suggested);
        if (best && sacrifice(at, next, played) && mine > -50) return BRILLIANT;
        if (best && second > -Chess.MATE * 2 && mine - second >= 150 && at.board[played.to] == '.') return GREAT;
        if (best) return BEST;
        if (lost < 80) return GOOD;
        if (lost < 150) return INACCURACY;
        return lost < 300 ? MISTAKE : BLUNDER;
    }

    /** True when the piece just moved can be taken and that loses material on the face of it. */
    private static boolean sacrifice(Chess at, Chess next, Chess.Move played) {
        int moved = Chess.value(at.board[played.from]);
        int taken = at.board[played.to] == '.' ? 0 : Chess.value(at.board[played.to]);
        if (moved < 300 || moved - taken < 200) return false;
        for (Chess.Move reply : next.moves()) {
            if (reply.to != played.to) continue;
            Chess then = next.after(reply);
            int attacker = Chess.value(next.board[reply.from]);
            boolean canTakeBack = then.attacked(played.to, at.white);
            if (!canTakeBack || attacker < moved - taken) return true;
        }
        return false;
    }
}
