package com.my.sicachess;

import android.app.AlertDialog;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Aadu Puli Aattam, Four in a Row, Memory Match, Atlas, 20 Questions and Flag and Capital. */
public class MoreGameActivity extends GameBase {
    static final String[] NAMES = {"Aadu Puli Aattam", "Four in a Row", "Memory Match", "Atlas", "20 Questions", "Flag and Capital"};
    static final String[] RULES = {
            "Players: 2, or you against the computer\n\n"
                    + "1. One side has 3 tigers. The other has 15 goats.\n"
                    + "2. Goats are placed one at a time. They move only after all 15 are placed.\n"
                    + "3. Tigers move along a line, or jump over a goat to capture it.\n"
                    + "4. Tigers win by capturing 5 goats. Goats win when no tiger can move.",
            "Players: 2, or you against the computer\n\n"
                    + "1. Take turns to drop a coin into a column.\n"
                    + "2. The first to make a line of four wins. The line can be across, down or slanting.",
            "Players: 1 to 4\n\n"
                    + "1. Turn over two cards.\n"
                    + "2. A country and its capital make a pair. A pair gets 1 point and another turn.",
            "Players: 2 to 8\n\n"
                    + "1. Say a place: a country, state, city or district.\n"
                    + "2. The next player says a place that starts with its last letter.\n"
                    + "3. No repeats. You have 30 seconds or you are out. The last player left wins.",
            "Players: 2 to 8\n\n"
                    + "1. One player thinks of a secret. Only that player sees it.\n"
                    + "2. The others ask up to 20 yes or no questions aloud.\n"
                    + "3. A right guess gets the guesser 1 point. If nobody guesses, the keeper gets 1 point.\n"
                    + "Against the computer, you tap questions to find its secret animal.",
            "Players: 1 to 4\n\n"
                    + "1. Look at the flag and choose the country. That is 1 point.\n"
                    + "2. If you are right, choose its capital for 1 more point.\n"
                    + "3. Each player gets 5 flags."};

    private static final String[][] PAIRS = {{"India", "New Delhi"}, {"Japan", "Tokyo"}, {"France", "Paris"},
            {"China", "Beijing"}, {"Russia", "Moscow"}, {"Egypt", "Cairo"}, {"Italy", "Rome"}, {"Nepal", "Kathmandu"},
            {"Sri Lanka", "Colombo"}, {"Australia", "Canberra"}, {"Canada", "Ottawa"}, {"Germany", "Berlin"},
            {"Spain", "Madrid"}, {"Thailand", "Bangkok"}, {"Kenya", "Nairobi"}, {"Brazil", "Brasilia"}};

    private static final String[] PLACES = ("india,china,japan,nepal,bhutan,bangladesh,pakistan,sri lanka,maldives,"
            + "myanmar,thailand,malaysia,singapore,indonesia,vietnam,korea,iran,iraq,israel,oman,qatar,kuwait,"
            + "saudi arabia,dubai,turkey,russia,france,germany,italy,spain,portugal,england,scotland,ireland,"
            + "norway,sweden,finland,denmark,poland,austria,greece,switzerland,netherlands,belgium,egypt,kenya,"
            + "nigeria,ghana,ethiopia,tanzania,uganda,zambia,zimbabwe,america,canada,mexico,cuba,brazil,argentina,"
            + "chile,peru,colombia,australia,new zealand,"
            + "delhi,mumbai,kolkata,chennai,bengaluru,hyderabad,pune,jaipur,lucknow,patna,bhopal,indore,nagpur,"
            + "surat,ahmedabad,kochi,mysuru,agra,varanasi,amritsar,shimla,ooty,goa,"
            + "tamil nadu,kerala,karnataka,andhra pradesh,telangana,maharashtra,gujarat,rajasthan,punjab,haryana,"
            + "bihar,odisha,assam,sikkim,manipur,mizoram,nagaland,tripura,meghalaya,jharkhand,uttarakhand,"
            + "ariyalur,chengalpattu,coimbatore,cuddalore,dharmapuri,dindigul,erode,kallakurichi,kancheepuram,"
            + "kanniyakumari,karur,krishnagiri,madurai,nagapattinam,namakkal,nilgiris,perambalur,pudukkottai,"
            + "ramanathapuram,ranipet,salem,sivaganga,tenkasi,thanjavur,theni,thoothukudi,tiruchirappalli,"
            + "tirunelveli,tirupathur,tiruppur,tiruvallur,tiruvannamalai,tiruvarur,vellore,viluppuram,virudhunagar,"
            + "tokyo,osaka,beijing,shanghai,london,paris,rome,berlin,madrid,moscow,cairo,nairobi,colombo,kandy,"
            + "dhaka,kathmandu,bangkok,jakarta,manila,seoul,sydney,melbourne,ottawa,toronto,new york,washington,"
            + "chicago,boston,texas,lima,quito,athens,oslo,vienna,zurich,geneva,amsterdam,brussels,lisbon,dublin,"
            + "warsaw,prague,budapest,doha,muscat,riyadh,tehran,baghdad,kabul,yangon,hanoi,kuala lumpur").split(",");

