package com.my.sicachess;

import android.app.Activity;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The page shared by the puzzle and Secret Queen screens: a line of words, a board and buttons. */
final class Boards {
    final TextView talk;
    final TextView record;
    final PieceView[] squares = new PieceView[64];
    private final LinearLayout page;
    private final Activity screen;

    Boards(Activity screen, java.util.function.IntConsumer tapped) {
        this.screen = screen;
        float dp = screen.getResources().getDisplayMetrics().density;
        page = new LinearLayout(screen);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding((int) (8 * dp), (int) (8 * dp), (int) (8 * dp), (int) (8 * dp));
        talk = new TextView(screen);
        talk.setTextSize(17);
        talk.setTextColor(screen.getColor(R.color.text));
        talk.setPadding(0, 0, 0, (int) (8 * dp));
        page.addView(talk);
        GridLayout grid = new GridLayout(screen);
        grid.setColumnCount(8);
        int side = (screen.getResources().getDisplayMetrics().widthPixels - (int) (16 * dp)) / 8;
        for (int i = 0; i < 64; i++) {
            PieceView square = new PieceView(screen);
            int shown = i;
            square.setOnClickListener(v -> tapped.accept(shown));
            squares[i] = square;
            grid.addView(square, new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(side, side)));
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) grid.setForceDarkAllowed(false);
        page.addView(grid);
        record = new TextView(screen);
        record.setTextSize(15);
        record.setTextColor(screen.getColor(R.color.muted));
        record.setTextIsSelectable(true);
        record.setPadding(0, (int) (8 * dp), 0, 0);
        page.addView(record);
        ScrollView scroll = new ScrollView(screen);
        scroll.addView(page);
        screen.setContentView(scroll);
    }

    Button button(String text, Runnable tap) {
        Button b = new Button(screen, null, 0, R.style.SicaButton);
        b.setText(text);
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.topMargin = (int) (6 * screen.getResources().getDisplayMetrics().density);
        page.addView(b, place);
        b.setOnClickListener(v -> tap.run());
        return b;
    }

    /** Draws a position. With black true, black is at the bottom. */
    void draw(Chess game, boolean black, int chosen, Chess.Move last) {
        for (int shown = 0; shown < 64; shown++) {
            int i = black ? 63 - shown : shown;
            boolean light = (i / 8 + i % 8) % 2 == 0;
            int colour = light ? 0xFFE8D7B0 : 0xFF9C7A50;
            if (last != null && (i == last.from || i == last.to)) colour = light ? 0xFFF2E17A : 0xFFC9B44A;
            if (i == chosen) colour = 0xFF6FB36F;
            squares[shown].set(game.board[i], colour);
            squares[shown].label(shown, i);
        }
    }
}
