package com.my.sicachess;

import android.app.AlertDialog;
import android.os.Bundle;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Chess where each side secretly makes one pawn a queen. It moves like a pawn until you choose
 * to move it like a queen. The computer is never told which of your pawns it is.
 */
public class SecretQueenActivity extends ThemedActivity {
    private Boards view;
    private Chess game = new Chess();
    private final List<Chess> positions = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private Chess.Move last;
    private boolean black;
    private boolean picking;
    private boolean thinking;
    private boolean over;
    private boolean closed;
    private int chosen = -1;
    private int round;
    private String promise = "";
    private String code = "";
    /** Two people sharing this phone, in place of a game against Sica. */
    private boolean friend;
    private boolean asQueen;
    private android.widget.Button queenButton;
    private final int[] chosenPawn = {-1, -1};
    private int picker;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        view = new Boards(this, shown -> tap(black ? 63 - shown : shown));
        friend = getIntent().getBooleanExtra("friend", false);
        if (friend) {
            queenButton = view.button("", () -> {
                asQueen = !asQueen;
                queenLabel();
            });
            queenLabel();
            view.button("Show my secret queen", this::peek);
        }
        view.button("New game", this::newGame);
        view.button("Rules", this::rules);
        newGame();
        if (friend) Winners.askChessNames(this, true, true, null);
    }

    @Override
    protected void onDestroy() {
        closed = true;
        super.onDestroy();
    }

    private void rules() {
        new AlertDialog.Builder(this)
                .setTitle("Secret Queen rules")
                .setMessage("Each side secretly picks one pawn. It can move like a pawn and stay hidden, "
                        + "or move like a queen and be revealed. It is also revealed if it gives check, "
                        + "or if the other side tries a move that it makes illegal. If it is captured while "
                        + "hidden, you are told at the end.\n\nThe lock code proves Sica did not change "
                        + "its pawn during the game.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void queenLabel() {
        if (queenButton != null) queenButton.setText(asQueen ? "Next move: as a QUEEN" : "Next move: as a pawn");
    }

    /** Only the player whose turn it is should look. */
    private void peek() {
        if (picking || over) return;
        String who = game.white ? "White" : "Black";
        int side = game.white ? 0 : 1;
        new AlertDialog.Builder(this)
                .setTitle("Only " + who + " should look")
                .setPositiveButton("Show", (d, w) -> tell(game.secret[side] >= 0
                        ? "Your secret queen is on " + Chess.name(game.secret[side]) + "."
                        : "Your queen pawn is not hidden any more."))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void tell(String words) {
        new AlertDialog.Builder(this).setMessage(words).setCancelable(false)
                .setPositiveButton("OK", null).show();
    }

    private void newGame() {
        round++;
        if (friend) {
            startFriends();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Which colour do you play?")
                .setItems(new String[]{"White (you move first)", "Black", "Random"}, (d, which) -> {
                    black = which == 2 ? new Random().nextBoolean() : which == 1;
                    start();
                })
                .show();
    }

    private void startFriends() {
        game = new Chess();
        positions.clear();
        history.clear();
        last = null;
        chosen = -1;
        over = false;
        asQueen = false;
        queenLabel();
        picking = true;
        picker = 0;
        black = false;
        say("White chooses first.");
        show();
        tell("Give the phone to White. Black, look away. White, tap the pawn that will be your secret queen.");
    }

    /** Each player taps a pawn while the other looks away. Nothing on the board changes. */
    private void pickFriend(int at) {
        if (game.board[at] != (picker == 0 ? 'P' : 'p')) return;
        chosenPawn[picker] = at;
        if (picker == 0) {
            picker = 1;
            say("Black chooses now.");
            tell("White's choice is locked. Give the phone to Black. White, look away. Black, tap your pawn.");
            return;
        }
        game.secret[0] = chosenPawn[0];
        game.secret[1] = chosenPawn[1];
        picking = false;
        positions.add(game);
        say("Both secrets are locked. White moves first.");
        show();
    }

    private void start() {
        game = new Chess();
        positions.clear();
        history.clear();
        last = null;
        chosen = -1;
        thinking = false;
        over = false;
        picking = true;
        // Sica chooses first and shows a code made from its choice.
        SecureRandom random = new SecureRandom();
        int square = (black ? 48 : 8) + random.nextInt(8);
        game.secret[black ? 0 : 1] = square;
        promise = Chess.name(square) + "-" + Long.toHexString(random.nextLong());
        code = sha256(promise);
        say("I picked my secret pawn. Now tap one of your pawns to be your secret queen.");
        show();
    }

    static String sha256(String text) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(text.getBytes("UTF-8"))) {
                out.append(String.format("%02x", b & 0xFF));
            }
            return out.toString();
        } catch (java.security.GeneralSecurityException | java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private void say(String text) {
        view.talk.setText(text);
    }

    private void show() {
        view.draw(game, black, chosen, last);
        if (friend) {
            view.record.setText(android.text.TextUtils.join("\n", history));
            return;
        }
        int me = black ? 1 : 0;
        StringBuilder text = new StringBuilder("Lock code: ").append(code).append('\n');
        if (game.secret[me] >= 0) text.append("Your secret queen is on ").append(Chess.name(game.secret[me])).append(".\n");
        for (String line : history) text.append(line).append('\n');
        view.record.setText(text.toString().trim());
    }

    private void tap(int at) {
        if (thinking || over) return;
        if (picking && friend) {
            pickFriend(at);
            return;
        }
        char piece = game.board[at];
        boolean mine = piece != '.' && (friend ? Chess.isWhite(piece) == game.white : Chess.isWhite(piece) != black);
        if (picking) {
            if (!mine || Character.toLowerCase(piece) != 'p') return;
            game.secret[black ? 1 : 0] = at;
            picking = false;
            positions.add(game);
            show();
            say("Locked. " + (black ? "I move first." : "You move first."));
            if (black) computer("");
            return;
        }
        if (mine) {
            chosen = chosen == at ? -1 : at;
            show();
            return;
        }
        if (chosen < 0) return;
        // Moves as you see the board, without knowing Sica's secret.
        List<Chess.Move> choices = new ArrayList<>();
        for (Chess.Move m : game.seen(friend ? game.white : !black).moves()) {
            if (m.from == chosen && m.to == at) choices.add(m);
        }
        if (friend) {
            friendMove(choices);
            return;
        }
        if (choices.size() == 1) play(choices.get(0));
        else if (!choices.isEmpty()) {
            String[] names = new String[choices.size()];
            for (int i = 0; i < names.length; i++) names[i] = describe(choices.get(i));
            new AlertDialog.Builder(this)
                    .setTitle("How do you move?")
                    .setItems(names, (d, which) -> play(choices.get(which)))
                    .show();
        }
    }

    /**
     * With a shared phone, asking "pawn or queen?" would give the secret away, so a move is a pawn
     * move unless the queen button was tapped first.
     */
    private void friendMove(List<Chess.Move> choices) {
        List<Chess.Move> wanted = new ArrayList<>();
        for (Chess.Move m : choices) if ((m.promotion == Chess.AS_QUEEN) == asQueen) wanted.add(m);
        boolean onlyQueen = !asQueen && wanted.isEmpty();
        if (onlyQueen) wanted = choices;
        if (wanted.isEmpty()) return;
        List<Chess.Move> list = wanted;
        Chess now = game;
        if (onlyQueen && list.get(0).promotion == Chess.AS_QUEEN) {
            new AlertDialog.Builder(this)
                    .setTitle("Move as a queen? This reveals it.")
                    .setPositiveButton("Move", (d, w) -> {
                        if (now == game) play(list.get(0));
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        } else if (list.size() == 1) {
            play(list.get(0));
        } else {
            String[] names = new String[list.size()];
            for (int i = 0; i < names.length; i++) names[i] = describe(list.get(i));
            new AlertDialog.Builder(this)
                    .setTitle("Change the pawn to")
                    .setItems(names, (d, which) -> {
                        if (now == game) play(list.get(which));
                    })
                    .show();
        }
    }

    /** Squares of hidden queens that this move brought into the open (white, black), or -1. */
    static int[] revealed(Chess was, Chess.Move m, Chess next) {
        int[] squares = {-1, -1};
        for (int side = 0; side < 2; side++) {
            if (was.secret[side] >= 0 && next.secret[side] < 0 && !next.lost[side]) {
                squares[side] = was.secret[side] == m.from ? m.to : was.secret[side];
            }
        }
        return squares;
    }

    private static String describe(Chess.Move m) {
        if (m.promotion == 0) return "As a pawn (stay hidden)";
        if (m.promotion == Chess.AS_QUEEN) return "As a queen (reveal it)";
        switch (m.promotion) {
            case 'q': return "Change the pawn to a queen";
            case 'r': return "Change the pawn to a rook";
            case 'b': return "Change the pawn to a bishop";
            default: return "Change the pawn to a knight";
        }
    }

    private void play(Chess.Move m) {
        chosen = -1;
        int theirs = friend ? (game.white ? 1 : 0) : (black ? 0 : 1);
        if (game.find(m.toString()) == null) {
            // Only Sica's hidden queen can make this illegal, so it has to show itself.
            String square = Chess.name(game.secret[theirs]);
            game.reveal(theirs);
            positions.set(positions.size() - 1, game);
            String whose = friend ? (theirs == 0 ? "White's" : "Black's") : "my";
            history.add("Reveal: " + whose + " secret queen is on " + square + ".");
            show();
            say("That move is not allowed. The pawn on " + square + " is " + whose + " queen. Choose another move.");
            return;
        }
        String news = move(m);
        if (friend) {
            asQueen = false;
            queenLabel();
            if (!finished(news)) say(news.trim() + " " + (game.white ? "White" : "Black") + " to move."
                    + (game.inCheck(game.white) ? " Check!" : ""));
            return;
        }
        if (!finished(news)) computer(news);
    }

    /** Plays a legal move and returns what was revealed by it. */
    private String move(Chess.Move m) {
        Chess next = game.after(m);
        int[] shown = revealed(game, m, next);
        String news = "";
        for (int side = 0; side < 2; side++) {
            if (shown[side] < 0) continue;
            String whose = friend ? (side == 0 ? "White's" : "Black's") : side == (black ? 1 : 0) ? "your" : "my";
            news += " Reveal: " + whose + " secret queen is on " + Chess.name(shown[side]) + ".";
        }
        boolean computers = game.white == black;
        String mover = friend ? (game.white ? "White: " : "Black: ") : computers ? "Sica: " : "You: ";
        history.add(mover + Chess.name(m.from) + "-" + Chess.name(m.to) + news);
        game = next;
        last = m;
        positions.add(game);
        show();
        return news;
    }

    private boolean finished(String news) {
        String end = Chess.outcome(positions);
        if (end.isEmpty()) return false;
        over = true;
        int me = black ? 1 : 0;
        String text;
        if (friend) {
            if (end.startsWith("Checkmate")) {
                news += " " + Winners.chessResult(this, end.contains("White wins"), false, false);
            }
            text = end + news
                    + (game.lost[0] ? " White's secret queen was captured while it was hidden." : "")
                    + (game.lost[1] ? " Black's secret queen was captured while it was hidden." : "");
            history.add(text);
            history.add("The secret pawns were " + Chess.name(chosenPawn[0]) + " and "
                    + Chess.name(chosenPawn[1]) + ".");
        } else {
            text = end + news
                    + (game.lost[me] ? " I captured your secret queen while it was hidden." : "")
                    + (game.lost[1 - me] ? " You captured my secret queen while it was hidden." : "");
            history.add(text);
            history.add("My secret was: " + promise + "\nIts SHA-256 is the lock code.");
        }
        show();
        say(text);
        return true;
    }

    private void computer(String news) {
        thinking = true;
        view.talk.setText(news.trim() + " Thinking...");
        int current = round;
        // Sica searches the board without your secret.
        Chess known = game.seen(black);
        new Thread(() -> {
            Chess.Move m = known.best(3, 2500, 15, new Random());
            runOnUiThread(() -> {
                if (closed || current != round) return;
                thinking = false;
                if (m == null) return;
                if (game.find(m.toString()) == null) {
                    // Sica tried a move that your hidden queen forbids.
                    int me = black ? 1 : 0;
                    String square = Chess.name(game.secret[me]);
                    game.reveal(me);
                    positions.set(positions.size() - 1, game);
                    history.add("Reveal: your secret queen is on " + square + ".");
                    show();
                    computer(news + " I tried an illegal move, so your secret queen on " + square + " is revealed.");
                    return;
                }
                String mine = news + move(m);
                if (!finished(mine)) {
                    say(mine.trim() + " I play " + Chess.name(m.from) + " to " + Chess.name(m.to) + "."
                            + (game.inCheck(game.white) ? " Check!" : ""));
                }
            });
        }).start();
    }
}