    private static final String[] SECRETS = {"Elephant", "Bicycle", "Banana", "Doctor", "Temple", "Computer",
            "River", "Peacock", "Cricket bat", "Moon", "Umbrella", "Library", "Train", "Mango", "Clock", "Farmer"};

    private static final String[] ASK = {"Is it big, bigger than a person?", "Does it live in water?", "Can it fly?",
            "Does it eat only plants?", "Does it have four legs?", "Is it a pet or farm animal?", "Is it a bird?",
            "Does it have stripes or spots?"};
    /** {animal, one y or n for each question above} */
    private static final String[][] ANIMALS = {{"Elephant", "ynnyynnn"}, {"Tiger", "ynnnynny"}, {"Deer", "nnnyynny"},
            {"Cow", "ynnyyynn"}, {"Goat", "nnnyyynn"}, {"Dog", "nnnnyynn"}, {"Parrot", "nnyynyyn"},
            {"Eagle", "nnynnnyn"}, {"Hen", "nnnnnyyn"}, {"Fish", "nynnnnnn"}, {"Whale", "yynnnnnn"},
            {"Frog", "nynnynny"}, {"Bat", "nnynnnnn"}, {"Zebra", "ynnyynny"}, {"Penguin", "nynnnnyn"},
            {"Butterfly", "nnyynnny"}};

    /** {flag, country, capital} */
    static final String[][] FLAGS = {{"🇮🇳", "India", "New Delhi"}, {"🇯🇵", "Japan", "Tokyo"},
            {"🇫🇷", "France", "Paris"}, {"🇨🇳", "China", "Beijing"}, {"🇷🇺", "Russia", "Moscow"},
            {"🇪🇬", "Egypt", "Cairo"}, {"🇮🇹", "Italy", "Rome"}, {"🇳🇵", "Nepal", "Kathmandu"},
            {"🇱🇰", "Sri Lanka", "Sri Jayawardenepura Kotte"}, {"🇦🇺", "Australia", "Canberra"},
            {"🇨🇦", "Canada", "Ottawa"}, {"🇩🇪", "Germany", "Berlin"}, {"🇪🇸", "Spain", "Madrid"},
            {"🇹🇭", "Thailand", "Bangkok"}, {"🇰🇪", "Kenya", "Nairobi"}, {"🇧🇷", "Brazil", "Brasília"},
            {"🇺🇸", "United States", "Washington, D.C."}, {"🇬🇧", "United Kingdom", "London"},
            {"🇧🇩", "Bangladesh", "Dhaka"}, {"🇧🇹", "Bhutan", "Thimphu"}, {"🇲🇻", "Maldives", "Malé"},
            {"🇸🇬", "Singapore", "Singapore"}, {"🇰🇷", "South Korea", "Seoul"}, {"🇸🇦", "Saudi Arabia", "Riyadh"},
            {"🇬🇷", "Greece", "Athens"}, {"🇦🇷", "Argentina", "Buenos Aires"}, {"🇲🇽", "Mexico", "Mexico City"},
            {"🇳🇴", "Norway", "Oslo"}};
    private static final int FLAGS_EACH = 5;
    private final List<String[]> flags = new ArrayList<>();

    private final Random random = new Random();
    private int kind, turn;
    private boolean over;

    @Override String game() {
        kind = getIntent().getIntExtra("game", 0);
        return NAMES[kind];
    }
    @Override String rules() { return RULES[kind]; }
    @Override int min() { return kind == 2 || kind == 5 ? 1 : 2; }
    @Override int max() { return kind <= 1 ? 2 : kind == 2 || kind == 5 ? 4 : 8; }

