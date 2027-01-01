package com.my.sicachess;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Play chess against Sica's own bots, with a coach that comments on your moves. White moves first. */
public class ChessActivity extends ThemedActivity {
    private static final String[] BOTS = {"Beginner", "Easy", "Medium", "Strong", "Champion"};
    private static final int[] DEPTH = {1, 2, 3, 4, 7};
    private static final int[] NOISE = {250, 120, 40, 10, 0};
    private static final long[] MILLIS = {500, 1000, 2000, 3000, 6000};

    private static final String[][] LESSONS = {
            {"Opening", "1. Put a pawn in the centre.\n2. Bring out knights and bishops.\n3. Castle early.\n"
                    + "4. Do not move the same piece twice without a reason.\n5. Do not bring the queen out early."},
            {"Before every move", "Ask three questions: What does the other side threaten? "
                    + "Are any of my pieces undefended? Do I have a check or a capture?"},
            {"Tactics", "Fork: one piece attacks two. Pin: a piece cannot move because a bigger one is behind it. "
                    + "Skewer: the bigger piece is in front and must move. Practise these every day."},
            {"Endgame", "Bring your king to the centre. Push passed pawns. Put rooks behind passed pawns."},
            {"Learn from Magnus Carlsen", "Magnus Carlsen is a world champion known for these habits:\n"
                    + "1. He keeps playing in equal positions and waits for a small mistake.\n"
                    + "2. His endgames are very strong, so study endgames.\n"
                    + "3. He plays many different openings, so understand ideas, not only moves.\n"
                    + "Look up his games and guess his next move before you see it."},
            {"Fair play", "Use this coach for practice. Do not use any help in a game against a real person."}};

    private Chess game = new Chess();
    private final List<Chess> positions = new ArrayList<>();
    private final List<Chess.Move> played = new ArrayList<>();
    private final PieceView[] squares = new PieceView[64];
    /** Against the computer: whether you play black. With two players: whether the board is turned. */
    private boolean black;
    private TextView talk;
    private TextView record;
    private int bot = 1;
    private boolean friends;
    private Button colour;
    /** A game against the computer with the best move shown first and every move graded. */
    private boolean coach;
    private Chess.Move suggested;
    private Grade grade;
    private int gradeSquare = -1;
    private static final String[] KINDS = {"Play the computer", "Play with a friend (offline, one phone)",
            "Coach game (shows best move)", "Play with a friend on two phones"};
    private static final int[] BOT_RATING = {600, 900, 1200, 1500, 1800};
    private int chosen = -1;
    private boolean thinking;
    private boolean closed;
    private int round;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        bot = store().getInt("bot", 1);
        friends = store().getBoolean("friends", false);
        coach = !friends && store().getBoolean("coach", false);
        black = store().getBoolean("black", false);
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding((int) (8 * dp), (int) (8 * dp), (int) (8 * dp), (int) (8 * dp));

        Button mode = button(page, "");

        Button onePhone = button(page, "Play with a friend: this phone");
        Button twoPhones = button(page, "Play with a friend: two phones");

        button(page, "Sica online: play other players").setOnClickListener(v ->
                startActivity(new android.content.Intent(this, OnlineChessActivity.class)));

        talk = new TextView(this);
        talk.setTextSize(17);
        talk.setTextColor(getColor(R.color.text));
        talk.setPadding(0, 0, 0, (int) (8 * dp));
        page.addView(talk);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(8);
        int side = (getResources().getDisplayMetrics().widthPixels - (int) (16 * dp)) / 8;
        for (int i = 0; i < 64; i++) {
            PieceView square = new PieceView(this);
            int at = i;
            square.setOnClickListener(v -> tap(black ? 63 - at : at));
            squares[i] = square;
            grid.addView(square, new GridLayout.LayoutParams(
                    new android.view.ViewGroup.LayoutParams(side, side)));
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) grid.setForceDarkAllowed(false);
        page.addView(grid);

        record = new TextView(this);
        record.setTextSize(15);
        record.setTextColor(getColor(R.color.muted));
        record.setTextIsSelectable(true);
        record.setPadding(0, (int) (8 * dp), 0, 0);
        page.addView(record);

