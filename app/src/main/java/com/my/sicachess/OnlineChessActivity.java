package com.my.sicachess;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Chess with other Sica players over the internet. You register one name, tap Find a player and are
 * paired with someone who is also looking. There is no chat.
 */
public class OnlineChessActivity extends ThemedActivity {
    /** A player not heard from for this long has left the game. */
    private static final long GONE = 90000;

    private Boards view;
    private Online online;
    // Everything to do with the server happens on this one thread.
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private enum State { STARTING, IDLE, SEARCHING, PLAYING }
    private State state = State.STARTING;
    private String name = "";
    private JSONObject me;
    private String gameId = "";
    private int count;

    // What the screen shows. Used only on the screen's own thread.
    private Chess shown = new Chess();
    private Chess.Move last;
    private boolean black;
    private boolean myTurn;
    private int moveNumber;
    private int chosen = -1;
    private boolean secretGame;
    private boolean picking;
    /** Which kind of game is being looked for. Used only on the server thread. */
    private boolean wantSecret;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        online = new Online(this);
        view = new Boards(this, at -> tap(black ? 63 - at : at));
        view.button("Find a player", () -> find(false));
        view.button("Find a Secret Queen player", () -> find(true));
        view.button("Stop looking", this::stopLooking);
        view.button("Resign", this::resign);
        view.button("Sica leaderboard", this::leaderboard);
        if (Online.DATABASE.isEmpty()) view.button("Server setup (parent)", this::setup);
        view.draw(shown, black, chosen, null);
        worker.execute(this::begin);
        worker.scheduleWithFixedDelay(this::tick, 2, 2, TimeUnit.SECONDS);
    }

    @Override
    protected void onDestroy() {
        worker.execute(() -> {
            if (state == State.SEARCHING) leaveQueue();
        });
        worker.shutdown();
        super.onDestroy();
    }

    private void say(String text) {
        runOnUiThread(() -> view.talk.setText(text));
    }

    private interface Work {
        void run() throws IOException, JSONException;
    }

    /** Runs server work and says what went wrong, if anything did. */
    private void attempt(Work work) {
        try {
            work.run();
        } catch (Online.Refused e) {
            say(Online.advice(e.reason) + "\n(" + e.code + " " + e.reason + ")");
        } catch (IOException | JSONException e) {
            say("No connection to the server. Check the internet. Trying again.");
        }
    }

    private void begin() {
        if (!online.configured()) {
            say("Sica online needs its server first. A parent taps Server setup.");
            return;
        }
        say("Connecting...");
        attempt(() -> {
            online.signIn();
            me = online.get("players/" + online.uid());
            if (me == null) {
                runOnUiThread(this::askName);
                return;
            }
            name = me.getString("name");
            state = State.IDLE;
            if (!online.pending().isEmpty()) join(online.pending());
            else hello("");
        });
    }

    private void hello(String before) {
        say(before + "You are " + name + " (" + me.optInt("rating", Elo.START) + "). Tap Find a player.");
    }

    private void askName() {
        if (isFinishing()) return;
        EditText field = new EditText(this);
        field.setHint("A simple name, like Ravi");
        new AlertDialog.Builder(this)
                .setTitle("Register in Sica")
                .setMessage("Other players will see this name. Do not use your full real name.")
                .setView(field)
                .setPositiveButton("Register", (d, w) -> {
                    String typed = Ratings.clean(field.getText().toString(), "");
                    if (typed.isEmpty()) askName();
                    else worker.execute(() -> register(typed));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean taken(String wanted) throws IOException, JSONException {
        JSONObject owner = online.get("names/" + Online.key(wanted));
        return owner != null && !owner.optString("uid").equals(online.uid());
    }

    private void register(String wanted) {
        attempt(() -> {
            if (taken(wanted)) {
                String next = wanted;
                for (int i = 1; i < 100 && taken(next); i++) next = wanted + i;
                String free = next;
                runOnUiThread(() -> new AlertDialog.Builder(this)
                        .setTitle("The name " + wanted + " is taken")
                        .setMessage("You can use " + free + ".")
                        .setPositiveButton("Use " + free, (d, w) -> worker.execute(() -> register(free)))
                        .setNegativeButton("Another name", (d, w) -> askName())
                        .show());
                return;
            }
            if (online.get("names/" + Online.key(wanted)) == null) {
                online.put("names/" + Online.key(wanted),
                        new JSONObject().put("uid", online.uid()).put("name", wanted));
            }
            JSONObject player = new JSONObject().put("name", wanted).put("rating", Elo.START)
                    .put("games", 0).put("wins", 0).put("draws", 0).put("last", "");
            online.put("players/" + online.uid(), player);
            me = player;
            name = wanted;
            state = State.IDLE;
            hello("Registered. ");
        });
    }

    private void find(boolean secret) {
        worker.execute(() -> {
            if (state != State.IDLE) {
                if (state == State.STARTING) begin();
                return;
            }
            attempt(() -> {
                online.delete("queue/" + online.uid());
                online.put("queue/" + online.uid(), new JSONObject().put("name", name)
                        .put("rating", me.optInt("rating", Elo.START)).put("at", Online.now())
                        .put("secret", secret));
                wantSecret = secret;
                state = State.SEARCHING;
                say(secret ? "Looking for a Secret Queen player..." : "Looking for a Sica player...");
            });
        });
    }

    private void stopLooking() {
        worker.execute(() -> {
            if (state != State.SEARCHING) return;
            leaveQueue();
            state = State.IDLE;
            hello("");
        });
    }

    private void leaveQueue() {
        attempt(() -> online.delete("queue/" + online.uid()));
    }

    private void tick() {
        // A surprise must not stop the clock for good.
        try {
            if (state == State.SEARCHING) attempt(this::search);
            else if (state == State.PLAYING) attempt(this::follow);
        } catch (RuntimeException e) {
            android.util.Log.w("Sica", "Online chess", e);
        }
    }

    private void search() throws IOException, JSONException {
        String uid = online.uid();
        online.put("queue/" + uid + "/at", Online.now());
        JSONObject queue = online.get("queue");
        JSONObject mine = queue == null ? null : queue.optJSONObject(uid);
        if (mine == null) return;
        if (!mine.optString("game").isEmpty()) {
            join(mine.getString("game"));
            return;
        }
        for (Iterator<String> all = queue.keys(); all.hasNext(); ) {
            String other = all.next();
            JSONObject them = queue.optJSONObject(other);
            // Only one of any two players starts the game, so they cannot both do it.
            if (them == null || other.compareTo(uid) >= 0 || them.has("game")
                    || them.optBoolean("secret") != wantSecret
                    || mine.optLong("at") - them.optLong("at") > 15000) continue;
            String id = "g" + Long.toHexString(new SecureRandom().nextLong());
            boolean iAmWhite = new SecureRandom().nextBoolean();
            JSONObject game = new JSONObject()
                    .put("white", iAmWhite ? uid : other).put("black", iAmWhite ? other : uid)
                    .put("whiteName", iAmWhite ? name : them.optString("name"))
                    .put("blackName", iAmWhite ? them.optString("name") : name)
                    .put("whiteRating", iAmWhite ? me.optInt("rating") : them.optInt("rating"))
                    .put("blackRating", iAmWhite ? them.optInt("rating") : me.optInt("rating"))
                    .put("started", Online.now()).put("secret", wantSecret);
            try {
                online.update(new JSONObject().put("queue/" + other + "/game", id)
                        .put("queue/" + uid + "/game", id).put("games/" + id, game));
            } catch (Online.Refused someoneElseWasFirst) {
                continue;
            }
            join(id);
            return;
        }
    }

    private void join(String id) throws IOException, JSONException {
        gameId = id;
        online.pending(id);
        state = State.PLAYING;
        count = -1;
        leaveQueue();
        follow();
    }

    private void follow() throws IOException, JSONException {
        String uid = online.uid();
        JSONObject game;
        try {
            game = online.get("games/" + gameId);
        } catch (Online.Refused e) {
            // Only "not allowed" means the game is gone; a busy server is tried again.
            if (e.code != 401) throw e;
            game = null;
        }
        if (game == null) {
            online.pending("");
            state = State.IDLE;
            hello("That game is no longer on the server. ");
            return;
        }
        boolean iAmWhite = uid.equals(game.optString("white"));
        String them = game.optString(iAmWhite ? "black" : "white");
        List<Chess.Move> played = new ArrayList<>();
        List<Chess> positions = Online.replay(game, played);
        Chess position = positions.get(positions.size() - 1);
        boolean secret = game.optBoolean("secret");
        JSONObject written = game.optJSONObject("moves");
        // Every entry counts, so secrets and reveals also refresh the screen.
        int entries = 0;
        while (written != null && written.has("m" + entries)) entries++;
        if (entries != count) {
            count = entries;
            boolean choosing = secret && entries < 2;
            // White writes entry 0 and Black entry 1.
            boolean mustPick = choosing && (written == null || !written.has("m" + (iAmWhite ? 0 : 1)));
            int mine = iAmWhite ? 0 : 1;
            String words = "You (" + (iAmWhite ? "White" : "Black") + ") against "
                    + game.optString(iAmWhite ? "blackName" : "whiteName") + " ("
                    + game.optInt(iAmWhite ? "blackRating" : "whiteRating") + "). ";
            if (mustPick) words += "Tap one of your pawns to be your secret queen.";
            else if (choosing) words += "Waiting for them to choose their secret pawn.";
            else {
                words += (position.white == iAmWhite ? "Your turn." : "Waiting for their move.")
                        + (position.inCheck(position.white) ? " Check!" : "");
                if (secret && position.secret[mine] >= 0) {
                    words += "\nYour secret queen is on " + Chess.name(position.secret[mine]) + ".";
                }
            }
            publish(position, played.isEmpty() ? null : played.get(played.size() - 1), !iAmWhite,
                    !choosing && position.white == iAmWhite, entries, words, secret, mustPick);
        }
        String end = Chess.outcome(positions);
        JSONObject over = game.optJSONObject("over");
        if (!end.isEmpty()) {
            double white = Elo.whiteScore(end);
            settle(game, iAmWhite, iAmWhite ? white : 1 - white, end);
        } else if (over != null) {
            boolean lost = uid.equals(over.optString("loser"));
            settle(game, iAmWhite, lost ? 0 : 1, lost ? "You lost this game." : "Your opponent gave up or left. You win.");
        } else {
            online.put("games/" + gameId + "/seen/" + uid, Online.now());
            JSONObject seen = online.get("games/" + gameId + "/seen");
            if (seen != null && seen.has(uid)
                    && seen.optLong(uid) - seen.optLong(them, game.optLong("started")) > GONE) {
                online.put("games/" + gameId + "/over", new JSONObject().put("loser", them));
            }
        }
    }

    /** Adds a finished game to your rating, once. */
    private void settle(JSONObject game, boolean iAmWhite, double score, String words)
            throws IOException, JSONException {
        me = online.get("players/" + online.uid());
        if (me == null) return;
        String change = "";
        if (game.optBoolean("secret")) {
            change = " Secret Queen games do not change your rating.";
        } else if (!gameId.equals(me.optString("last"))) {
            int before = me.optInt("rating", Elo.START);
            int after = Elo.after(before, game.optInt(iAmWhite ? "blackRating" : "whiteRating", Elo.START), score);
            me.put("rating", Math.max(0, Math.min(4000, after))).put("games", me.optInt("games") + 1)
                    .put("wins", me.optInt("wins") + (score == 1 ? 1 : 0))
                    .put("draws", me.optInt("draws") + (score == 0.5 ? 1 : 0)).put("last", gameId);
            online.put("players/" + online.uid(), me);
            change = " Rating " + before + " → " + me.optInt("rating") + ".";
        }
        online.pending("");
        state = State.IDLE;
        String result = words + change;
        runOnUiThread(() -> {
            myTurn = false;
            picking = false;
            view.talk.setText(result + " Tap Find a player for another game.");
        });
    }

    private void publish(Chess position, Chess.Move move, boolean iAmBlack, boolean turn, int number, String words,
            boolean secret, boolean pick) {
        runOnUiThread(() -> {
            shown = position;
            last = move;
            black = iAmBlack;
            myTurn = turn;
            moveNumber = number;
            secretGame = secret;
            picking = pick;
            chosen = -1;
            view.talk.setText(words);
            view.draw(shown, black, chosen, last);
        });
    }

    private void tap(int at) {
        if (picking) {
            pick(at);
            return;
        }
        if (!myTurn) return;
        char piece = shown.board[at];
        if (piece != '.' && Chess.isWhite(piece) == shown.white) {
            chosen = chosen == at ? -1 : at;
            view.draw(shown, black, chosen, last);
            return;
        }
        List<Chess.Move> choices = new ArrayList<>();
        // Offers moves without knowing the other side's secret.
        Chess known = secretGame ? shown.seen(shown.white) : shown;
        for (Chess.Move m : known.moves()) if (m.from == chosen && m.to == at) choices.add(m);
        int number = moveNumber;
        if (choices.size() == 1) move(choices.get(0), number);
        else if (!choices.isEmpty()) {
            String[] names = new String[choices.size()];
            for (int i = 0; i < names.length; i++) {
                char to = choices.get(i).promotion;
                names[i] = to == 0 ? "As a pawn (stay hidden)" : to == Chess.AS_QUEEN ? "As a queen (reveal it)"
                        : to == 'q' ? "Change to a queen" : to == 'r' ? "Change to a rook"
                        : to == 'b' ? "Change to a bishop" : "Change to a knight";
            }
            new AlertDialog.Builder(this)
                    .setTitle("How do you move?")
                    .setItems(names, (d, which) -> move(choices.get(which), number))
                    .show();
        }
    }

    private void pick(int at) {
        boolean white = !black;
        if (shown.board[at] != (white ? 'P' : 'p')) return;
        String square = Chess.name(at);
        new AlertDialog.Builder(this)
                .setTitle("Make the pawn on " + square + " your secret queen?")
                .setPositiveButton("Yes", (d, w) -> {
                    if (!picking) return;
                    picking = false;
                    write(white ? 0 : 1, "secret " + square);
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void move(Chess.Move m, int number) {
        if (!myTurn || number != moveNumber) return;
        myTurn = false;
        if (secretGame && shown.find(m.toString()) == null) {
            // Only their hidden queen can make this illegal, so it has to show itself.
            new AlertDialog.Builder(this)
                    .setMessage("That move is not allowed: their secret queen stops it. It is now revealed. "
                            + "Choose another move.")
                    .setPositiveButton("OK", null)
                    .show();
            write(number, "reveal");
            return;
        }
        write(number, m.toString());
    }

    private void write(int number, String entry) {
        worker.execute(() -> {
            if (state != State.PLAYING) return;
            attempt(() -> {
                try {
                    online.put("games/" + gameId + "/moves/m" + number,
                            new JSONObject().put("by", online.uid()).put("m", entry));
                } finally {
                    // Reads the game again, which also gives the turn back if the move did not arrive.
                    count = -1;
                }
                follow();
            });
        });
    }

    private void resign() {
        new AlertDialog.Builder(this)
                .setTitle("Resign this game?")
                .setPositiveButton("Resign", (d, w) -> worker.execute(() -> {
                    if (state != State.PLAYING) return;
                    attempt(() -> {
                        online.put("games/" + gameId + "/over", new JSONObject().put("loser", online.uid()));
                        follow();
                    });
                }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void leaderboard() {
        worker.execute(() -> {
            if (!online.configured()) return;
            attempt(() -> {
                JSONObject players = online.get("players");
                List<JSONObject> list = new ArrayList<>();
                if (players != null) {
                    for (Iterator<String> all = players.keys(); all.hasNext(); ) {
                        list.add(players.getJSONObject(all.next()));
                    }
                }
                list.sort((x, y) -> y.optInt("rating") - x.optInt("rating"));
                StringBuilder text = new StringBuilder();
                for (int i = 0; i < Math.min(20, list.size()); i++) {
                    JSONObject p = list.get(i);
                    text.append(i + 1).append(". ").append(p.optString("name")).append("  ")
                            .append(p.optInt("rating")).append("  (").append(p.optInt("games")).append(" games)\n");
                }
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    new AlertDialog.Builder(this)
                            .setTitle("Sica leaderboard")
                            .setMessage(list.isEmpty() ? "No players yet." : text.toString().trim())
                            .setPositiveButton("OK", null)
                            .show();
                });
            });
        });
    }

    private void setup() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText address = new EditText(this);
        address.setHint("Database address (https://...)");
        address.setText(online.database());
        EditText key = new EditText(this);
        key.setHint("Web API key");
        key.setText(online.apiKey());
        box.addView(address);
        box.addView(key);
        new AlertDialog.Builder(this)
                .setTitle("Server setup (parent)")
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String where = address.getText().toString().trim();
                    String code = key.getText().toString().trim();
                    if (!Online.validDatabase(where) || !code.matches("[A-Za-z0-9_-]{20,}")) {
                        view.talk.setText("That does not look right. Copy both values from Firebase again.");
                        return;
                    }
                    worker.execute(() -> {
                        online.setup(where, code);
                        state = State.STARTING;
                        begin();
                    });
                })
                .setNeutralButton("Copy server rules", (d, w) -> copyRules())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void copyRules() {
        try (java.io.InputStream in = getAssets().open("online-rules.json")) {
            java.util.Scanner all = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A");
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(
                    android.content.ClipData.newPlainText("rules", all.next()));
            view.talk.setText("Rules copied. Paste them in Firebase: Realtime Database, Rules, then Publish.");
        } catch (IOException e) {
            view.talk.setText("Could not read the rules.");
        }
    }
}
