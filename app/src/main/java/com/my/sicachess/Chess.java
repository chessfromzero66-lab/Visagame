package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** A small chess board and engine. Square 0 is a8, square 63 is h1. White pieces are capitals. */
final class Chess {
    static final int MATE = 100000;
    private static final int[][] KNIGHT = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
    private static final int[][] STRAIGHT = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] SLANT = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    static final class Move {
        final int from, to;
        final char promotion;
        Move(int from, int to, char promotion) {
            this.from = from;
            this.to = to;
            this.promotion = promotion;
        }
        boolean same(Move other) {
            return other != null && from == other.from && to == other.to && promotion == other.promotion;
        }
        @Override public String toString() {
            return name(from) + "-" + name(to) + (promotion == 0 ? "" : "=" + Character.toUpperCase(promotion));
        }
    }

    final char[] board = new char[64];
    boolean white = true;
    private boolean wk = true, wq = true, bk = true, bq = true;
    private int passing = -1;
    int quiet;
    /** Secret Queen chess: where each side's hidden queen pawn stands (white, black), or -1. */
    final int[] secret = {-1, -1};
    /** Whether a side's queen was captured while still hidden. */
    final boolean[] lost = new boolean[2];
    /** Marks a move in which the hidden queen moves like a queen. */
    static final char AS_QUEEN = 'x';

    Chess() {
        this("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -");
    }

    Chess(String fen) {
        String[] part = fen.split(" ");
        int at = 0;
        for (char c : part[0].toCharArray()) {
            if (c == '/') continue;
            if (Character.isDigit(c)) {
                for (int i = 0; i < c - '0'; i++) board[at++] = '.';
            } else {
                board[at++] = c;
            }
        }
        white = part[1].equals("w");
        wk = part[2].contains("K");
        wq = part[2].contains("Q");
        bk = part[2].contains("k");
        bq = part[2].contains("q");
        if (!part[3].equals("-")) passing = (8 - (part[3].charAt(1) - '0')) * 8 + part[3].charAt(0) - 'a';
    }

    private Chess(Chess o) {
        System.arraycopy(o.board, 0, board, 0, 64);
        white = o.white;
        wk = o.wk;
        wq = o.wq;
        bk = o.bk;
        bq = o.bq;
        passing = o.passing;
        quiet = o.quiet;
        System.arraycopy(o.secret, 0, secret, 0, 2);
        System.arraycopy(o.lost, 0, lost, 0, 2);
    }

    static String name(int square) {
        return "" + (char) ('a' + square % 8) + (8 - square / 8);
    }

    static boolean isWhite(char piece) {
        return piece >= 'A' && piece <= 'Z';
    }

    private boolean own(char piece, boolean side) {
        return piece != '.' && isWhite(piece) == side;
    }

    /** The position after a move. This board is not changed. */
    Chess after(Move m) {
        Chess n = new Chess(this);
        char piece = n.board[m.from];
        char kind = Character.toLowerCase(piece);
        boolean capture = n.board[m.to] != '.';
        boolean asQueen = m.promotion == AS_QUEEN;
        int mine = white ? 0 : 1, theirs = 1 - mine;
        int taken = m.to;
        n.board[m.from] = '.';
        if (kind == 'p' && !asQueen && m.to == passing) {
            taken = m.to + (white ? 8 : -8);
            n.board[taken] = '.';
        }
        if (taken == n.secret[theirs]) {
            n.secret[theirs] = -1;
            n.lost[theirs] = true;
        }
        char becomes = asQueen ? 'q' : m.promotion;
        n.board[m.to] = becomes == 0 ? piece
                : white ? Character.toUpperCase(becomes) : becomes;
        if (m.from == n.secret[mine]) n.secret[mine] = becomes == 0 ? m.to : -1;
        if (kind == 'k' && Math.abs(m.to - m.from) == 2) {
            int rook = m.to > m.from ? m.from + 3 : m.from - 4;
            n.board[(m.from + m.to) / 2] = n.board[rook];
            n.board[rook] = '.';
        }
        n.passing = kind == 'p' && !asQueen && Math.abs(m.to - m.from) == 16 ? (m.from + m.to) / 2 : -1;
        if (piece == 'K') n.wk = n.wq = false;
        if (piece == 'k') n.bk = n.bq = false;
        for (int s : new int[]{m.from, m.to}) {
            if (s == 63) n.wk = false;
            if (s == 56) n.wq = false;
            if (s == 7) n.bk = false;
            if (s == 0) n.bq = false;
        }
        n.quiet = capture || kind == 'p' ? 0 : quiet + 1;
        n.white = !white;
        // A hidden queen that now gives check has to show itself.
        for (int side = 0; side < 2; side++) {
            if (n.secret[side] >= 0 && n.queenSees(n.secret[side], side == 0 ? 'k' : 'K')) n.reveal(side);
        }
        return n;
    }

    private boolean queenSees(int from, char target) {
        for (int[][] lines : new int[][][]{STRAIGHT, SLANT}) {
            for (int[] d : lines) {
                for (int y = from / 8 + d[0], x = from % 8 + d[1]; at(y, x) != 0; y += d[0], x += d[1]) {
                    if (at(y, x) == '.') continue;
                    if (at(y, x) == target) return true;
                    break;
                }
            }
        }
        return false;
    }

    /** Turns a side's hidden pawn into the queen it always was. */
    void reveal(int side) {
        if (secret[side] < 0) return;
        board[secret[side]] = side == 0 ? 'Q' : 'q';
        secret[side] = -1;
    }

    /** The board as one side knows it: without the other side's secret. */
    Chess seen(boolean side) {
        Chess copy = new Chess(this);
        copy.secret[side ? 1 : 0] = -1;
        return copy;
    }

    boolean attacked(int square, boolean byWhite) {
        int r = square / 8, f = square % 8;
        int pawnRow = r + (byWhite ? 1 : -1);
        char pawn = byWhite ? 'P' : 'p';
        if (at(pawnRow, f - 1) == pawn || at(pawnRow, f + 1) == pawn) return true;
        char knight = byWhite ? 'N' : 'n', king = byWhite ? 'K' : 'k', queen = byWhite ? 'Q' : 'q';
        for (int[] d : KNIGHT) if (at(r + d[0], f + d[1]) == knight) return true;
        for (int[][] lines : new int[][][]{STRAIGHT, SLANT}) {
            char slider = lines == STRAIGHT ? (byWhite ? 'R' : 'r') : (byWhite ? 'B' : 'b');
            for (int[] d : lines) {
                if (at(r + d[0], f + d[1]) == king) return true;
                for (int y = r + d[0], x = f + d[1]; at(y, x) != 0; y += d[0], x += d[1]) {
                    char c = at(y, x);
                    if (c == '.') continue;
                    if (c == slider || c == queen || y * 8 + x == secret[byWhite ? 0 : 1]) return true;
                    break;
                }
            }
        }
        return false;
    }

    private char at(int r, int f) {
        return r < 0 || r > 7 || f < 0 || f > 7 ? 0 : board[r * 8 + f];
    }

    boolean inCheck(boolean side) {
        char king = side ? 'K' : 'k';
        for (int s = 0; s < 64; s++) if (board[s] == king) return attacked(s, !side);
        return false;
    }

    List<Move> moves() {
        List<Move> all = new ArrayList<>();
        for (int s = 0; s < 64; s++) {
            if (own(board[s], white)) piece(s, all);
        }
        List<Move> legal = new ArrayList<>(all.size());
        for (Move m : all) if (!after(m).inCheck(white)) legal.add(m);
        return legal;
    }

    private void piece(int s, List<Move> out) {
        int r = s / 8, f = s % 8;
        char kind = Character.toLowerCase(board[s]);
        if (kind == 'p') {
            int step = white ? -1 : 1;
            int y = r + step;
            if (at(y, f) == '.') {
                pawnMove(s, y * 8 + f, out);
                if (r == (white ? 6 : 1) && at(y + step, f) == '.') out.add(new Move(s, (y + step) * 8 + f, (char) 0));
            }
            for (int x : new int[]{f - 1, f + 1}) {
                char c = at(y, x);
                if (c != 0 && (own(c, !white) || y * 8 + x == passing)) pawnMove(s, y * 8 + x, out);
            }
            if (s == secret[white ? 0 : 1]) {
                List<Move> queen = new ArrayList<>();
                slide(s, STRAIGHT, queen);
                slide(s, SLANT, queen);
                for (Move m : queen) out.add(new Move(s, m.to, AS_QUEEN));
            }
            return;
        }
        if (kind == 'n' || kind == 'k') {
            int[][] steps = kind == 'n' ? KNIGHT : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            for (int[] d : steps) {
                char c = at(r + d[0], f + d[1]);
                if (c != 0 && !own(c, white)) out.add(new Move(s, (r + d[0]) * 8 + f + d[1], (char) 0));
            }
            if (kind == 'k') castle(s, out);
            return;
        }
        if (kind != 'b') slide(s, STRAIGHT, out);
        if (kind != 'r') slide(s, SLANT, out);
    }

    private void slide(int s, int[][] lines, List<Move> out) {
        for (int[] d : lines) {
            for (int y = s / 8 + d[0], x = s % 8 + d[1]; at(y, x) != 0; y += d[0], x += d[1]) {
                char c = at(y, x);
                if (own(c, white)) break;
                out.add(new Move(s, y * 8 + x, (char) 0));
                if (c != '.') break;
            }
        }
    }

    private void pawnMove(int from, int to, List<Move> out) {
        if (to < 8 || to > 55) {
            for (char p : new char[]{'q', 'r', 'b', 'n'}) out.add(new Move(from, to, p));
        } else {
            out.add(new Move(from, to, (char) 0));
        }
    }

    private void castle(int s, List<Move> out) {
        if (s != (white ? 60 : 4) || attacked(s, !white)) return;
        char rook = white ? 'R' : 'r';
        if ((white ? wk : bk) && board[s + 3] == rook && board[s + 1] == '.' && board[s + 2] == '.'
                && !attacked(s + 1, !white)) out.add(new Move(s, s + 2, (char) 0));
        if ((white ? wq : bq) && board[s - 4] == rook && board[s - 1] == '.' && board[s - 2] == '.'
                && board[s - 3] == '.' && !attacked(s - 1, !white)) out.add(new Move(s, s - 2, (char) 0));
    }

    static int value(char piece) {
        switch (Character.toLowerCase(piece)) {
            case 'p': return 100;
            case 'n': return 320;
            case 'b': return 330;
            case 'r': return 500;
            case 'q': return 900;
            default: return 0;
        }
    }

    /** How good the position is for the side to move, in hundredths of a pawn. */
    private int score() {
        int total = 0, pieces = 0;
        for (char c : board) if (c != '.' && Character.toLowerCase(c) != 'p') pieces += value(c);
        boolean ending = pieces <= 2600;
        for (int s = 0; s < 64; s++) {
            char c = board[s];
            if (c == '.') continue;
            boolean w = isWhite(c);
            int up = w ? 7 - s / 8 : s / 8;
            int centre = 6 - (Math.abs(2 * (s % 8) - 7) + Math.abs(2 * (s / 8) - 7)) / 2;
            char kind = Character.toLowerCase(c);
            int v = value(c);
            if (s == secret[w ? 0 : 1]) v += 820;
            if (kind == 'p') v += up * (ending ? 12 : 4) + (centre > 3 ? 12 : 0);
            else if (kind == 'n' || kind == 'b') v += centre * 6;
            else if (kind == 'q') v += centre * 2;
            else if (kind == 'r') v += up == 6 ? 20 : 0;
            else v += ending ? centre * 8 : (up == 0 ? 20 : -20 * up) - centre * 5;
            total += w ? v : -v;
        }
        return white ? total : -total;
    }

    private static final class TimeUp extends RuntimeException { }

    private long deadline;

    private void order(List<Move> list, Chess at) {
        Collections.sort(list, (a, b) -> gain(at, b) - gain(at, a));
    }

    private static int gain(Chess at, Move m) {
        int g = m.promotion != 0 ? value(m.promotion) : 0;
        if (at.board[m.to] != '.') g += 10 * value(at.board[m.to]) - value(at.board[m.from]) / 10 + 10;
        return g;
    }

    private int search(Chess at, int depth, int alpha, int beta, int ply) {
        if (deadline > 0 && System.currentTimeMillis() > deadline) throw new TimeUp();
        if (depth <= 0) return captures(at, alpha, beta, 0);
        List<Move> list = at.moves();
        if (list.isEmpty()) return at.inCheck(at.white) ? -MATE + ply : 0;
        if (at.quiet >= 100) return 0;
        order(list, at);
        for (Move m : list) {
            int v = -search(at.after(m), depth - 1, -beta, -alpha, ply + 1);
            if (v >= beta) return beta;
            if (v > alpha) alpha = v;
        }
        return alpha;
    }

    /** Plays out captures, so that the score is not taken in the middle of an exchange. */
    private int captures(Chess at, int alpha, int beta, int depth) {
        int still = at.score();
        if (still >= beta) return beta;
        if (still > alpha) alpha = still;
        if (depth >= 4) return alpha;
        List<Move> list = at.moves();
        order(list, at);
        for (Move m : list) {
            if (at.board[m.to] == '.') continue;
            int v = -captures(at.after(m), -beta, -alpha, depth + 1);
            if (v >= beta) return beta;
            if (v > alpha) alpha = v;
        }
        return alpha;
    }

    /** The score of one move for the side making it. */
    int rate(Move m, int depth) {
        deadline = 0;
        return -search(after(m), depth - 1, -MATE - 1, MATE + 1, 1);
    }

    /**
     * The best move found, searching deeper until the depth or the time runs out. Noise makes
     * weaker players: each move's score is shifted by up to that many hundredths of a pawn.
     */
    Move best(int maxDepth, long millis, int noise, Random random) {
        List<Move> list = moves();
        if (list.isEmpty()) return null;
        Collections.shuffle(list, random);
        order(list, this);
        Move found = list.get(0);
        long end = System.currentTimeMillis() + millis;
        for (int depth = 1; depth <= maxDepth; depth++) {
            // The first depth always finishes, so there is always a sensible move.
            deadline = depth == 1 ? 0 : end;
            Move best = null;
            int alpha = -MATE - 1;
            try {
                for (Move m : list) {
                    int shift = noise == 0 ? 0 : random.nextInt(noise * 2 + 1) - noise;
                    int v = -search(after(m), depth - 1, -MATE - 1, noise == 0 ? -alpha : MATE + 1, 1) + shift;
                    if (best == null || v > alpha) {
                        alpha = v;
                        best = m;
                    }
                }
            } catch (TimeUp e) {
                break;
            }
            found = best;
            list.remove(best);
            list.add(0, best);
        }
        return found;
    }

    /** What the coach says about the move just chosen, before it is played. */
    String review(Move played, int depth) {
        Move top = best(depth, 2000, 0, new Random(1));
        if (top == null || top.same(played)) return "Good. That is the move I would play.";
        int lost = rate(top, depth) - rate(played, depth);
        if (lost < 50) return "Good move.";
        String why = "";
        Chess next = after(played);
        for (Move reply : next.moves()) {
            if (reply.to == played.to && !next.after(reply).attackedByMover(reply.to)) {
                why = " Your piece on " + name(played.to) + " can be taken for free.";
                break;
            }
        }
        String label = lost < 120 ? "Not the best." : lost < 300 ? "That is a mistake." : "That is a blunder.";
        return label + why + " Better was " + top + ".";
    }

    /** True when the side that has just been answered can take back on this square. */
    private boolean attackedByMover(int square) {
        return attacked(square, white);
    }

    /** Empty while the game goes on. */
    String result() {
        if (!moves().isEmpty()) return quiet >= 100 ? "Draw by the fifty move rule." : "";
        if (!inCheck(white)) return "Draw by stalemate.";
        return "Checkmate. " + (white ? "Black" : "White") + " wins.";
    }

    /** Positions with the same key count as repeats. */
    String key() {
        return new String(board) + white + wk + wq + bk + bq + passing + "," + secret[0] + "," + secret[1];
    }

    /** True when neither side has enough pieces left to give checkmate. */
    boolean bare() {
        int minor = 0;
        for (char c : board) {
            char kind = Character.toLowerCase(c);
            if (kind == 'p' || kind == 'r' || kind == 'q') return false;
            if (kind == 'n' || kind == 'b') minor++;
        }
        return minor <= 1;
    }

    /** The legal move written as, for example, e2-e4 or a7-a8=N, or null. */
    Move find(String text) {
        for (Move m : moves()) if (m.toString().equals(text)) return m;
        return null;
    }

    /** The result of a whole game, including repeated positions. Empty while it goes on. */
    static String outcome(List<Chess> positions) {
        Chess now = positions.get(positions.size() - 1);
        String end = now.result();
        if (!end.isEmpty()) return end;
        if (now.bare()) return "Draw. Not enough pieces to checkmate.";
        int same = 0;
        for (Chess p : positions) if (p.key().equals(now.key())) same++;
        return same >= 3 ? "Draw by repeating the position three times." : "";
    }

    /** Looks back over a finished or unfinished game and says which moves of a side went wrong. */
    static String report(List<Move> played, boolean white, int depth) {
        Chess game = new Chess();
        int good = 0, weak = 0, mistakes = 0, blunders = 0;
        List<int[]> worst = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < played.size(); i++) {
            Move m = played.get(i);
            if (game.white == white) {
                Move top = game.best(depth, 700, 0, new Random(1));
                int lost = top == null || top.same(m) ? 0 : game.rate(top, depth) - game.rate(m, depth);
                if (lost < 50) good++;
                else if (lost < 120) weak++;
                else {
                    if (lost < 300) mistakes++;
                    else blunders++;
                    worst.add(new int[]{lost, lines.size()});
                    lines.add("Move " + (i / 2 + 1) + ": you played " + m + ", better was " + top + ".");
                }
            }
            game = game.after(m);
        }
        if (good + weak + mistakes + blunders == 0) return (white ? "White" : "Black") + " has not moved yet.";
        StringBuilder out = new StringBuilder(white ? "White" : "Black").append(": ")
                .append(good).append(" good, ").append(weak).append(" not the best, ")
                .append(mistakes).append(" mistakes, ").append(blunders).append(" blunders.");
        Collections.sort(worst, (a, b) -> b[0] - a[0]);
        for (int i = 0; i < worst.size() && i < 3; i++) out.append('\n').append(lines.get(worst.get(i)[1]));
        return out.toString();
    }

    /** True when this move forces checkmate within that many of the mover's moves. */
    boolean mates(Move m, int moves) {
        Chess next = after(m);
        List<Move> replies = next.moves();
        if (replies.isEmpty()) return next.inCheck(next.white);
        if (moves <= 1) return false;
        for (Move reply : replies) {
            if (next.after(reply).mating(moves - 1) == null) return false;
        }
        return true;
    }

    /** A move that forces checkmate within that many moves, or null. */
    Move mating(int moves) {
        for (Move m : moves()) if (mates(m, moves)) return m;
        return null;
    }

    long count(int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (Move m : moves()) n += after(m).count(depth - 1);
        return n;
    }
}
