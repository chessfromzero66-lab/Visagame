package com.my.sicachess;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A small, self-contained legal chess rules engine. Square 0 is a8 and square 63 is h1. */
public final class ChessEngine {
    public static final String START_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    private static final int WHITE_KING_SIDE = 1;
    private static final int WHITE_QUEEN_SIDE = 2;
    private static final int BLACK_KING_SIDE = 4;
    private static final int BLACK_QUEEN_SIDE = 8;
    private static final int MATE_SCORE = 100_000;

    private final char[] squares = new char[64];
    private boolean whiteToMove;
    private int castlingRights;
    private int enPassantSquare;
    private int halfmoveClock;
    private int fullmoveNumber;
    private final Map<String, Integer> repetitions = new HashMap<>();
    private final List<String> repetitionHistory = new ArrayList<>();

    public static final class Move {
        public final int from;
        public final int to;
        public final char promotion;

        public Move(int from, int to) {
            this(from, to, '\0');
        }

        public Move(int from, int to, char promotion) {
            this.from = from;
            this.to = to;
            this.promotion = promotion == '\0' ? '\0' : Character.toUpperCase(promotion);
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Move)) return false;
            Move move = (Move) other;
            return from == move.from && to == move.to && promotion == move.promotion;
        }

        @Override
        public int hashCode() {
            return (from * 64 + to) * 32 + promotion;
        }

        @Override
        public String toString() {
            return squareName(from) + squareName(to)
                    + (promotion == '\0' ? "" : Character.toLowerCase(promotion));
        }
    }

    public enum Result {
        PLAYING, CHECK, CHECKMATE, STALEMATE, FIFTY_MOVE_DRAW,
        THREEFOLD_DRAW, INSUFFICIENT_MATERIAL
    }

    public ChessEngine() {
        this(START_FEN);
    }

    public ChessEngine(String fen) {
        loadFen(fen);
    }

    private ChessEngine(ChessEngine source) {
        System.arraycopy(source.squares, 0, squares, 0, 64);
        whiteToMove = source.whiteToMove;
        castlingRights = source.castlingRights;
        enPassantSquare = source.enPassantSquare;
        halfmoveClock = source.halfmoveClock;
        fullmoveNumber = source.fullmoveNumber;
        repetitions.putAll(source.repetitions);
        repetitionHistory.addAll(source.repetitionHistory);
    }

    public ChessEngine copy() {
        return new ChessEngine(this);
    }

    public boolean isWhiteToMove() {
        return whiteToMove;
    }

    public char pieceAt(int square) {
        checkSquare(square);
        return squares[square];
    }

    public int halfmoveClock() {
        return halfmoveClock;
    }

    public String toFen() {
        StringBuilder fen = new StringBuilder();
        for (int rank = 0; rank < 8; rank++) {
            int empty = 0;
            for (int file = 0; file < 8; file++) {
                char piece = squares[rank * 8 + file];
                if (piece == '\0') {
                    empty++;
                } else {
                    if (empty > 0) fen.append(empty);
                    fen.append(piece);
                    empty = 0;
                }
            }
            if (empty > 0) fen.append(empty);
            if (rank != 7) fen.append('/');
        }
        fen.append(whiteToMove ? " w " : " b ");
        if (castlingRights == 0) {
            fen.append('-');
        } else {
            if ((castlingRights & WHITE_KING_SIDE) != 0) fen.append('K');
            if ((castlingRights & WHITE_QUEEN_SIDE) != 0) fen.append('Q');
            if ((castlingRights & BLACK_KING_SIDE) != 0) fen.append('k');
            if ((castlingRights & BLACK_QUEEN_SIDE) != 0) fen.append('q');
        }
        fen.append(' ').append(enPassantSquare < 0 ? "-" : squareName(enPassantSquare));
        fen.append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber);
        return fen.toString();
    }

    public static int square(String name) {
        if (name == null || name.length() != 2) throw new IllegalArgumentException("Invalid square");
        int file = name.charAt(0) - 'a';
        int rank = '8' - name.charAt(1);
        if (file < 0 || file > 7 || rank < 0 || rank > 7) {
            throw new IllegalArgumentException("Invalid square: " + name);
        }
        return rank * 8 + file;
    }

    public static String squareName(int square) {
        checkSquare(square);
        return "" + (char) ('a' + square % 8) + (char) ('8' - square / 8);
    }

    public List<Move> legalMoves() {
        List<Move> legal = new ArrayList<>();
        for (Move move : pseudoLegalMoves()) {
            ChessEngine next = copy();
            next.applyUnchecked(move);
            if (!next.isInCheck(!next.whiteToMove)) legal.add(move);
        }
        return legal;
    }

    public boolean play(Move move) {
        if (move == null || !legalMoves().contains(move)) return false;
        applyUnchecked(move);
        return true;
    }

    public boolean playUci(String uci) {
        if (uci == null || (uci.length() != 4 && uci.length() != 5)) return false;
        try {
            int from = square(uci.substring(0, 2));
            int to = square(uci.substring(2, 4));
            char promotion = uci.length() == 5 ? uci.charAt(4) : '\0';
            return play(new Move(from, to, promotion));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isInCheck(boolean white) {
        char king = white ? 'K' : 'k';
        int kingSquare = -1;
        for (int i = 0; i < 64; i++) {
            if (squares[i] == king) {
                kingSquare = i;
                break;
            }
        }
        return kingSquare < 0 || isSquareAttacked(kingSquare, !white);
    }

    public Result result() {
        List<Move> moves = legalMoves();
        boolean check = isInCheck(whiteToMove);
        if (moves.isEmpty()) return check ? Result.CHECKMATE : Result.STALEMATE;
        if (halfmoveClock >= 100) return Result.FIFTY_MOVE_DRAW;
        if (repetitions.getOrDefault(positionKey(), 0) >= 3) return Result.THREEFOLD_DRAW;
        if (hasInsufficientMaterial()) return Result.INSUFFICIENT_MATERIAL;
        return check ? Result.CHECK : Result.PLAYING;
    }

    public int perft(int depth) {
        if (depth < 0) throw new IllegalArgumentException("Depth cannot be negative");
        if (depth == 0) return 1;
        int nodes = 0;
        for (Move move : legalMoves()) {
            ChessEngine next = copy();
            next.applyUnchecked(move);
            nodes += next.perft(depth - 1);
        }
        return nodes;
    }

    public Move bestMove(int depth) {
        List<Move> moves = legalMoves();
        if (moves.isEmpty()) return null;
        orderMoves(moves);
        Move best = moves.get(0);
        int bestScore = Integer.MIN_VALUE;
        int alpha = -MATE_SCORE;
        for (Move move : moves) {
            ChessEngine next = copy();
            next.applyUnchecked(move);
            int score = -search(next, Math.max(0, depth - 1), -MATE_SCORE, -alpha, 0);
            if (score > bestScore) {
                bestScore = score;
                best = move;
            }
            alpha = Math.max(alpha, score);
        }
        return best;
    }

    public int evaluateForSideToMove() {
        int whiteScore = 0;
        for (int i = 0; i < 64; i++) {
            char piece = squares[i];
            if (piece != '\0') {
                int value = pieceValue(piece);
                int center = 7 - (Math.abs(3 - i % 8) + Math.abs(3 - i / 8));
                if (Character.toUpperCase(piece) == 'N' || Character.toUpperCase(piece) == 'B') {
                    value += center * 4;
                }
                whiteScore += Character.isUpperCase(piece) ? value : -value;
            }
        }
        return whiteToMove ? whiteScore : -whiteScore;
    }

    private int search(ChessEngine position, int depth, int alpha, int beta, int ply) {
        Result result = position.resultWithoutDrawChecks();
        if (result == Result.CHECKMATE) return -MATE_SCORE + ply;
        if (result == Result.STALEMATE || position.halfmoveClock >= 100
                || position.repetitions.getOrDefault(position.positionKey(), 0) >= 3
                || position.hasInsufficientMaterial()) return 0;
        if (depth == 0) return quiescence(position, alpha, beta, 0);
        List<Move> moves = position.legalMoves();
        orderMoves(moves);
        int best = -MATE_SCORE;
        for (Move move : moves) {
            ChessEngine next = position.copy();
            next.applyUnchecked(move);
            int score = -search(next, depth - 1, -beta, -alpha, ply + 1);
            best = Math.max(best, score);
            alpha = Math.max(alpha, score);
            if (alpha >= beta) break;
        }
        return best;
    }

    private int quiescence(ChessEngine position, int alpha, int beta, int depth) {
        int standPat = position.evaluateForSideToMove();
        if (standPat >= beta) return beta;
        if (standPat > alpha) alpha = standPat;
        if (depth >= 8) return alpha;
        List<Move> captures = new ArrayList<>();
        for (Move move : position.legalMoves()) {
            if (position.squares[move.to] != '\0'
                    || Character.toUpperCase(position.squares[move.from]) == 'P'
                    && move.to == position.enPassantSquare
                    || move.promotion != '\0') captures.add(move);
        }
        orderMoves(captures);
        for (Move move : captures) {
            ChessEngine next = position.copy();
            next.applyUnchecked(move);
            int score = -quiescence(next, -beta, -alpha, depth + 1);
            if (score >= beta) return beta;
            if (score > alpha) alpha = score;
        }
        return alpha;
    }

    private Result resultWithoutDrawChecks() {
        List<Move> moves = legalMoves();
        if (!moves.isEmpty()) return Result.PLAYING;
        return isInCheck(whiteToMove) ? Result.CHECKMATE : Result.STALEMATE;
    }

    private List<Move> pseudoLegalMoves() {
        List<Move> moves = new ArrayList<>();
        for (int from = 0; from < 64; from++) {
            char piece = squares[from];
            if (piece == '\0' || Character.isUpperCase(piece) != whiteToMove) continue;
            char type = Character.toUpperCase(piece);
            if (type == 'P') addPawnMoves(moves, from, whiteToMove);
            else if (type == 'N') addLeaperMoves(moves, from, new int[] {
                    -17, -15, -10, -6, 6, 10, 15, 17
            });
            else if (type == 'B') addSlidingMoves(moves, from, new int[] {-9, -7, 7, 9});
            else if (type == 'R') addSlidingMoves(moves, from, new int[] {-8, -1, 1, 8});
            else if (type == 'Q') addSlidingMoves(moves, from,
                    new int[] {-9, -8, -7, -1, 1, 7, 8, 9});
            else if (type == 'K') {
                addLeaperMoves(moves, from, new int[] {-9, -8, -7, -1, 1, 7, 8, 9});
                addCastlingMoves(moves, from, whiteToMove);
            }
        }
        return moves;
    }

    private void addPawnMoves(List<Move> moves, int from, boolean white) {
        int row = from / 8;
        int file = from % 8;
        int direction = white ? -8 : 8;
        int one = from + direction;
        if (inside(one) && squares[one] == '\0') {
            addPawnMove(moves, from, one, white);
            int startRow = white ? 6 : 1;
            int two = from + direction * 2;
            if (row == startRow && squares[two] == '\0') moves.add(new Move(from, two));
        }
        int[] captures = {direction - 1, direction + 1};
        for (int offset : captures) {
            int to = from + offset;
            if (!inside(to) || Math.abs(to % 8 - file) != 1) continue;
            if (squares[to] != '\0' && Character.isUpperCase(squares[to]) != white) {
                addPawnMove(moves, from, to, white);
            } else if (to == enPassantSquare) {
                moves.add(new Move(from, to));
            }
        }
    }

    private void addPawnMove(List<Move> moves, int from, int to, boolean white) {
        int promotionRow = white ? 0 : 7;
        if (to / 8 == promotionRow) {
            moves.add(new Move(from, to, 'Q'));
            moves.add(new Move(from, to, 'R'));
            moves.add(new Move(from, to, 'B'));
            moves.add(new Move(from, to, 'N'));
        } else {
            moves.add(new Move(from, to));
        }
    }

    private void addLeaperMoves(List<Move> moves, int from, int[] offsets) {
        int file = from % 8;
        int row = from / 8;
        char piece = squares[from];
        boolean white = Character.isUpperCase(piece);
        for (int offset : offsets) {
            int to = from + offset;
            if (!inside(to) || !validStep(from, to, offset)) continue;
            if (squares[to] == '\0' || Character.isUpperCase(squares[to]) != white) {
                moves.add(new Move(from, to));
            }
        }
    }

    private void addSlidingMoves(List<Move> moves, int from, int[] directions) {
        boolean white = Character.isUpperCase(squares[from]);
        for (int direction : directions) {
            int at = from;
            while (true) {
                int next = at + direction;
                if (!inside(next) || !validStep(at, next, direction)) break;
                if (squares[next] == '\0') {
                    moves.add(new Move(from, next));
                    at = next;
                } else {
                    if (Character.isUpperCase(squares[next]) != white) moves.add(new Move(from, next));
                    break;
                }
            }
        }
    }

    private void addCastlingMoves(List<Move> moves, int from, boolean white) {
        if (white && from == square("e1") && !isSquareAttacked(from, false)) {
            if ((castlingRights & WHITE_KING_SIDE) != 0
                    && squares[square("f1")] == '\0' && squares[square("g1")] == '\0'
                    && squares[square("h1")] == 'R'
                    && !isSquareAttacked(square("f1"), false)
                    && !isSquareAttacked(square("g1"), false)) {
                moves.add(new Move(from, square("g1")));
            }
            if ((castlingRights & WHITE_QUEEN_SIDE) != 0
                    && squares[square("d1")] == '\0' && squares[square("c1")] == '\0'
                    && squares[square("b1")] == '\0' && squares[square("a1")] == 'R'
                    && !isSquareAttacked(square("d1"), false)
                    && !isSquareAttacked(square("c1"), false)) {
                moves.add(new Move(from, square("c1")));
            }
        } else if (!white && from == square("e8") && !isSquareAttacked(from, true)) {
            if ((castlingRights & BLACK_KING_SIDE) != 0
                    && squares[square("f8")] == '\0' && squares[square("g8")] == '\0'
                    && squares[square("h8")] == 'r'
                    && !isSquareAttacked(square("f8"), true)
                    && !isSquareAttacked(square("g8"), true)) {
                moves.add(new Move(from, square("g8")));
            }
            if ((castlingRights & BLACK_QUEEN_SIDE) != 0
                    && squares[square("d8")] == '\0' && squares[square("c8")] == '\0'
                    && squares[square("b8")] == '\0' && squares[square("a8")] == 'r'
                    && !isSquareAttacked(square("d8"), true)
                    && !isSquareAttacked(square("c8"), true)) {
                moves.add(new Move(from, square("c8")));
            }
        }
    }

    private boolean isSquareAttacked(int target, boolean byWhite) {
        int targetRow = target / 8;
        int targetFile = target % 8;
        int pawnSourceRow = targetRow + (byWhite ? 1 : -1);
        for (int file : new int[] {targetFile - 1, targetFile + 1}) {
            if (pawnSourceRow >= 0 && pawnSourceRow < 8 && file >= 0 && file < 8) {
                char piece = squares[pawnSourceRow * 8 + file];
                if (piece == (byWhite ? 'P' : 'p')) return true;
            }
        }
        for (int offset : new int[] {-17, -15, -10, -6, 6, 10, 15, 17}) {
            int from = target + offset;
            if (inside(from) && validStep(target, from, offset)
                    && squares[from] == (byWhite ? 'N' : 'n')) return true;
        }
        for (int direction : new int[] {-9, -8, -7, -1, 1, 7, 8, 9}) {
            int at = target;
            while (true) {
                int next = at + direction;
                if (!inside(next) || !validStep(at, next, direction)) break;
                char piece = squares[next];
                if (piece != '\0') {
                    if (Character.isUpperCase(piece) == byWhite) {
                        char type = Character.toUpperCase(piece);
                        if (type == 'Q' || (Math.abs(direction) == 1 || Math.abs(direction) == 8)
                                && type == 'R' || (Math.abs(direction) == 7 || Math.abs(direction) == 9)
                                && type == 'B' || at == target && type == 'K') return true;
                    }
                    break;
                }
                at = next;
            }
        }
        return false;
    }

    private void applyUnchecked(Move move) {
        char moving = squares[move.from];
        char captured = squares[move.to];
        boolean white = Character.isUpperCase(moving);
        boolean isCapture = captured != '\0';
        int oldEnPassant = enPassantSquare;
        if (Character.toUpperCase(moving) == 'P' && move.to == oldEnPassant
                && move.from % 8 != move.to % 8 && captured == '\0') {
            int capturedSquare = move.to + (white ? 8 : -8);
            isCapture = true;
            squares[capturedSquare] = '\0';
        }
        squares[move.from] = '\0';
        squares[move.to] = move.promotion == '\0' ? moving
                : (white ? move.promotion : Character.toLowerCase(move.promotion));

        if (Character.toUpperCase(moving) == 'K' && Math.abs(move.to - move.from) == 2) {
            if (move.to > move.from) {
                squares[move.to - 1] = squares[move.to + 1];
                squares[move.to + 1] = '\0';
            } else {
                squares[move.to + 1] = squares[move.to - 2];
                squares[move.to - 2] = '\0';
            }
        }

        if (moving == 'K') castlingRights &= ~(WHITE_KING_SIDE | WHITE_QUEEN_SIDE);
        if (moving == 'k') castlingRights &= ~(BLACK_KING_SIDE | BLACK_QUEEN_SIDE);
        if (move.from == square("h1") || move.to == square("h1")) castlingRights &= ~WHITE_KING_SIDE;
        if (move.from == square("a1") || move.to == square("a1")) castlingRights &= ~WHITE_QUEEN_SIDE;
        if (move.from == square("h8") || move.to == square("h8")) castlingRights &= ~BLACK_KING_SIDE;
        if (move.from == square("a8") || move.to == square("a8")) castlingRights &= ~BLACK_QUEEN_SIDE;

        enPassantSquare = -1;
        if (Character.toUpperCase(moving) == 'P' && Math.abs(move.to - move.from) == 16) {
            enPassantSquare = (move.from + move.to) / 2;
        }
        halfmoveClock = Character.toUpperCase(moving) == 'P' || isCapture ? 0 : halfmoveClock + 1;
        if (!white) fullmoveNumber++;
        whiteToMove = !whiteToMove;
        String key = positionKey();
        repetitions.put(key, repetitions.getOrDefault(key, 0) + 1);
        repetitionHistory.add(key);
    }

    private boolean hasInsufficientMaterial() {
        int knights = 0;
        int bishops = 0;
        int bishopColor = -1;
        boolean sameColorBishops = true;
        int whiteMinors = 0;
        int blackMinors = 0;
        for (int i = 0; i < 64; i++) {
            char piece = squares[i];
            if (piece == '\0' || Character.toUpperCase(piece) == 'K') continue;
            char type = Character.toUpperCase(piece);
            if (type == 'P' || type == 'R' || type == 'Q') return false;
            if (type == 'N') {
                knights++;
                if (Character.isUpperCase(piece)) whiteMinors++;
                else blackMinors++;
            } else if (type == 'B') {
                bishops++;
                if (Character.isUpperCase(piece)) whiteMinors++;
                else blackMinors++;
                int color = (i / 8 + i % 8) % 2;
                if (bishopColor == -1) bishopColor = color;
                else if (bishopColor != color) sameColorBishops = false;
            }
        }
        if (knights + bishops <= 1) return true;
        if (knights == 0 && sameColorBishops) return true;
        return knights == 2 && bishops == 0
                && (whiteMinors == 2 && blackMinors == 0 || blackMinors == 2 && whiteMinors == 0);
    }

    private String positionKey() {
        String[] fields = toFen().split(" ");
        return fields[0] + " " + fields[1] + " " + fields[2] + " " + fields[3];
    }

    private void loadFen(String fen) {
        if (fen == null) throw new IllegalArgumentException("FEN cannot be empty");
        String[] parts = fen.trim().split("\\s+");
        if (parts.length < 4) throw new IllegalArgumentException("FEN must have at least four fields");
        String[] ranks = parts[0].split("/");
        if (ranks.length != 8) throw new IllegalArgumentException("FEN must have eight ranks");
        for (int rank = 0; rank < 8; rank++) {
            int file = 0;
            for (int i = 0; i < ranks[rank].length(); i++) {
                char symbol = ranks[rank].charAt(i);
                if (symbol >= '1' && symbol <= '8') file += symbol - '0';
                else if ("pnbrqkPNBRQK".indexOf(symbol) >= 0 && file < 8) {
                    squares[rank * 8 + file++] = symbol;
                } else {
                    throw new IllegalArgumentException("Invalid FEN piece placement");
                }
            }
            if (file != 8) throw new IllegalArgumentException("FEN rank must contain eight squares");
        }
        whiteToMove = "w".equals(parts[1]);
        if (!whiteToMove && !"b".equals(parts[1])) throw new IllegalArgumentException("Invalid FEN turn");
        castlingRights = 0;
        if (!"-".equals(parts[2])) {
            if (parts[2].contains("K")) castlingRights |= WHITE_KING_SIDE;
            if (parts[2].contains("Q")) castlingRights |= WHITE_QUEEN_SIDE;
            if (parts[2].contains("k")) castlingRights |= BLACK_KING_SIDE;
            if (parts[2].contains("q")) castlingRights |= BLACK_QUEEN_SIDE;
        }
        enPassantSquare = "-".equals(parts[3]) ? -1 : square(parts[3]);
        halfmoveClock = parts.length > 4 ? parseNonNegative(parts[4], "halfmove clock") : 0;
        fullmoveNumber = parts.length > 5 ? Math.max(1, parseNonNegative(parts[5], "move number")) : 1;
        repetitions.clear();
        repetitionHistory.clear();
        String key = positionKey();
        repetitions.put(key, 1);
        repetitionHistory.add(key);
    }

    private static int parseNonNegative(String value, String field) {
        try {
            int parsed = Integer.parseInt(value);
            if (parsed < 0) throw new NumberFormatException();
            return parsed;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid " + field, ex);
        }
    }

    private static int pieceValue(char piece) {
        switch (Character.toUpperCase(piece)) {
            case 'P': return 100;
            case 'N': return 320;
            case 'B': return 330;
            case 'R': return 500;
            case 'Q': return 900;
            default: return 0;
        }
    }

    private static void orderMoves(List<Move> moves) {
        moves.sort((left, right) -> Integer.compare(moveOrder(right), moveOrder(left)));
    }

    private static int moveOrder(Move move) {
        return (move.promotion == '\0' ? 0 : 10_000 + pieceValue(move.promotion))
                + (move.from == move.to ? 0 : 1);
    }

    private static boolean inside(int square) {
        return square >= 0 && square < 64;
    }

    private static boolean validStep(int from, int to, int offset) {
        int fileDifference = Math.abs(from % 8 - to % 8);
        if (Math.abs(offset) == 1) return fileDifference == 1;
        if (Math.abs(offset) == 7 || Math.abs(offset) == 9) return fileDifference == 1;
        if (Math.abs(offset) == 6 || Math.abs(offset) == 10) return fileDifference == 1 || fileDifference == 2;
        if (Math.abs(offset) == 15 || Math.abs(offset) == 17) return fileDifference == 1 || fileDifference == 2;
        return true;
    }

    private static void checkSquare(int square) {
        if (square < 0 || square >= 64) throw new IllegalArgumentException("Square out of range");
    }
}
