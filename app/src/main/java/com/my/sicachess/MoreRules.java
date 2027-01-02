package com.my.sicachess;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Aadu Puli Aattam and Four in a Row, with their computer players. Plain Java. */
final class MoreRules {
    private MoreRules() { }

    // ---- Aadu Puli Aattam: 23 points, 3 tigers, 15 goats ----

    static final int EMPTY = 0, TIGER = 1, GOAT = 2, TO_WIN = 5;
    static final int[][] LINES = {{1, 2, 3, 4, 5, 6}, {7, 8, 9, 10, 11, 12}, {13, 14, 15, 16, 17, 18},
            {19, 20, 21, 22}, {1, 7, 13}, {6, 12, 18}, {0, 2, 8, 14, 19}, {0, 3, 9, 15, 20},
            {0, 4, 10, 16, 21}, {0, 5, 11, 17, 22}};

    static final class Move {
        /** from is -1 when a goat is placed; over is -1 when nothing is captured. */
        final int from, to, over;

        Move(int from, int to, int over) {
            this.from = from;
            this.to = to;
            this.over = over;
        }
    }

    static final class Goats {
        final int[] at = new int[23];
        int toPlace = 15, captured;
        boolean goatTurn = true;

        Goats() {
            at[0] = at[3] = at[4] = TIGER;
        }

        private Goats(Goats o) {
            System.arraycopy(o.at, 0, at, 0, at.length);
            toPlace = o.toPlace;
            captured = o.captured;
            goatTurn = o.goatTurn;
        }

        List<Move> moves() {
            List<Move> out = new ArrayList<>();
            if (goatTurn && toPlace > 0) {
                for (int i = 0; i < at.length; i++) if (at[i] == EMPTY) out.add(new Move(-1, i, -1));
                return out;
            }
            int mine = goatTurn ? GOAT : TIGER;
            for (int[] line : LINES) {
                for (int i = 0; i < line.length; i++) {
                    if (at[line[i]] != mine) continue;
                    for (int step : new int[]{-1, 1}) {
                        int next = i + step, over = i + 2 * step;
                        if (next < 0 || next >= line.length) continue;
                        if (at[line[next]] == EMPTY) out.add(new Move(line[i], line[next], -1));
                        else if (!goatTurn && at[line[next]] == GOAT && over >= 0 && over < line.length
                                && at[line[over]] == EMPTY) {
                            out.add(new Move(line[i], line[over], line[next]));
                        }
                    }
                }
            }
            return out;
        }

        void play(Move m) {
            if (m.from < 0) toPlace--;
            else at[m.from] = EMPTY;
            at[m.to] = goatTurn ? GOAT : TIGER;
            if (m.over >= 0) {
                at[m.over] = EMPTY;
                captured++;
            }
            goatTurn = !goatTurn;
        }

        /** TIGER or GOAT once the game is over, else EMPTY. */
        int winner() {
            if (captured >= TO_WIN) return TIGER;
            if (moves().isEmpty()) return goatTurn ? TIGER : GOAT;
            return EMPTY;
        }

        private int value() {
            int won = winner();
            if (won != EMPTY) return won == TIGER ? 10000 : -10000;
            Goats tigers = new Goats(this);
            tigers.goatTurn = false;
            return captured * 100 + tigers.moves().size() * 4;
        }

        /** Looks three moves ahead. */
        Move best(Random random) {
            Move pick = null;
            int top = Integer.MIN_VALUE;
            for (Move m : moves()) {
                Goats next = new Goats(this);
                next.play(m);
                int v = (goatTurn ? -1 : 1) * search(next, 2, -100000, 100000) * 8 + random.nextInt(8);
                if (v > top) {
                    top = v;
                    pick = m;
                }
            }
            return pick;
        }

        private static int search(Goats g, int depth, int low, int high) {
            if (depth == 0 || g.winner() != EMPTY) return g.value();
            boolean tiger = !g.goatTurn;
            for (Move m : g.moves()) {
                Goats next = new Goats(g);
                next.play(m);
                int v = search(next, depth - 1, low, high);
                if (tiger) low = Math.max(low, v);
                else high = Math.min(high, v);
                if (low >= high) break;
            }
            return tiger ? low : high;
        }
    }

    // ---- Four in a Row: 7 across, 6 down, row 0 at the bottom ----

    static final int COLS = 7, ROWS = 6;

    /** Returns the row the coin falls to, or -1 when the column is full. */
    static int drop(int[][] board, int col, int who) {
        for (int r = 0; r < ROWS; r++) {
            if (board[r][col] == 0) {
                board[r][col] = who;
                return r;
            }
        }
        return -1;
    }

    static boolean four(int[][] board, int who) {
        int[][] ways = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                for (int[] w : ways) {
                    int n = 0;
                    while (n < 4) {
                        int y = r + w[0] * n, x = c + w[1] * n;
                        if (y < 0 || y >= ROWS || x < 0 || x >= COLS || board[y][x] != who) break;
                        n++;
                    }
                    if (n == 4) return true;
                }
            }
        }
        return false;
    }

    static int bestColumn(int[][] board, int who, Random random) {
        int pick = -1, top = Integer.MIN_VALUE;
        for (int c = 0; c < COLS; c++) {
            int row = drop(board, c, who);
            if (row < 0) continue;
            // Middle columns make more lines.
            int v = -score(board, 3 - who, 5) * 100 + (3 - Math.abs(3 - c)) * 10 + random.nextInt(10);
            board[row][c] = 0;
            if (v > top) {
                top = v;
                pick = c;
            }
        }
        return pick;
    }

    /** How good the board is for the player about to move. */
    private static int score(int[][] board, int who, int depth) {
        if (four(board, 3 - who)) return -(depth + 1);
        if (depth == 0) return 0;
        int best = Integer.MIN_VALUE;
        for (int c = 0; c < COLS; c++) {
            int row = drop(board, c, who);
            if (row < 0) continue;
            best = Math.max(best, -score(board, 3 - who, depth - 1));
            board[row][c] = 0;
            if (best > 0) break;
        }
        return best == Integer.MIN_VALUE ? 0 : best;
    }
}