        Button level = button(page, "Bot: " + BOTS[bot]);
        level.setVisibility(friends ? View.GONE : View.VISIBLE);
        mode.setText("Game: " + kind());
        mode.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Choose a game")
                .setItems(KINDS, (d, which) -> {
                    if (which == 3) {
                        startActivity(new android.content.Intent(this, NetworkChessActivity.class));
                        return;
                    }
                    // A game that changes its kind part way does not count for ratings.
                    unrated();
                    friends = which == 1;
                    coach = which == 2;
                    store().edit().putBoolean("friends", friends).putBoolean("coach", coach).apply();
                    mode.setText("Game: " + kind());
                    level.setVisibility(friends ? View.GONE : View.VISIBLE);
                    if (friends) askPlayers();
                    else chooseColour();
                })
                .show());
        onePhone.setOnClickListener(v -> pickKind("Friend on this phone", secret -> {
            if (secret) {
                startActivity(new android.content.Intent(this, SecretQueenActivity.class).putExtra("friend", true));
                return;
            }
            unrated();
            friends = true;
            coach = false;
            suggested = null;
            grade = null;
            store().edit().putBoolean("friends", true).putBoolean("coach", false).apply();
            mode.setText("Game: " + kind());
            level.setVisibility(View.GONE);
            label(colour);
            askPlayers();
        }));
        twoPhones.setOnClickListener(v -> pickKind("Friend on two phones", secret -> startActivity(
                new android.content.Intent(this, NetworkChessActivity.class).putExtra("secret", secret))));
        level.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Choose a bot")
                .setItems(BOTS, (d, which) -> {
                    if (which != bot && !played.isEmpty()) unrated();
                    bot = which;
                    store().edit().putInt("bot", bot).apply();
                    level.setText("Bot: " + BOTS[bot]);
                })
                .show());
        colour = button(page, "");
        label(colour);
        colour.setOnClickListener(v -> {
            if (!friends) {
                chooseColour();
                return;
            }
            // Two players only turn the board.
            black = !black;
            store().edit().putBoolean("black", black).apply();
            show();
        });
        button(page, "Review game").setOnClickListener(v -> review());
        button(page, "Hint").setOnClickListener(v -> hint());
        button(page, "Undo").setOnClickListener(v -> takeBack());
        button(page, "New game").setOnClickListener(v -> {
            if (friends) askPlayers();
            else chooseColour();
        });
        button(page, "Resign").setOnClickListener(v -> resign());
        button(page, "Leaderboard (Elo)").setOnClickListener(v -> Ratings.board(this));
        button(page, "Trainer lessons").setOnClickListener(v -> lessons());
        button(page, "Chess puzzles").setOnClickListener(v ->
                startActivity(new android.content.Intent(this, PuzzleActivity.class)));
        button(page, "Secret Queen chess against Sica").setOnClickListener(v ->
                startActivity(new android.content.Intent(this, SecretQueenActivity.class)));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);

        // The game is kept on the phone, so it can be continued later.
        for (String text : store().getString("moves", "").split(" ")) {
            replay();
            Chess.Move m = game.find(text);
            if (m == null) break;
            played.add(m);
        }
        replay();
        talk.setText(played.isEmpty() ? "Works without internet. Tap a piece, then tap where it goes."
                : "Your saved game. " + turn());
        show();
        // Sica was closed while the computer was thinking.
        if (!friends && played.isEmpty() && state == null) chooseColour();
        else if (computersTurn()) answer("");
        else suggest("");
    }

    /** Starts a new game against the computer with the colour you pick. */
    private void chooseColour() {
        new AlertDialog.Builder(this)
                .setTitle("New game: which colour do you play?")
                .setItems(new String[]{"White (you move first)", "Black", "Random"}, (d, which) -> {
                    black = which == 2 ? new Random().nextBoolean() : which == 1;
                    store().edit().putBoolean("black", black).apply();
                    label(colour);
                    restart();
                })
                .setOnCancelListener(d -> {
                    if (computersTurn() && !thinking) answer("");
                })
                .show();
    }

    private void pickKind(String title, java.util.function.Consumer<Boolean> then) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(new String[]{"Normal chess", "Secret Queen chess"}, (d, which) -> then.accept(which == 1))
                .show();
    }

    private String kind() {
        return KINDS[friends ? 1 : coach ? 2 : 0];
    }

    private void label(Button colour) {
        String text = friends ? "Turn the board" : black ? "You play: Black" : "You play: White";
        if (!text.contentEquals(colour.getText())) colour.setText(text);
    }

    private boolean computersTurn() {
        return !friends && game.white == black && Chess.outcome(positions).isEmpty();
    }

    /** Looks at every move again and lists the ones that went wrong. */
    private void review() {
        if (played.isEmpty()) {
            say("Play some moves first.");
            return;
        }
        List<Chess.Move> moves = new ArrayList<>(played);
        boolean both = friends, iAmBlack = black;
        String end = Chess.outcome(positions);
        Toast.makeText(this, "Reviewing the game...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String text = Chess.report(moves, both || !iAmBlack, 3);
            if (both) text += "\n\n" + Chess.report(moves, false, 3);
            String report = (end.isEmpty() ? "" : end + "\n\n") + text;
            runOnUiThread(() -> {
                if (closed || isFinishing()) return;
                new AlertDialog.Builder(this)
                        .setTitle("Game review")
                        .setMessage(report)
                        .setPositiveButton("OK", null)
                        .show();
            });
        }).start();
    }

    @Override
    protected void onDestroy() {
        closed = true;
        super.onDestroy();
    }

    private android.content.SharedPreferences store() {
        return getSharedPreferences("chess", MODE_PRIVATE);
    }

    private Button button(LinearLayout page, String text) {
        Button b = new Button(this, null, 0, R.style.SicaButton);
        b.setText(text);
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, -2);
        place.topMargin = (int) (6 * getResources().getDisplayMetrics().density);
        page.addView(b, place);
        return b;
    }

    private void say(String text) {
        talk.setText(text);
    }

    private String turn() {
        String end = Chess.outcome(positions);
        if (!end.isEmpty()) {
            if (friends && end.startsWith("Checkmate")) {
                boolean whiteWon = end.contains("White wins");
                end += " Winner: " + store().getString(whiteWon ? "white" : "black", whiteWon ? "White" : "Black")
                        + ". Out: " + store().getString(whiteWon ? "black" : "white", whiteWon ? "Black" : "White") + ".";
            }
            return end;
        }
        return (game.white ? "White to move." : "Black to move.") + (game.inCheck(game.white) ? " Check!" : "");
    }

    /** Works out every position from the list of moves. */
    private void replay() {
        positions.clear();
        game = new Chess();
        positions.add(game);
        for (Chess.Move m : played) {
            game = game.after(m);
            positions.add(game);
        }
    }

    private void changed() {
        replay();
        StringBuilder all = new StringBuilder();
        for (Chess.Move m : played) all.append(m).append(' ');
        store().edit().putString("moves", all.toString().trim()).apply();
        show();
        String end = Chess.outcome(positions);
        if (!end.isEmpty()) rate(Elo.whiteScore(end));
    }

    private void unrated() {
        store().edit().putBoolean("unrated", true).apply();
    }

    /** Counts a finished game once. Coach games and games with help do not count. */
    private void rate(double white) {
        if (coach || store().getBoolean("unrated", false)) return;
        String change;
        if (friends) {
            String one = store().getString("white", ""), two = store().getString("black", "");
            if (one.isEmpty() || two.isEmpty()) return;
            change = Ratings.game(this, one, Ratings.rating(this, one), two, Ratings.rating(this, two), white);
        } else {
            change = Ratings.against(this, Ratings.myName(this), BOT_RATING[bot], black ? 1 - white : white);
        }
        unrated();
        Toast.makeText(this, "Elo rating\n" + change, Toast.LENGTH_LONG).show();
    }

    private void resign() {
        if (played.isEmpty() || !Chess.outcome(positions).isEmpty()) return;
        boolean white = friends ? game.white : !black;
        new AlertDialog.Builder(this)
                .setTitle((white ? "White" : "Black") + " resigns?")
                .setPositiveButton("Resign", (d, w) -> {
                    rate(white ? 0 : 1);
                    restart();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Players of the last game keep their names without being asked again. */
    private void claimName(String name, java.util.function.Consumer<String> then) {
        if (name.equals(store().getString("white", "")) || name.equals(store().getString("black", ""))
                || name.equals(Ratings.myName(this))) {
            then.accept(name);
        } else {
            Ratings.claim(this, name, then);
        }
    }

    /** Names for a game between two people on this phone. */
    private void askPlayers() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        android.widget.EditText one = new android.widget.EditText(this);
        one.setHint("White player's name");
        one.setText(store().getString("white", Ratings.myName(this)));
        android.widget.EditText two = new android.widget.EditText(this);
        two.setHint("Black player's name");
        two.setText(store().getString("black", "Friend"));
        box.addView(one);
        box.addView(two);
        new AlertDialog.Builder(this)
                .setTitle("Who is playing?")
                .setView(box)
                .setPositiveButton("Start", (d, w) -> {
                    String white = Ratings.clean(one.getText().toString(), "White");
                    String second = Ratings.clean(two.getText().toString(), "Black");
                    String other = Ratings.free(java.util.Collections.singletonList(white), second);
                    claimName(white, first -> claimName(other, next -> {
                        String last = Ratings.free(java.util.Collections.singletonList(first), next);
                        store().edit().putString("white", first).putString("black", last).apply();
                        restart();
                    }));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void restart() {
        store().edit().putBoolean("unrated", false).apply();
        round++;
        suggested = null;
        grade = null;
        thinking = false;
        chosen = -1;
        played.clear();
        changed();
        say(friends ? "New game. White moves first." : black ? "New game. You are black." : "New game. You are white.");
        if (computersTurn()) answer("");
    }

    private void tap(int at) {
        if (thinking || !Chess.outcome(positions).isEmpty() || computersTurn()) return;
        char piece = game.board[at];
        if (piece != '.' && Chess.isWhite(piece) == game.white) {
            chosen = chosen == at ? -1 : at;
            show();
            return;
        }
        if (chosen < 0) return;
        List<Chess.Move> choices = new ArrayList<>();
        for (Chess.Move m : game.moves()) {
            if (m.from == chosen && m.to == at) choices.add(m);
        }
        if (choices.size() == 1) play(choices.get(0));
        else if (!choices.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Change the pawn to")
                    .setItems(new String[]{"Queen", "Rook", "Bishop", "Knight"},
                            (d, which) -> play(choices.get(which)))
                    .show();
        }
    }

    private void play(Chess.Move mine) {
        chosen = -1;
        Chess before = game;
        List<Chess.Move> earlier = new ArrayList<>(played);
        Chess.Move shown = suggested;
        suggested = null;
        grade = null;
        played.add(mine);
        changed();
        if (friends) {
            talk.setText(turn());
            if (!Chess.outcome(positions).isEmpty()) review();
            return;
        }
        if (!coach) {
            answer("");
            return;
        }
        thinking = true;
        talk.setText("Checking your move...");
        int current = ++round;
        new Thread(() -> {
            Grade result = Grade.of(before, earlier, mine, shown, 3);
            runOnUiThread(() -> {
                if (closed || current != round) return;
                thinking = false;
                grade = result;
                gradeSquare = mine.to;
                show();
                answer("Your move " + mine + ": " + result.mark + " " + result.words + ".\n");
            });
        }).start();
    }

    /** In a coach game, finds the best move and lights it up before you play. */
    private void suggest(String before) {
        if (!coach || friends || computersTurn() || !Chess.outcome(positions).isEmpty()) return;
        Chess now = game;
        int current = round;
        talk.setText(before + "Looking for your best move...");
        new Thread(() -> {
            Chess.Move m = now.seen(now.white).best(5, 2500, 0, new Random());
            runOnUiThread(() -> {
                if (closed || current != round || now != game || m == null) return;
                suggested = m;
                talk.setText(before + "Best move: " + Chess.name(m.from) + " to " + Chess.name(m.to) + " (blue).");
                show();
            });
        }).start();
    }

    /** The computer's turn, after the coach's comment on your move. */
    private void answer(String comment) {
        if (!computersTurn() && Chess.outcome(positions).isEmpty()) {
            suggest(comment);
            return;
        }
        if (!Chess.outcome(positions).isEmpty()) {
            say(comment + " " + turn());
            review();
            return;
        }
        thinking = true;
        talk.setText("Thinking...");
        Chess now = game;
        int level = bot, current = ++round;
        new Thread(() -> {
            Chess.Move reply = now.best(DEPTH[level], MILLIS[level], NOISE[level], new Random());
            runOnUiThread(() -> {
                if (closed || current != round || reply == null) return;
                thinking = false;
                played.add(reply);
                // The mark goes away if the computer takes the piece it was on.
                if (reply.to == gradeSquare) grade = null;
                changed();
                String end = Chess.outcome(positions);
                say(comment + " I play " + reply + "."
                        + (!end.isEmpty() ? " " + end : game.inCheck(game.white) ? " Check!" : ""));
                if (!end.isEmpty()) review();
                else suggest(talk.getText() + "\n");
            });
        }).start();
    }

    private void hint() {
        if (thinking || !Chess.outcome(positions).isEmpty()) return;
        unrated();
        Chess now = game;
        int current = round;
        talk.setText("Looking...");
        new Thread(() -> {
            Chess.Move m = now.seen(now.white).best(5, 3000, 0, new Random());
            runOnUiThread(() -> {
                if (closed || current != round || m == null || now != game) return;
                chosen = m.from;
                say("Try " + m + ".");
                show();
            });
        }).start();
    }

    private void takeBack() {
        if (played.isEmpty()) return;
        // Taking moves back against the computer makes it a practice game.
        if (!friends) unrated();
        round++;
        thinking = false;
        chosen = -1;
        suggested = null;
        grade = null;
        played.remove(played.size() - 1);
        // Against the computer, go back to your own turn.
        // White is to move after an even number of moves.
        if (!friends && !played.isEmpty() && (played.size() % 2 == 1) != black) played.remove(played.size() - 1);
        changed();
        say("Move taken back. " + turn());
        if (computersTurn()) answer("");
        else suggest("");
    }

    private void lessons() {
        String[] titles = new String[LESSONS.length];
        for (int i = 0; i < titles.length; i++) titles[i] = LESSONS[i][0];
        new AlertDialog.Builder(this)
                .setTitle("Trainer lessons")
                .setItems(titles, (d, which) -> new AlertDialog.Builder(this)
                        .setTitle(LESSONS[which][0])
                        .setMessage(LESSONS[which][1])
                        .setPositiveButton("OK", null)
                        .show())
                .show();
    }

    private void show() {
        if (colour != null) label(colour);
        Chess.Move last = played.isEmpty() ? null : played.get(played.size() - 1);
        StringBuilder moves = new StringBuilder();
        for (int i = 0; i < played.size(); i++) {
            if (i % 2 == 0) moves.append(i / 2 + 1).append(". ");
            moves.append(played.get(i)).append(i % 2 == 0 ? "  " : "\n");
        }
        record.setText(moves.toString().trim());
        for (int shown = 0; shown < 64; shown++) {
            int i = black ? 63 - shown : shown;
            boolean light = (i / 8 + i % 8) % 2 == 0;
            int colour = light ? 0xFFE8D7B0 : 0xFF9C7A50;
            if (last != null && (i == last.from || i == last.to)) colour = light ? 0xFFF2E17A : 0xFFC9B44A;
            if (suggested != null && (i == suggested.from || i == suggested.to)) colour = 0xFF5AA9E6;
            if (i == chosen) colour = 0xFF6FB36F;
            squares[shown].set(game.board[i], colour);
            squares[shown].label(shown, i);
            squares[shown].badge(grade != null && i == gradeSquare ? grade : null);
        }
    }
}