    @Override
    void start() {
        turn = 0;
        over = false;
        if (kind == 0) sides();
        else if (kind == 1) coins();
        else if (kind == 2) memory();
        else if (kind == 3) atlas();
        else if (kind == 4) secrets();
        else flagGame();
    }

    private void win(String winner, boolean person) {
        over = true;
        playing = false;
        if (person) Winners.add(this, winner);
        say("🏆 " + winner + " wins!", 22);
        again();
    }

    // ---- Flag and Capital ----

    private void flagGame() {
        points = new int[names.size()];
        flags.clear();
        Collections.addAll(flags, FLAGS);
        Collections.shuffle(flags);
        flag();
    }

    private void flag() {
        if (turn >= names.size() * FLAGS_EACH) {
            results(points, "points");
            return;
        }
        int player = turn % names.size();
        String[] f = flags.get(turn % flags.size());
        screen(names.get(player) + "'s flag");
        say(f[0], 96);
        if (isBot(player)) {
            say("🤖 Thinking…", 18);
            later(() -> {
                int won = random.nextInt(10) < 6 ? (random.nextBoolean() ? 2 : 1) : 0;
                points[player] += won;
                shown(f, names.get(player) + " got " + won);
            });
            return;
        }
        say("Which country?", 18);
        choose(f, 1, country -> {
            if (!country.equals(f[1])) {
                shown(f, "❌ Wrong");
                return;
            }
            points[player]++;
            screen("✅ " + f[1]);
            say(f[0], 64);
            say("What is its capital?", 18);
            choose(f, 2, capital -> {
                boolean right = capital.equals(f[2]);
                if (right) points[player]++;
                shown(f, right ? "✅ Correct!" : "❌ Wrong");
            });
        });
    }

    /** Four buttons: the right country or capital and three others. */
    private void choose(String[] right, int column, java.util.function.Consumer<String> picked) {
        List<String> choices = new ArrayList<>();
        choices.add(right[column]);
        while (choices.size() < 4) {
            String other = FLAGS[random.nextInt(FLAGS.length)][column];
            if (!choices.contains(other)) choices.add(other);
        }
        Collections.shuffle(choices);
        for (String c : choices) button(c, 0xff303746, () -> picked.accept(c));
    }

    private void shown(String[] f, String title) {
        turn++;
        screen(title);
        say(f[0], 64);
        say(f[1] + ": " + f[2], 22);
        button("Next", 0xff28785d, this::flag);
    }

    // ---- Aadu Puli Aattam ----

    private MoreRules.Goats goats;
    private int picked, goatPlayer;

    private void sides() {
        screen("Who plays the goats?");
        button(names.get(0), 0xff28785d, () -> board(0));
        button(names.get(1), 0xff2563eb, () -> board(1));
    }

