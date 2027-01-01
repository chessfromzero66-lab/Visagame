package com.my.sicachess;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Random;

/** Pallanguzhi, Snakes and Ladders, and Dots and Boxes. */
public class BoardGameActivity extends GameBase {
    static final String[] NAMES = {"Pallanguzhi (பல்லாங்குழி)", "Snakes and Ladders", "Dots and Boxes"};
    static final String[] RULES = {HowTo.PALLANGUZHI, HowTo.SNAKES, HowTo.DOTS};

    private final Random random = new Random();
    private int kind, turn;
    private BoardRules.Pallanguzhi seeds;
    private BoardRules.Dots dots;
    private int[] where;
    private String news = "";

    @Override String game() {
        kind = getIntent().getIntExtra("game", 0);
        return NAMES[kind];
    }
    @Override String rules() { return RULES[kind]; }
    @Override int min() { return 2; }
    @Override int max() { return kind == 0 ? 2 : 4; }

    @Override
    void start() {
        turn = 0;
        news = "";
        if (kind == 0) {
            seeds = new BoardRules.Pallanguzhi();
            pallanguzhi();
        } else if (kind == 1) {
            where = new int[names.size()];
            snakes();
        } else {
            dots = new BoardRules.Dots();
            dotsTurn();
        }
    }

    // ---- Pallanguzhi ----

    private void pallanguzhi() {
        if (seeds.over()) {
            results(seeds.store.clone(), "seeds");
            return;
        }
        screen(names.get(seeds.turn) + "'s turn");
        // The second player's row is on top, shown right to left, so seeds move round the board.
        say(names.get(1) + " · taken: " + seeds.store[1], 18);
        row(13, -1);
        row(0, 1);
        say(names.get(0) + " · taken: " + seeds.store[0], 18);
        if (isBot(seeds.turn)) {
            say("🤖 Thinking…", 14);
            later(() -> {
                seeds.play(seeds.best(random));
                pallanguzhi();
            });
        } else say("Tap one of your pits.", 14);
    }

