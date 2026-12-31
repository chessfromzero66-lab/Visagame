package com.my.sicachess;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public final class ChessBoardView extends View {
    public interface SquareListener {
        void onSquareTapped(int square);
    }

    private static final int LIGHT = 0xffe6d9c5;
    private static final int DARK = 0xff536c73;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<ChessEngine.Move> legalMoves = new ArrayList<>();
    private ChessEngine engine = new ChessEngine();
    private SquareListener listener;
    private int selectedSquare = -1;
    private int lastFrom = -1;
    private int lastTo = -1;
    private boolean flipped;
    private int boardSize;

    public ChessBoardView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setContentDescription("Chess board");
        setFocusable(true);
    }

    public void setSquareListener(SquareListener listener) {
        this.listener = listener;
    }

    public void setPosition(ChessEngine engine, boolean flipped, int selectedSquare,
                            List<ChessEngine.Move> legalMoves, ChessEngine.Move lastMove) {
        this.engine = engine;
        this.flipped = flipped;
        this.selectedSquare = selectedSquare;
        this.legalMoves.clear();
        if (legalMoves != null) this.legalMoves.addAll(legalMoves);
        lastFrom = lastMove == null ? -1 : lastMove.from;
        lastTo = lastMove == null ? -1 : lastMove.to;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        boardSize = Math.min(width, height == 0 ? width : height);
        setMeasuredDimension(boardSize, boardSize);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (boardSize <= 0) return;
        float cell = boardSize / 8f;
        for (int row = 0; row < 8; row++) {
            for (int file = 0; file < 8; file++) {
                int square = squareAt(row, file);
                float left = file * cell;
                float top = row * cell;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor((row + file) % 2 == 0 ? LIGHT : DARK);
                canvas.drawRect(left, top, left + cell, top + cell, paint);

                if (square == lastFrom || square == lastTo) {
                    paint.setColor(0x665bd6a2);
                    canvas.drawRect(left, top, left + cell, top + cell, paint);
                }
                if (square == selectedSquare) {
                    paint.setColor(0x99ffd166);
                    canvas.drawRect(left, top, left + cell, top + cell, paint);
                }
                drawMoveHint(canvas, square, left, top, cell);
                drawPiece(canvas, engine.pieceAt(square), left, top, cell);
                drawCoordinate(canvas, row, file, left, top, cell);
            }
        }
        drawCheck(canvas, cell);
    }

    private void drawMoveHint(Canvas canvas, int square, float left, float top, float cell) {
        for (ChessEngine.Move move : legalMoves) {
            if (move.to != square) continue;
            boolean capture = engine.pieceAt(square) != '\0'
                    || Character.toUpperCase(engine.pieceAt(move.from)) == 'P'
                    && move.to % 8 != move.from % 8;
            paint.setStyle(capture ? Paint.Style.STROKE : Paint.Style.FILL);
            paint.setStrokeWidth(Math.max(3, cell * 0.06f));
            paint.setColor(0xaa111720);
            float radius = cell * (capture ? 0.39f : 0.12f);
            canvas.drawCircle(left + cell / 2f, top + cell / 2f, radius, paint);
            paint.setStyle(Paint.Style.FILL);
            return;
        }
    }

    private void drawPiece(Canvas canvas, char piece, float left, float top, float cell) {
        if (piece == '\0') return;
        String symbol = symbolFor(piece);
        paint.setTypeface(android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL));
        paint.setTextSize(cell * 0.78f);
        paint.setTextAlign(Paint.Align.CENTER);
        android.graphics.Paint.FontMetrics metrics = paint.getFontMetrics();
        float x = left + cell / 2f;
        float y = top + cell / 2f - (metrics.ascent + metrics.descent) / 2f;
        boolean whitePiece = Character.isUpperCase(piece);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(Math.max(2.2f, cell * 0.045f));
        paint.setColor(whitePiece ? 0xff182027 : 0xfff0eee7);
        canvas.drawText(symbol, x, y, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(whitePiece ? 0xfffffff4 : 0xff11151b);
        canvas.drawText(symbol, x, y, paint);
    }

    private void drawCoordinate(Canvas canvas, int row, int file, float left, float top, float cell) {
        if (file != 0 && row != 7) return;
        paint.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        paint.setTextSize(cell * 0.14f);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor((row + file) % 2 == 0 ? DARK : LIGHT);
        if (file == 0) {
            int rank = flipped ? row + 1 : 8 - row;
            canvas.drawText(String.valueOf(rank), left + cell * 0.06f,
                    top + cell * 0.17f, paint);
        }
        if (row == 7) {
            int shownFile = flipped ? 7 - file : file;
            canvas.drawText(String.valueOf((char) ('a' + shownFile)),
                    left + cell * 0.83f, top + cell * 0.95f, paint);
        }
    }

    private void drawCheck(Canvas canvas, float cell) {
        if (!engine.isInCheck(engine.isWhiteToMove())) return;
        char king = engine.isWhiteToMove() ? 'K' : 'k';
        for (int square = 0; square < 64; square++) {
            if (engine.pieceAt(square) == king) {
                int row = shownRow(square);
                int file = shownFile(square);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(3, cell * 0.055f));
                paint.setColor(0xffff5364);
                canvas.drawRect(file * cell + 2, row * cell + 2,
                        (file + 1) * cell - 2, (row + 1) * cell - 2, paint);
                paint.setStyle(Paint.Style.FILL);
                return;
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_UP || boardSize <= 0) return true;
        int file = Math.min(7, Math.max(0, (int) (event.getX() * 8 / boardSize)));
        int row = Math.min(7, Math.max(0, (int) (event.getY() * 8 / boardSize)));
        int square = squareAt(row, file);
        if (listener != null) listener.onSquareTapped(square);
        performClick();
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private int squareAt(int shownRow, int shownFile) {
        int row = flipped ? 7 - shownRow : shownRow;
        int file = flipped ? 7 - shownFile : shownFile;
        return row * 8 + file;
    }

    private int shownRow(int square) {
        return flipped ? 7 - square / 8 : square / 8;
    }

    private int shownFile(int square) {
        return flipped ? 7 - square % 8 : square % 8;
    }

    private static String symbolFor(char piece) {
        switch (piece) {
            case 'K': return "\u2654";
            case 'Q': return "\u2655";
            case 'R': return "\u2656";
            case 'B': return "\u2657";
            case 'N': return "\u2658";
            case 'P': return "\u2659";
            case 'k': return "\u265A";
            case 'q': return "\u265B";
            case 'r': return "\u265C";
            case 'b': return "\u265D";
            case 'n': return "\u265E";
            case 'p': return "\u265F";
            default: return "";
        }
    }
}