    private void board(int chosen) {
        goatPlayer = chosen;
        goats = new MoreRules.Goats();
        picked = -1;
        screen(NAMES[0]);
        say("🐯 " + names.get(1 - goatPlayer) + "   🐐 " + names.get(goatPlayer), 16);
        TextView status = say("", 18);
        Points view = new Points(status);
        page.addView(view, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(380)));
        turnGoats(view, status);
    }

    private void turnGoats(Points view, TextView status) {
        view.invalidate();
        int won = goats.winner();
        int player = goats.goatTurn ? goatPlayer : 1 - goatPlayer;
        status.setText((goats.goatTurn ? "🐐 " : "🐯 ") + names.get(player) + "'s turn\nGoats to place: " + goats.toPlace
                + "   Captured: " + goats.captured + " of " + MoreRules.TO_WIN);
        if (won != MoreRules.EMPTY) {
            int winner = won == MoreRules.GOAT ? goatPlayer : 1 - goatPlayer;
            win(names.get(winner), !isBot(winner));
            return;
        }
        if (isBot(player)) {
            later(() -> {
                goats.play(goats.best(random));
                turnGoats(view, status);
            });
        }
    }

    /** The 23 points of the board. */
    private class Points extends View {
        private final TextView status;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[][] at = new float[23][];

        Points(TextView status) {
            super(MoreGameActivity.this);
            this.status = status;
            at[0] = new float[]{0.5f, 0.05f};
            float[] rows = {0.38f, 0.56f, 0.74f, 0.93f}, feet = {0.14f, 0.38f, 0.62f, 0.86f};
            for (int r = 0; r < 4; r++) {
                int first = 1 + r * 6;
                for (int k = 0; k < 4; k++) {
                    float x = 0.5f + (feet[k] - 0.5f) * (rows[r] - 0.05f) / (rows[3] - 0.05f);
                    at[r < 3 ? first + 1 + k : first + k] = new float[]{x, rows[r]};
                }
                if (r < 3) {
                    at[first] = new float[]{0.05f, rows[r]};
                    at[first + 5] = new float[]{0.95f, rows[r]};
                }
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            paint.setColor(0xff8c93a5);
            paint.setStrokeWidth(dp(2));
            for (int[] line : MoreRules.LINES) {
                for (int i = 1; i < line.length; i++) {
                    canvas.drawLine(at[line[i - 1]][0] * w, at[line[i - 1]][1] * h, at[line[i]][0] * w, at[line[i]][1] * h, paint);
                }
            }
            Set<Integer> to = new HashSet<>();
            for (MoreRules.Move m : goats.moves()) if (m.from == picked && picked >= 0) to.add(m.to);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(dp(20));
            for (int i = 0; i < at.length; i++) {
                float x = at[i][0] * w, y = at[i][1] * h;
                paint.setColor(i == picked ? 0xfff59e0b : to.contains(i) ? 0xff22c55e : 0xff303746);
                canvas.drawCircle(x, y, dp(goats.at[i] == MoreRules.EMPTY ? 9 : 15), paint);
                paint.setColor(0xffffffff);
                if (goats.at[i] != MoreRules.EMPTY) canvas.drawText(goats.at[i] == MoreRules.TIGER ? "🐯" : "🐐", x, y + dp(7), paint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() != MotionEvent.ACTION_UP) return true;
            if (over || isBot(goats.goatTurn ? goatPlayer : 1 - goatPlayer)) return true;
            int tapped = -1;
            double near = dp(28);
            for (int i = 0; i < at.length; i++) {
                double d = Math.hypot(e.getX() - at[i][0] * getWidth(), e.getY() - at[i][1] * getHeight());
                if (d < near) {
                    near = d;
                    tapped = i;
                }
            }
            if (tapped < 0) return true;
            for (MoreRules.Move m : goats.moves()) {
                if (m.to == tapped && (m.from < 0 || m.from == picked)) {
                    goats.play(m);
                    picked = -1;
                    turnGoats(this, status);
                    return true;
                }
            }
            picked = goats.at[tapped] == (goats.goatTurn ? MoreRules.GOAT : MoreRules.TIGER) ? tapped : -1;
            invalidate();
            return true;
        }
    }

    // ---- Four in a Row ----

    private void coins() {
        int[][] board = new int[MoreRules.ROWS][MoreRules.COLS];
        screen(NAMES[1]);
        TextView status = say("", 18);
        TextView[][] cells = new TextView[MoreRules.ROWS][MoreRules.COLS];
        for (int r = MoreRules.ROWS - 1; r >= 0; r--) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < MoreRules.COLS; c++) {
                int col = c;
                TextView cell = new TextView(this);
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(28);
                cell.setTextColor(0xff8c93a5);
                cell.setText("○");
                cell.setOnClickListener(v -> {
                    if (!isBot(turn % 2)) coin(board, cells, status, col);
                });
                row.addView(cell, new LinearLayout.LayoutParams(0, dp(48), 1));
                cells[r][c] = cell;
            }
            page.addView(row);
        }
        status.setText("🔴 " + names.get(0) + "'s turn. Tap a column.");
    }

    private void coin(int[][] board, TextView[][] cells, TextView status, int col) {
        if (over) return;
        int player = turn % 2;
        int row = MoreRules.drop(board, col, player + 1);
        if (row < 0) return;
        cells[row][col].setText(player == 0 ? "🔴" : "🟡");
        turn++;
        if (MoreRules.four(board, player + 1)) {
            win(names.get(player), !isBot(player));
            return;
        }
        if (turn == MoreRules.ROWS * MoreRules.COLS) {
            over = true;
            playing = false;
            status.setText("It is a draw!");
            again();
            return;
        }
        int next = turn % 2;
        status.setText((next == 0 ? "🔴 " : "🟡 ") + names.get(next) + "'s turn");
        if (isBot(next)) later(() -> coin(board, cells, status, MoreRules.bestColumn(board, next + 1, random)));
    }

    // ---- Memory Match ----

    private String[] cards;
    private int[] pairOf, points;
    private boolean[] found;
    private final Set<Integer> seen = new HashSet<>();
    private final List<Integer> open = new ArrayList<>();
    private Button[] backs;
    private TextView line;

    private void memory() {
        List<String[]> deck = new ArrayList<>();
        Collections.addAll(deck, PAIRS);
        Collections.shuffle(deck);
        List<Object[]> laid = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            laid.add(new Object[]{deck.get(i)[0], i});
            laid.add(new Object[]{deck.get(i)[1], i});
        }
        Collections.shuffle(laid);
        cards = new String[16];
        pairOf = new int[16];
        for (int i = 0; i < 16; i++) {
            cards[i] = (String) laid.get(i)[0];
            pairOf[i] = (Integer) laid.get(i)[1];
        }
        found = new boolean[16];
        points = new int[names.size()];
        seen.clear();
        open.clear();
        screen(NAMES[2]);
        line = say("", 16);
        backs = new Button[16];
        LinearLayout row = null;
        for (int i = 0; i < 16; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                page.addView(row);
            }
            int card = i;
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setTextSize(13);
            b.setPadding(0, 0, 0, 0);
            b.setText("?");
            b.setOnClickListener(v -> {
                if (!isBot(turn)) flip(card);
            });
            row.addView(b, new LinearLayout.LayoutParams(0, dp(76), 1));
            backs[i] = b;
        }
        turnMemory();
    }

    private void turnMemory() {
        StringBuilder s = new StringBuilder(names.get(turn) + "'s turn\n");
        for (int i = 0; i < points.length; i++) s.append(names.get(i)).append(": ").append(points[i]).append("   ");
        line.setText(s);
        if (isBot(turn)) later(this::botFlip);
    }

    private void flip(int card) {
        if (open.size() == 2 || found[card] || open.contains(card)) return;
        open.add(card);
        seen.add(card);
        backs[card].setText(cards[card]);
        if (open.size() < 2) {
            if (isBot(turn)) later(this::botFlip);
            return;
        }
        later(() -> {
            int a = open.get(0), b = open.get(1);
            open.clear();
            if (pairOf[a] == pairOf[b]) {
                found[a] = found[b] = true;
                backs[a].setEnabled(false);
                backs[b].setEnabled(false);
                points[turn]++;
                int left = 0;
                for (boolean f : found) if (!f) left++;
                if (left == 0) {
                    results(points, "pairs");
                    return;
                }
            } else {
                backs[a].setText("?");
                backs[b].setText("?");
                turn = (turn + 1) % names.size();
            }
            turnMemory();
        });
    }

    /** The computer remembers a seen card only part of the time. */
    private void botFlip() {
        List<Integer> hidden = new ArrayList<>();
        for (int i = 0; i < 16; i++) if (!found[i] && !open.contains(i)) hidden.add(i);
        Collections.shuffle(hidden);
        if (random.nextBoolean()) {
            for (int a : hidden) {
                if (!seen.contains(a)) continue;
                if (open.size() == 1 && pairOf[a] == pairOf[open.get(0)]) {
                    flip(a);
                    return;
                }
                for (int b : hidden) {
                    if (open.isEmpty() && a != b && seen.contains(b) && pairOf[a] == pairOf[b]) {
                        flip(a);
                        return;
                    }
                }
            }
        }
        flip(hidden.get(0));
    }

    // ---- Atlas ----

    private List<Integer> alive;
    private final Set<String> used = new HashSet<>();
    private String last = "";

    private void atlas() {
        alive = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) alive.add(i);
        used.clear();
        last = "";
        atlasTurn();
    }

    private void atlasTurn() {
        boolean people = false;
        for (int p : alive) people |= !isBot(p);
        if (alive.size() == 1 || !people) {
            screen(NAMES[3]);
            win(people ? names.get(alive.get(0)) : "Computer", people);
            return;
        }
        int player = alive.get(turn % alive.size());
        screen(names.get(player) + "'s turn");
        say(last.isEmpty() ? "Say any place." : "Last place: " + last + "\nStart with: "
                + last.substring(last.length() - 1).toUpperCase(Locale.ROOT), 22);
        if (isBot(player)) {
            say("🤖 Thinking…", 18);
            later(() -> {
                List<String> fits = new ArrayList<>();
                for (String p : PLACES) {
                    if (!used.contains(p) && (last.isEmpty() || p.charAt(0) == last.charAt(last.length() - 1))) fits.add(p);
                }
                if (fits.isEmpty() || random.nextInt(100) < 8) out(player);
                else place(fits.get(random.nextInt(fits.size())));
            });
            return;
        }
        EditText field = new EditText(this);
        field.setHint("A place");
        field.setTextColor(0xffffffff);
        field.setHintTextColor(0xff8c93a5);
        field.setSingleLine();
        page.addView(field);
        button("Enter", 0xff28785d, () -> {
            String w = field.getText().toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
            String wrong = !w.matches("[a-z][a-z .'-]+[a-z]") ? "Type a place in English."
                    : used.contains(w) ? "That place was already used."
                    : !last.isEmpty() && w.charAt(0) != last.charAt(last.length() - 1) ? "Wrong first letter." : null;
            if (wrong != null) {
                Toast.makeText(this, wrong, Toast.LENGTH_SHORT).show();
                return;
            }
            boolean known = false;
            for (String p : PLACES) known |= p.equals(w);
            if (known) {
                place(w);
                return;
            }
            // The list is short, so the players decide about other places.
            new AlertDialog.Builder(this).setMessage("\"" + w + "\" is not in my list. Do the other players agree it is a real place?")
                    .setPositiveButton("Yes", (d, which) -> place(w))
                    .setNegativeButton("No", null).show();
        });
        timer(30, () -> out(player));
    }

    private void place(String w) {
        used.add(w);
        last = w;
        turn++;
        atlasTurn();
    }

    private void out(int player) {
        int current = turn % alive.size(), at = alive.indexOf(player);
        alive.remove(at);
        turn = at < current ? current - 1 : current;
        screen(names.get(player) + " is out!");
        button("Continue", 0xff28785d, this::atlasTurn);
    }

    // ---- 20 Questions ----

    private void secrets() {
        points = new int[names.size()];
        if (computer) animal();
        else keeper();
    }

    private void keeper() {
        if (turn >= names.size()) {
            results(points, "points");
            return;
        }
        int keeper = turn;
        String secret = SECRETS[random.nextInt(SECRETS.length)];
        screen("Give the phone to " + names.get(keeper));
        say("Only you look.", 17);
        button("Show my secret", 0xff28785d, () -> {
            screen("Your secret: " + secret);
            say("Keep it hidden. Answer each question with Yes or No, then count it.", 17);
            TextView used = say("Questions: 0 of 20", 20);
            int[] count = {0};
            button("Count one question", 0xff2563eb, () -> {
                if (++count[0] < 20) {
                    used.setText("Questions: " + count[0] + " of 20");
                    return;
                }
                points[keeper]++;
                done("No one guessed " + secret);
            });
            for (int i = 0; i < names.size(); i++) {
                int guesser = i;
                if (i != keeper) {
                    button(names.get(i) + " guessed it", 0xff303746, () -> {
                        points[guesser]++;
                        done(names.get(guesser) + " guessed " + secret);
                    });
                }
            }
        });
    }

    private void done(String words) {
        turn++;
        screen(words);
        button("Next", 0xff28785d, this::keeper);
    }

    private void animal() {
        String[] secret = ANIMALS[random.nextInt(ANIMALS.length)];
        screen("I am thinking of an animal");
        TextView answers = say("Tap a question, or guess.", 16);
        int[] count = {0};
        for (int i = 0; i < ASK.length; i++) {
            int which = i;
            Button b = button(ASK[i], 0xff2563eb, () -> { });
            b.setOnClickListener(v -> {
                count[0]++;
                b.setEnabled(false);
                b.setText(ASK[which] + "  " + (secret[1].charAt(which) == 'y' ? "Yes ✅" : "No ❌"));
                answers.setText("Questions used: " + count[0]);
            });
        }
        say("Your guess:", 18);
        LinearLayout row = null;
        for (int i = 0; i < ANIMALS.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                page.addView(row);
            }
            String guess = ANIMALS[i][0];
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(guess);
            b.setOnClickListener(v -> {
                count[0]++;
                if (guess.equals(secret[0])) {
                    playing = false;
                    screen("✅ It was " + guess);
                    say("You used " + count[0] + " questions and guesses.", 18);
                    again();
                } else if (count[0] >= 20) {
                    playing = false;
                    screen("It was " + secret[0]);
                    again();
                } else {
                    b.setEnabled(false);
                    answers.setText("Not " + guess + ". Questions used: " + count[0]);
                }
            });
            row.addView(b, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
    }
}