    private void row(int from, int by) {
        LinearLayout line = new LinearLayout(this);
        for (int k = 0; k < 7; k++) {
            int pit = from + by * k;
            Button b = new Button(this);
            b.setText(String.valueOf(seeds.pits[pit]));
            b.setTextSize(18);
            b.setPadding(0, 0, 0, 0);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setEnabled(seeds.canPlay(pit) && !isBot(seeds.turn));
            b.setTextColor(0xffffffff);
            android.graphics.drawable.GradientDrawable round = new android.graphics.drawable.GradientDrawable();
            round.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            round.setColor(seeds.canPlay(pit) ? COLORS[seeds.turn] : 0xff5b4636);
            b.setBackground(round);
            b.setOnClickListener(v -> {
                seeds.play(pit);
                pallanguzhi();
            });
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, dp(52), 1);
            size.setMargins(dp(2), dp(6), dp(2), dp(6));
            line.addView(b, size);
        }
        page.addView(line);
    }

    // ---- Snakes and Ladders ----

    private void snakes() {
        screen(names.get(turn) + "'s turn");
        if (!news.isEmpty()) say(news, 16);
        page.addView(new SnakesBoard(this));
        for (int i = 0; i < names.size(); i++) {
            TextView t = say("● " + names.get(i) + ": " + (where[i] == 0 ? "start" : where[i]), 16);
            t.setTextColor(COLORS[i]);
        }
        Runnable rolled = () -> {
            int roll = 1 + random.nextInt(6);
            int before = where[turn];
            where[turn] = BoardRules.step(before, roll);
            news = names.get(turn) + " rolled " + roll;
            if (where[turn] == before) news += ". Needs the exact number.";
            else if (where[turn] > before + roll) news += ". Ladder up to " + where[turn] + "!";
            else if (where[turn] < before + roll) news += ". Snake! Down to " + where[turn] + ".";
            if (where[turn] == 100) {
                results(where.clone(), "(square)");
                return;
            }
            if (roll != 6) turn = (turn + 1) % names.size();
            else news += " A six: roll again.";
            snakes();
        };
        if (isBot(turn)) {
            say("🤖 Rolling…", 16);
            later(rolled);
        } else button("🎲 Roll the dice", COLORS[turn], rolled);
    }

    private final class SnakesBoard extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        SnakesBoard(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int w, int h) {
            int side = MeasureSpec.getSize(w);
            setMeasuredDimension(side, side);
        }

        private float x(int square) {
            int row = (square - 1) / 10, col = (square - 1) % 10;
            return ((row % 2 == 0 ? col : 9 - col) + 0.5f) * getWidth() / 10f;
        }

        private float y(int square) {
            return (9 - (square - 1) / 10 + 0.5f) * getWidth() / 10f;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float c = getWidth() / 10f;
            paint.setTextSize(c * 0.28f);
            paint.setTextAlign(Paint.Align.CENTER);
            for (int s = 1; s <= 100; s++) {
                paint.setColor((s + (s - 1) / 10) % 2 == 0 ? 0xfff3e7c9 : 0xffd9c394);
                canvas.drawRect(x(s) - c / 2, y(s) - c / 2, x(s) + c / 2, y(s) + c / 2, paint);
                paint.setColor(0xff3a2c14);
                canvas.drawText(String.valueOf(s), x(s), y(s) - c * 0.15f, paint);
            }
            paint.setStrokeWidth(c * 0.12f);
            for (int[] j : BoardRules.JUMPS) {
                paint.setColor(j[1] > j[0] ? 0xbb15803d : 0xbbb91c1c);
                canvas.drawLine(x(j[0]), y(j[0]), x(j[1]), y(j[1]), paint);
                // A round head marks where a snake or ladder begins.
                canvas.drawCircle(x(j[0]), y(j[0]), c * 0.16f, paint);
            }
            for (int i = 0; i < where.length; i++) {
                if (where[i] == 0) continue;
                paint.setColor(COLORS[i]);
                canvas.drawCircle(x(where[i]) + (i % 2 - 0.5f) * c * 0.35f,
                        y(where[i]) + (i / 2) * c * 0.3f, c * 0.18f, paint);
            }
        }
    }

    // ---- Dots and Boxes ----

    private int[] boxes() {
        int[] got = new int[names.size()];
        for (int[] row : dots.owner) for (int o : row) if (o > 0) got[o - 1]++;
        return got;
    }

    private void dotsTurn() {
        if (dots.full()) {
            results(boxes(), "boxes");
            return;
        }
        screen(names.get(turn) + "'s turn");
        int[] got = boxes();
        for (int i = 0; i < names.size(); i++) {
            TextView t = say("● " + names.get(i) + ": " + got[i], 16);
            t.setTextColor(COLORS[i]);
        }
        page.addView(new DotsBoard(this));
        if (isBot(turn)) {
            say("🤖 Thinking…", 14);
            later(() -> {
                int[] line = dots.best(random);
                if (dots.draw(line[0] == 1, line[1], line[2], turn) == 0) turn = (turn + 1) % names.size();
                dotsTurn();
            });
        } else say("Tap between two dots to draw a line.", 14);
    }

    private final class DotsBoard extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        DotsBoard(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int w, int h) {
            int side = MeasureSpec.getSize(w);
            setMeasuredDimension(side, side);
        }

        private float cell() {
            return getWidth() / (BoardRules.Dots.N + 0.6f);
        }

        private float at(int i) {
            return cell() * (i + 0.3f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int n = BoardRules.Dots.N;
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    if (dots.owner[r][c] == 0) continue;
                    paint.setColor(COLORS[dots.owner[r][c] - 1]);
                    canvas.drawRect(at(c), at(r), at(c + 1), at(r + 1), paint);
                }
            }
            paint.setColor(0xffffffff);
            paint.setStrokeWidth(dp(5));
            for (int r = 0; r <= n; r++) {
                for (int c = 0; c < n; c++) if (dots.across[r][c]) canvas.drawLine(at(c), at(r), at(c + 1), at(r), paint);
            }
            for (int r = 0; r < n; r++) {
                for (int c = 0; c <= n; c++) if (dots.down[r][c]) canvas.drawLine(at(c), at(r), at(c), at(r + 1), paint);
            }
            for (int r = 0; r <= n; r++) {
                for (int c = 0; c <= n; c++) canvas.drawCircle(at(c), at(r), dp(5), paint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() != MotionEvent.ACTION_UP || isBot(turn)) return true;
            int n = BoardRules.Dots.N;
            float gx = event.getX() / cell() - 0.3f, gy = event.getY() / cell() - 0.3f;
            // The nearest line: compare the distance to the closest row line and column line.
            boolean horizontal = Math.abs(gy - Math.round(gy)) < Math.abs(gx - Math.round(gx));
            int row = horizontal ? Math.round(gy) : (int) Math.floor(gy);
            int col = horizontal ? (int) Math.floor(gx) : Math.round(gx);
            if (row < 0 || col < 0 || row > (horizontal ? n : n - 1) || col > (horizontal ? n - 1 : n)) return true;
            int closed = dots.draw(horizontal, row, col, turn);
            if (closed < 0) return true;
            if (closed == 0) turn = (turn + 1) % names.size();
            dotsTurn();
            return true;
        }
    }
}
