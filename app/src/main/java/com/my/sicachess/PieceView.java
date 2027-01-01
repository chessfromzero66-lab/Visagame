package com.my.sicachess;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** One chess square. The piece is drawn by Sica, because phone fonts show some pieces as emoji. */
public class PieceView extends View {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private char piece = '.';
    private String file = "";
    private String rank = "";
    private Grade grade;

    /** A small round mark in the corner, saying how good the move to this square was. */
    void badge(Grade grade) {
        this.grade = grade;
        invalidate();
    }

    PieceView(Context context) {
        super(context);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeJoin(Paint.Join.ROUND);
        // Some phones' dark mode repaints dark shapes light, which would make both sides look white.
        if (android.os.Build.VERSION.SDK_INT >= 29) setForceDarkAllowed(false);
    }

    void set(char piece, int background) {
        this.piece = piece;
        setBackgroundColor(background);
        setContentDescription(piece == '.' ? "empty" : (Chess.isWhite(piece) ? "white " : "black ") + piece);
        invalidate();
    }

    /** Shows the letter on the bottom row and the number on the left edge. */
    void label(int shown, int square) {
        String name = Chess.name(square);
        rank = shown % 8 == 0 ? name.substring(1) : "";
        file = shown / 8 == 7 ? name.substring(0, 1) : "";
        setContentDescription(name + " " + getContentDescription());
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawPiece(canvas);
        Paint words = new Paint(Paint.ANTI_ALIAS_FLAG);
        words.setColor(0xFF2B1D0E);
        words.setFakeBoldText(true);
        words.setTextSize(getHeight() * 0.24f);
        canvas.drawText(rank, getWidth() * 0.04f, getHeight() * 0.26f, words);
        canvas.drawText(file, getWidth() * 0.80f, getHeight() * 0.95f, words);
        if (grade == null) return;
        float r = getWidth() * 0.21f, x = getWidth() - r, y = r;
        words.setColor(grade.colour);
        canvas.drawCircle(x, y, r, words);
        words.setColor(0xFFFFFFFF);
        words.setTextAlign(Paint.Align.CENTER);
        words.setTextSize(r * 1.25f);
        canvas.drawText(grade.mark, x, y + r * 0.45f, words);
    }

    private void drawPiece(Canvas canvas) {
        paintPiece(canvas, piece, getWidth(), getHeight(), fill, edge);
    }

    /** Draws one piece in a box of this size: white pieces are white, black pieces are black. */
    static void paintPiece(Canvas canvas, char piece, float width, float height, Paint fill, Paint edge) {
        if (piece == '.' || piece == '\0') return;
        fill.setStyle(Paint.Style.FILL);
        edge.setStyle(Paint.Style.STROKE);
        boolean white = Character.isUpperCase(piece);
        // White pieces: white with a thick dark outline. Black pieces: solid black, no light edge.
        fill.setColor(white ? 0xFFFFFFFF : 0xFF000000);
        edge.setColor(0xFF000000);
        edge.setStrokeWidth(4f);
        canvas.save();
        canvas.scale(width / 100f, height / 100f);
        Path p = new Path();
        p.addRoundRect(24, 78, 76, 90, 4, 4, Path.Direction.CW);
        shape(canvas, p, fill, edge);
        p.reset();
        switch (Character.toLowerCase(piece)) {
            case 'p':
                poly(p, 34, 79, 43, 50, 57, 50, 66, 79);
                shape(canvas, p, fill, edge);
                circle(canvas, 50, 40, 14, fill, edge);
                break;
            case 'r':
                poly(p, 32, 79, 36, 40, 27, 40, 27, 18, 38, 18, 38, 27, 45, 27, 45, 18, 55, 18, 55, 27,
                        62, 27, 62, 18, 73, 18, 73, 40, 64, 40, 68, 79);
                shape(canvas, p, fill, edge);
                break;
            case 'n':
                poly(p, 33, 79, 40, 58, 52, 46, 34, 52, 22, 46, 26, 36, 44, 22, 48, 10, 55, 20, 69, 30,
                        72, 52, 68, 79);
                shape(canvas, p, fill, edge);
                fill.setColor(white ? 0xFF000000 : 0xFFFFFFFF);
                canvas.drawCircle(46, 31, 3.5f, fill);
                break;
            case 'b':
                p.addOval(34, 25, 66, 66, Path.Direction.CW);
                shape(canvas, p, fill, edge);
                p.reset();
                poly(p, 36, 79, 42, 62, 58, 62, 64, 79);
                shape(canvas, p, fill, edge);
                circle(canvas, 50, 18, 7, fill, edge);
                edge.setColor(white ? 0xFF000000 : 0xFFFFFFFF);
                canvas.drawLine(56, 33, 46, 49, edge);
                break;
            case 'q':
                poly(p, 31, 79, 19, 29, 36, 52, 34, 20, 46, 49, 50, 16, 54, 49, 66, 20, 64, 52, 81, 29, 69, 79);
                shape(canvas, p, fill, edge);
                for (int[] dot : new int[][]{{19, 26}, {34, 17}, {50, 13}, {66, 17}, {81, 26}}) {
                    circle(canvas, dot[0], dot[1], 5, fill, edge);
                }
                break;
            default:
                poly(p, 45, 30, 45, 20, 37, 20, 37, 12, 45, 12, 45, 4, 55, 4, 55, 12, 63, 12, 63, 20, 55, 20, 55, 30);
                shape(canvas, p, fill, edge);
                p.reset();
                poly(p, 33, 79, 22, 46, 32, 30, 50, 37, 68, 30, 78, 46, 67, 79);
                shape(canvas, p, fill, edge);
        }
        canvas.restore();
    }

    private static void poly(Path p, int... xy) {
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
        p.close();
    }

    private static void shape(Canvas canvas, Path p, Paint fill, Paint edge) {
        canvas.drawPath(p, fill);
        canvas.drawPath(p, edge);
    }

    private static void circle(Canvas canvas, float x, float y, float r, Paint fill, Paint edge) {
        canvas.drawCircle(x, y, r, fill);
        canvas.drawCircle(x, y, r, edge);
    }
}
