package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PuzzleCatalog {
    public static final class Puzzle {
        public final String fen;
        public final ChessEngine.Move solution;
        public final String title;
        public final int mateIn;

        private Puzzle(String fen, ChessEngine.Move solution, String title, int mateIn) {
            this.fen = fen;
            this.solution = solution;
            this.title = title;
            this.mateIn = mateIn;
        }
    }

    private static final List<Puzzle> PUZZLES = buildPuzzles();

    private PuzzleCatalog() { }

    public static List<Puzzle> all() {
        return Collections.unmodifiableList(PUZZLES);
    }

    private static List<Puzzle> buildPuzzles() {
        List<Puzzle> puzzles = new ArrayList<>();
        addSymmetries(puzzles, "7k/8/5KQ1/8/8/8/8/8 w - -", "g6g7", false, "Mate in 1", 1);
        addSymmetries(puzzles, "7k/8/6K1/6Q1/8/8/8/8 w - -", "g5d8", false, "Mate in 1", 1);
        addSymmetries(puzzles, "7k/8/5KQ1/8/8/8/8/8 w - -", "g6g7", true, "Mate in 1", 1);
        addSymmetries(puzzles, "7k/Q4K2/8/8/8/8/8/8 w - -", "a7a8", false, "Mate in 2", 2);
        addSymmetries(puzzles, "7k/8/3QK3/8/8/8/8/8 w - -", "e6f7", false, "Mate in 2", 2);
        return puzzles;
    }

    private static void addSymmetries(List<Puzzle> puzzles, String sourceFen, String sourceMove,
                                      boolean swapColors, String title, int mateIn) {
        ChessEngine source = new ChessEngine(sourceFen);
        ChessEngine.Move move = new ChessEngine.Move(
                ChessEngine.square(sourceMove.substring(0, 2)),
                ChessEngine.square(sourceMove.substring(2, 4)));
        for (int symmetry = 0; symmetry < 8; symmetry++) {
            char[] transformed = new char[64];
            for (int square = 0; square < 64; square++) {
                char piece = source.pieceAt(square);
                int target = transform(square, symmetry);
                transformed[target] = swapColors ? swap(piece) : piece;
            }
            int from = transform(move.from, symmetry);
            int to = transform(move.to, symmetry);
            boolean whiteMoves = !swapColors;
            puzzles.add(new Puzzle(toFen(transformed, whiteMoves),
                    new ChessEngine.Move(from, to), title, mateIn));
        }
    }

    private static int transform(int square, int symmetry) {
        int row = square / 8;
        int file = square % 8;
        if (symmetry >= 4) file = 7 - file;
        for (int turn = 0; turn < symmetry % 4; turn++) {
            int nextRow = file;
            int nextFile = 7 - row;
            row = nextRow;
            file = nextFile;
        }
        return row * 8 + file;
    }

    private static char swap(char piece) {
        if (piece == '\0') return piece;
        return Character.isUpperCase(piece) ? Character.toLowerCase(piece) : Character.toUpperCase(piece);
    }

    private static String toFen(char[] board, boolean whiteToMove) {
        StringBuilder fen = new StringBuilder();
        for (int row = 0; row < 8; row++) {
            int empty = 0;
            for (int file = 0; file < 8; file++) {
                char piece = board[row * 8 + file];
                if (piece == '\0') {
                    empty++;
                } else {
                    if (empty > 0) fen.append(empty);
                    fen.append(piece);
                    empty = 0;
                }
            }
            if (empty > 0) fen.append(empty);
            if (row < 7) fen.append('/');
        }
        return fen.append(whiteToMove ? " w - -" : " b - -").toString();
    }
}
