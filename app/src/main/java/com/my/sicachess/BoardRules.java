package com.my.sicachess;

/** The rules of Pallanguzhi, Snakes and Ladders, and Dots and Boxes. No Android, so tests can check them. */
final class BoardRules {
    /** Pallanguzhi: pits 0-6 belong to the first player and 7-13 to the second. One round. */
    static final class Pallanguzhi {
        final int[] pits = new int[14];
        final int[] store = new int[2];
        int turn;

        Pallanguzhi() {
            for (int i = 0; i < 14; i++) pits[i] = 5;
        }

        boolean canPlay(int pit) {
            return pit / 7 == turn && pits[pit] > 0;
        }

        void play(int pit) {
            if (!canPlay(pit)) return;
            int seeds = pits[pit], at = pit;
            pits[pit] = 0;
            for (int relay = 0; relay < 200; relay++) {
                while (seeds > 0) {
                    at = (at + 1) % 14;
                    pits[at]++;
                    seeds--;
                    // "Pasu": a pit that reaches four is taken at once.
                    if (pits[at] == 4) {
                        store[seeds == 0 ? turn : at / 7] += 4;
                        pits[at] = 0;
                    }
                }
                int next = (at + 1) % 14;
                if (pits[next] == 0) {
                    int after = (next + 1) % 14;
                    store[turn] += pits[after];
                    pits[after] = 0;
                    break;
                }
                seeds = pits[next];
                pits[next] = 0;
                at = next;
            }
            turn = 1 - turn;
            if (side(turn) == 0) finish();
        }

        /** The pit that takes the most seeds right now, for the computer player. */
        int best(java.util.Random random) {
            int chosen = -1, most = -1, ties = 0;
            for (int pit = turn * 7; pit < turn * 7 + 7; pit++) {
                if (!canPlay(pit)) continue;
                Pallanguzhi next = new Pallanguzhi();
                System.arraycopy(pits, 0, next.pits, 0, 14);
                next.store[0] = store[0];
                next.store[1] = store[1];
                next.turn = turn;
                next.play(pit);
                int got = next.store[turn] - next.store[1 - turn];
                if (chosen < 0 || got > most) {
                    most = got;
                    chosen = pit;
                    ties = 1;
                } else if (got == most && random.nextInt(++ties) == 0) chosen = pit;
            }
            return chosen;
        }

        private int side(int player) {
            int total = 0;
            for (int i = player * 7; i < player * 7 + 7; i++) total += pits[i];
            return total;
        }

        /** Seeds still on the board go to the side they are on. */
        private void finish() {
            for (int i = 0; i < 14; i++) {
                store[i / 7] += pits[i];
                pits[i] = 0;
            }
        }

        boolean over() {
            for (int p : pits) if (p > 0) return false;
            return true;
        }
    }

    /** Ladders go up and snakes go down: {from, to}. */
    static final int[][] JUMPS = {{3, 22}, {8, 30}, {28, 84}, {40, 59}, {51, 67}, {71, 91},
            {25, 5}, {46, 19}, {62, 18}, {74, 53}, {89, 68}, {99, 78}};

    /** The new square. The last square needs the exact number. */
    static int step(int from, int roll) {
        int to = from + roll;
        if (to > 100) return from;
        for (int[] j : JUMPS) if (j[0] == to) return j[1];
        return to;
    }

    static final class Dots {
        static final int N = 5;
        final boolean[][] across = new boolean[N + 1][N];
        final boolean[][] down = new boolean[N][N + 1];
        /** 0 for nobody, else the player number plus one. */
        final int[][] owner = new int[N][N];

        /** Draws a line. Returns the boxes it closed, or -1 if the line was already there. */
        int draw(boolean horizontal, int row, int col, int player) {
            boolean[][] lines = horizontal ? across : down;
            if (lines[row][col]) return -1;
            lines[row][col] = true;
            int closed = 0;
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    if (owner[r][c] == 0 && across[r][c] && across[r + 1][c] && down[r][c] && down[r][c + 1]) {
                        owner[r][c] = player + 1;
                        closed++;
                    }
                }
            }
            return closed;
        }

        private int sides(int r, int c) {
            return (across[r][c] ? 1 : 0) + (across[r + 1][c] ? 1 : 0)
                    + (down[r][c] ? 1 : 0) + (down[r][c + 1] ? 1 : 0);
        }

        /**
         * A line for the computer as {1 for across or 0 for down, row, column}: close a box if it can,
         * else avoid giving one away.
         */
        int[] best(java.util.Random random) {
            java.util.List<int[]> close = new java.util.ArrayList<>(), safe = new java.util.ArrayList<>(),
                    any = new java.util.ArrayList<>();
            for (int h = 0; h < 2; h++) {
                boolean[][] lines = h == 1 ? across : down;
                for (int r = 0; r < lines.length; r++) {
                    for (int c = 0; c < lines[r].length; c++) {
                        if (lines[r][c]) continue;
                        int first = h == 1 ? (r > 0 ? sides(r - 1, c) : 0) : (c > 0 ? sides(r, c - 1) : 0);
                        int second = h == 1 ? (r < N ? sides(r, c) : 0) : (c < N ? sides(r, c) : 0);
                        int[] line = {h, r, c};
                        any.add(line);
                        if (first == 3 || second == 3) close.add(line);
                        else if (first < 2 && second < 2) safe.add(line);
                    }
                }
            }
            java.util.List<int[]> from = !close.isEmpty() ? close : !safe.isEmpty() ? safe : any;
            return from.isEmpty() ? null : from.get(random.nextInt(from.size()));
        }

        boolean full() {
            for (int[] row : owner) for (int o : row) if (o == 0) return false;
            return true;
        }
    }
}
