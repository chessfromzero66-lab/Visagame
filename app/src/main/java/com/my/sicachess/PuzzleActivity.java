package com.my.sicachess;

import android.os.Bundle;

/** Checkmate puzzles, solved on the phone without internet. Any correct solution is accepted. */
public class PuzzleActivity extends ThemedActivity {
    private Boards view;
    private Chess game;
    private int number;
    private int left;
    private int chosen = -1;
    private int round;
    private boolean busy;
    private boolean solved;
    private Chess.Move last;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        view = new Boards(this, this::tap);
        view.button("Hint", this::hint);
        view.button("Try again", () -> load(number));
        view.button("Next puzzle", () -> load(number + 1));
        view.button("Previous puzzle", () -> load(number - 1));
        load(getSharedPreferences("chess", MODE_PRIVATE).getInt("puzzle", 0));
    }

    private void load(int which) {
        number = Math.floorMod(which, Puzzles.ALL.length);
        getSharedPreferences("chess", MODE_PRIVATE).edit().putInt("puzzle", number).apply();
        String[] puzzle = Puzzles.ALL[number];
        game = new Chess(puzzle[1]);
        left = Integer.parseInt(puzzle[0]);
        chosen = -1;
        last = null;
        busy = false;
        solved = false;
        round++;
        view.talk.setText("Puzzle " + (number + 1) + " of " + Puzzles.ALL.length
                + ". White to move. Checkmate in " + left + ".");
        view.draw(game, false, chosen, last);
    }

    private void tap(int at) {
        if (busy || solved) return;
        char piece = game.board[at];
        if (piece != '.' && Chess.isWhite(piece)) {
            chosen = chosen == at ? -1 : at;
            view.draw(game, false, chosen, last);
            return;
        }
        Chess.Move found = null;
        for (Chess.Move m : game.moves()) {
            if (m.from != chosen || m.to != at) continue;
            // For a pawn reaching the end, take whichever new piece solves the puzzle.
            if (found == null || game.mates(m, left)) {
                found = m;
                if (game.mates(m, left)) break;
            }
        }
        if (found == null) return;
        chosen = -1;
        if (!game.mates(found, left)) {
            view.talk.setText("Not that one. Look for checks first, and try again.");
            view.draw(game, false, chosen, last);
            return;
        }
        game = game.after(found);
        last = found;
        left--;
        view.draw(game, false, chosen, last);
        if (game.moves().isEmpty()) {
            solved = true;
            view.talk.setText("Checkmate. Well done!");
            return;
        }
        busy = true;
        view.talk.setText("Good move. Now finish it.");
        int current = round;
        view.talk.postDelayed(() -> {
            if (current != round) return;
            Chess.Move reply = game.best(2, 500, 0, new java.util.Random());
            game = game.after(reply);
            last = reply;
            busy = false;
            view.draw(game, false, chosen, last);
        }, 600);
    }

    private void hint() {
        if (busy || solved) return;
        Chess.Move m = game.mating(left);
        if (m == null) return;
        chosen = m.from;
        view.talk.setText("Move the piece on " + Chess.name(m.from) + ".");
        view.draw(game, false, chosen, last);
    }
}
