package com.my.sicachess;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetSocketAddress;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Chess between two phones on the same Wi-Fi or hotspot, without internet. One phone makes the
 * game and shows a number; the other types that number to join. Only legal moves are accepted.
 */
public class NetworkChessActivity extends ThemedActivity {
    private static final int PORT = 45454;

    private Boards view;
    private Chess game = new Chess();
    private final List<Chess> positions = new ArrayList<>();
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private volatile ServerSocket server;
    private volatile Socket socket;
    private volatile int round;
    private Writer out;
    private Chess.Move last;
    private String name = "";
    private String friend = "";
    private int myRating;
    private int friendRating;
    private boolean host;
    private boolean black;
    private boolean playing;
    private int chosen = -1;
    /** The first phone decides which kind of game is played. */
    private boolean secret;
    private boolean picking;
    private boolean asQueen;
    private android.widget.Button queenButton;
    private final int[] pawns = {-1, -1};

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        view = new Boards(this, shown -> tap(black ? 63 - shown : shown));
        view.button("Make a game (first phone)", () -> askName(this::makeGame));
        view.button("Join a game (second phone)", () -> askName(this::askNumber));
        secret = getIntent().getBooleanExtra("secret", false);
        queenButton = view.button("", () -> {
            asQueen = !asQueen;
            queenLabel();
        });
        queenLabel();
        view.button("Play again", this::again);
        view.button("Resign", this::resign);
        view.button("Leaderboard", () -> Ratings.board(this));
        view.talk.setText("Connect both phones to the same Wi-Fi, or turn on the hotspot on one phone and "
                + "join it from the other. Internet is not needed. Then one taps Make a game and the other "
                + "taps Join a game.");
        view.draw(game, black, chosen, last);
    }

    private void queenLabel() {
        queenButton.setVisibility(secret ? android.view.View.VISIBLE : android.view.View.GONE);
        queenButton.setText(asQueen ? "Next move: as a QUEEN" : "Next move: as a pawn");
    }

    @Override
    protected void onDestroy() {
        close();
        sender.shutdown();
        super.onDestroy();
    }

    private void askName(Runnable then) {
        EditText field = new EditText(this);
        field.setText(Ratings.myName(this));
        new AlertDialog.Builder(this)
                .setTitle("Your player name")
                .setView(field)
                .setPositiveButton("OK", (d, w) -> {
                    name = Ratings.clean(field.getText().toString(), "Player");
                    getSharedPreferences("chess", MODE_PRIVATE).edit().putString("me", name).apply();
                    then.run();
                })
                .show();
    }

    /** This phone's addresses on the local network. */
    private static String addresses() {
        List<String> found = new ArrayList<>();
        try {
            for (NetworkInterface each : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                // Mobile data cannot be reached by the other phone.
                if (!each.isUp() || each.isLoopback() || each.getName().startsWith("rmnet")
                        || each.getName().startsWith("ccmni")) continue;
                for (InetAddress address : Collections.list(each.getInetAddresses())) {
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        found.add(address.getHostAddress());
                    }
                }
            }
        } catch (IOException ignored) { }
        return String.join("  or  ", found);
    }

    private void makeGame() {
        close();
        String numbers = addresses();
        if (numbers.isEmpty()) {
            view.talk.setText("Turn on your hotspot, or join a Wi-Fi, then tap Make a game again.");
            return;
        }
        host = true;
        int mine = round;
        view.talk.setText("Waiting for your friend. On the second phone tap Join a game and type:\n" + numbers);
        new Thread(() -> {
            try (ServerSocket waiting = new ServerSocket(PORT)) {
                if (mine != round) return;
                server = waiting;
                listen(waiting.accept(), mine);
            } catch (IOException e) {
                lost(mine, "Could not make the game. Close this screen and try again.");
            }
        }).start();
    }

    private void askNumber() {
        EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_PHONE);
        field.setHint("Example: 192.168.43.1");
        field.setText(getSharedPreferences("chess", MODE_PRIVATE).getString("host", ""));
        new AlertDialog.Builder(this)
                .setTitle("Number shown on the first phone")
                .setView(field)
                .setPositiveButton("Join", (d, w) -> join(field.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void join(String number) {
        // Only a plain number address on a local network, never a name on the internet.
        if (!number.matches("(10|192\\.168|172\\.(1[6-9]|2\\d|3[01]))(\\.\\d{1,3}){2,3}")) {
            view.talk.setText("Type the number exactly as the first phone shows it.");
            return;
        }
        close();
        host = false;
        int mine = round;
        getSharedPreferences("chess", MODE_PRIVATE).edit().putString("host", number).apply();
        view.talk.setText("Joining...");
        new Thread(() -> {
            try {
                Socket other = new Socket();
                other.connect(new InetSocketAddress(number, PORT), 8000);
                listen(other, mine);
            } catch (IOException e) {
                lost(mine, "Could not join. Check both phones are on the same Wi-Fi or hotspot, "
                        + "and the number is right.");
            }
        }).start();
    }

    /** Runs on a background thread for as long as the phones are connected. */
    private void listen(Socket other, int mine) throws IOException {
        try (Socket line = other) {
            if (mine != round) return;
            Writer writer = new OutputStreamWriter(line.getOutputStream(), "UTF-8");
            BufferedReader reader = new BufferedReader(new InputStreamReader(line.getInputStream(), "UTF-8"));
            socket = line;
            runOnUiThread(() -> {
                if (mine != round) return;
                out = writer;
                send("HELLO " + Ratings.rating(this, name) + " " + name);
            });
            String said;
            while ((said = reader.readLine()) != null && said.length() < 100) {
                String text = said;
                runOnUiThread(() -> {
                    if (mine == round && !isDestroyed()) received(text);
                });
            }
        }
        lost(mine, "Your friend's phone disconnected.");
    }

    private void lost(int mine, String why) {
        runOnUiThread(() -> {
            if (mine != round || isDestroyed()) return;
            boolean unfinished = playing || picking;
            playing = false;
            picking = false;
            out = null;
            view.talk.setText(why + (unfinished ? " This game does not count." : ""));
        });
    }

    private void close() {
        round++;
        playing = false;
        picking = false;
        out = null;
        try {
            if (server != null) server.close();
            if (socket != null) socket.close();
        } catch (IOException ignored) { }
        server = null;
        socket = null;
    }

    private void send(String text) {
        Writer writer = out;
        if (writer == null) return;
        sender.execute(() -> {
            try {
                writer.write(text + "\n");
                writer.flush();
            } catch (IOException ignored) {
                // The reading side notices and reports it.
            }
        });
    }

    private void received(String said) {
        String[] part = said.split(" ", 3);
        if (part[0].equals("HELLO") && part.length == 3 && part[1].matches("\\d{1,4}")) {
            friendRating = Integer.parseInt(part[1]);
            friend = Ratings.clean(part[2], "Friend");
            if (friend.equalsIgnoreCase(name)) {
                friend = Ratings.free(java.util.Collections.singletonList(name), friend);
                view.record.append("Both phones use the name " + name + ", so your friend is shown as "
                        + friend + ".\n");
            }
            if (host) startHere(new Random().nextBoolean());
        } else if (said.startsWith("START ") && !host && !friend.isEmpty() && !playing && !picking) {
            secret = said.endsWith(" secret");
            queenLabel();
            start(said.startsWith("START black"));
        } else if (said.matches("SECRET [a-h][27]") && secret && picking) {
            // Kept in memory for the rules, and never shown on this phone until it is revealed.
            int square = (8 - (said.charAt(8) - '0')) * 8 + said.charAt(7) - 'a';
            int side = black ? 0 : 1;
            if (game.board[square] == (side == 0 ? 'P' : 'p')) {
                pawns[side] = square;
                ready();
            }
        } else if (said.equals("REVEAL") && secret && playing) {
            int side = black ? 1 : 0;
            if (game.secret[side] >= 0) {
                String square = Chess.name(game.secret[side]);
                reveal(side);
                view.record.append("Reveal: your secret queen is on " + square + ".\n");
                view.talk.setText(friend + " tried a move your queen forbids, so it is revealed on " + square + ".");
            }
        } else if (said.startsWith("MOVE ") && playing && game.white == black) {
            Chess.Move m = game.find(said.substring(5));
            if (m != null) play(m);
        } else if (said.equals("RESIGN") && playing) {
            finish(black ? "Black wins" : "White wins", friend + " resigned. You win.");
        } else if (said.equals("AGAIN") && host && !playing && !picking && !friend.isEmpty()) {
            startHere(!black);
        }
    }

    /** The first phone chooses the colours and tells the second. */
    private void startHere(boolean iAmBlack) {
        send((iAmBlack ? "START white" : "START black") + (secret ? " secret" : ""));
        start(iAmBlack);
    }

    private void start(boolean iAmBlack) {
        black = iAmBlack;
        game = new Chess();
        positions.clear();
        positions.add(game);
        last = null;
        chosen = -1;
        picking = secret;
        playing = !secret;
        asQueen = false;
        queenLabel();
        pawns[0] = pawns[1] = -1;
        // Both phones work from the same two ratings.
        myRating = Ratings.rating(this, name);
        view.record.setText(friend.equalsIgnoreCase(name + "1")
                ? "Your friend is shown as " + friend + ".\n" : "");
        if (secret) view.talk.setText("Secret Queen chess. Tap one of your own pawns to be your secret queen.");
        else status();
        view.draw(game, black, chosen, last);
    }

    /** Play starts once both phones have chosen. */
    private void ready() {
        if (pawns[0] < 0 || pawns[1] < 0) return;
        game.secret[0] = pawns[0];
        game.secret[1] = pawns[1];
        picking = false;
        playing = true;
        status();
    }

    private void reveal(int side) {
        game.reveal(side);
        positions.set(positions.size() - 1, game);
        view.draw(game, black, chosen, last);
    }

    private void again() {
        if (out == null || friend.isEmpty()) {
            view.talk.setText("Make or join a game first.");
        } else if (!playing && !picking) {
            if (host) startHere(!black);
            else send("AGAIN");
        }
    }

    private void resign() {
        if (!playing) return;
        new AlertDialog.Builder(this)
                .setTitle("Resign this game?")
                .setPositiveButton("Resign", (d, w) -> {
                    if (!playing) return;
                    send("RESIGN");
                    finish(black ? "White wins" : "Black wins", "You resigned.");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void status() {
        view.talk.setText("You (" + (black ? "Black" : "White") + ") against " + friend + " (" + friendRating
                + "). " + (game.white == black ? friend + "'s turn." : "Your turn.")
                + (game.inCheck(game.white) ? " Check!" : "")
                + (secret && game.secret[black ? 1 : 0] >= 0
                ? "\nYour secret queen is on " + Chess.name(game.secret[black ? 1 : 0]) + "." : ""));
    }

    private void tap(int at) {
        if (picking) {
            int side = black ? 1 : 0;
            if (pawns[side] >= 0 || game.board[at] != (black ? 'p' : 'P')) return;
            pawns[side] = at;
            send("SECRET " + Chess.name(at));
            view.talk.setText("Locked: " + Chess.name(at) + ". Waiting for " + friend + ".");
            ready();
            return;
        }
        if (!playing || game.white == black) return;
        char piece = game.board[at];
        if (piece != '.' && Chess.isWhite(piece) != black) {
            chosen = chosen == at ? -1 : at;
            view.draw(game, black, chosen, last);
            return;
        }
        List<Chess.Move> choices = new ArrayList<>();
        // Listed as this player sees the board, without the friend's secret.
        for (Chess.Move m : game.seen(!black).moves()) {
            if (m.from == chosen && m.to == at && (m.promotion == Chess.AS_QUEEN) == asQueen) choices.add(m);
        }
        if (choices.isEmpty() && !asQueen) {
            // A square that only a queen can reach.
            for (Chess.Move m : game.seen(!black).moves()) if (m.from == chosen && m.to == at) choices.add(m);
            if (!choices.isEmpty() && choices.get(0).promotion == Chess.AS_QUEEN) {
                Chess now = game;
                Chess.Move queen = choices.get(0);
                new AlertDialog.Builder(this)
                        .setTitle("Move as a queen? This reveals it.")
                        .setPositiveButton("Move", (d, w) -> {
                            if (playing && now == game) mine(queen);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }
        }
        if (choices.size() == 1) mine(choices.get(0));
        else if (!choices.isEmpty()) {
            Chess now = game;
            new AlertDialog.Builder(this)
                    .setTitle("Change the pawn to")
                    .setItems(new String[]{"Queen", "Rook", "Bishop", "Knight"}, (d, which) -> {
                        if (playing && now == game) mine(choices.get(which));
                    })
                    .show();
        }
    }

    private void mine(Chess.Move m) {
        if (game.find(m.toString()) == null) {
            // Only the friend's hidden queen can forbid it.
            int theirs = black ? 0 : 1;
            String square = Chess.name(game.secret[theirs]);
            chosen = -1;
            reveal(theirs);
            send("REVEAL");
            view.record.append("Reveal: " + friend + "'s secret queen is on " + square + ".\n");
            view.talk.setText("Not allowed: the pawn on " + square + " is a queen. Choose another move.");
            return;
        }
        asQueen = false;
        queenLabel();
        send("MOVE " + m);
        play(m);
    }

    private void play(Chess.Move m) {
        chosen = -1;
        boolean whiteMoved = game.white;
        Chess next = game.after(m);
        int[] shown = SecretQueenActivity.revealed(game, m, next);
        game = next;
        positions.add(game);
        last = m;
        view.record.append((whiteMoved ? (positions.size() / 2) + ". " : "  ")
                + Chess.name(m.from) + "-" + Chess.name(m.to) + (whiteMoved ? "" : "\n"));
        for (int side = 0; side < 2; side++) {
            if (shown[side] < 0) continue;
            view.record.append("\nReveal: " + (side == (black ? 1 : 0) ? "your" : friend + "'s")
                    + " secret queen is on " + Chess.name(shown[side]) + ".\n");
        }
        view.draw(game, black, chosen, last);
        String end = Chess.outcome(positions);
        if (end.isEmpty()) status();
        else finish(end, end);
    }

    private void finish(String outcome, String words) {
        playing = false;
        if (secret) {
            int me = black ? 1 : 0;
            view.talk.setText(words
                    + (game.lost[me] ? " Your secret queen was captured while hidden." : "")
                    + (game.lost[1 - me] ? " You captured " + friend + "'s secret queen while it was hidden." : "")
                    + "\nThe secret pawns: White " + Chess.name(pawns[0]) + ", Black " + Chess.name(pawns[1]) + ".");
            return;
        }
        double white = Elo.whiteScore(outcome);
        String change = Ratings.game(this, name, myRating, friend, friendRating, black ? 1 - white : white);
        view.talk.setText(words + "\n" + change);
    }
}
