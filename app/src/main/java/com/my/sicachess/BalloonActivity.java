package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Water Balloon Battle: menus, shop and the match screen. */
public final class BalloonActivity extends Activity {
    private static final String[] MODES = {"Island Survival · Solo", "Island Survival · Duo",
            "Island Survival · Squad", "Team Rounds 4 v 4"};
    private static final String[] LEVELS = {"Easy", "Normal", "Hard"};
    private static final String[] BOTS = {"Arun", "Banu", "Chitra", "Deepak", "Ezhil", "Farah", "Gokul",
            "Hari", "Indu", "Jeeva", "Kavi", "Latha", "Mani", "Nila", "Oviya", "Priya", "Raja", "Siva",
            "Tara", "Uma"};
    private static final int FRIEND = 0xff38bdf8, RIVAL = 0xfffb7185;

    private LinearLayout page;
    private Field field;
    private int mode, level = 1, hero = 5;
    private String myName = "You";
    private boolean playing;
    private BalloonRules.Gear gear;
    private int round, myWins, theirWins, totalSoaks;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        String saved = getSharedPreferences("party", MODE_PRIVATE).getString("names", "").split("\n", -1)[0];
        if (!saved.isEmpty()) myName = saved;
        menu();
    }

    @Override
    public void onBackPressed() {
        if (!playing) {
            super.onBackPressed();
            return;
        }
        if (field != null) field.paused = true;
        new AlertDialog.Builder(this).setMessage("Leave this match?").setCancelable(false)
                .setPositiveButton("Leave", (d, w) -> menu())
                .setNegativeButton("Stay", (d, w) -> {
                    if (field != null) field.resume();
                }).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void screen(String title) {
        field = null;
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff0c1a2b);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(12), dp(24), dp(28));
        scroll.addView(page);
        setContentView(scroll);
        say(title, 24);
    }

    private void say(String words, int size) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(0xffffffff);
        view.setPadding(0, dp(4), 0, dp(6));
        page.addView(view);
    }

    private void button(String label, int color, Runnable tap) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(0xffffffff);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(14));
        b.setBackground(shape);
        LinearLayout.LayoutParams space = new LinearLayout.LayoutParams(-1, -2);
        space.topMargin = dp(8);
        page.addView(b, space);
        b.setOnClickListener(v -> tap.run());
    }

    private void menu() {
        playing = false;
        screen("💦 Water Balloon Battle");
        EditText name = new EditText(this);
        name.setHint("Your name");
        name.setText(myName);
        name.setSingleLine();
        name.setTextColor(0xffffffff);
        name.setHintTextColor(0xff8c93a5);
        page.addView(name);
        Runnable keep = () -> {
            String typed = name.getText().toString().trim();
            myName = typed.isEmpty() ? "You" : typed;
        };
        button("📖 How to Play", 0xff2563eb, () -> HowTo.show(this, "Water Balloon Battle", HowTo.BALLOON, null));
        button("Mode: " + MODES[mode], 0xff303746, () -> {
            keep.run();
            mode = (mode + 1) % MODES.length;
            menu();
        });
        button("Computer: " + LEVELS[level], 0xff303746, () -> {
            keep.run();
            level = (level + 1) % LEVELS.length;
            menu();
        });
        button("Hero: " + BalloonRules.HEROES[hero] + " (" + BalloonRules.SKILLS[hero] + ")", 0xff7c3aed, () -> {
            keep.run();
            hero = (hero + 1) % BalloonRules.HEROES.length;
            menu();
        });
        page.addView(new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas c) {
                c.translate(getWidth() / 2f, 0);
                c.scale(getHeight() / 94f, getHeight() / 94f);
                c.translate(0, 26);
                fullBody(c, paint, hero);
            }
        }, new LinearLayout.LayoutParams(-1, dp(170)));
        say(BalloonRules.HERO_HELP[hero], 14);
        button("Start", 0xff28785d, () -> {
            keep.run();
            playing = true;
            totalSoaks = 0;
            if (mode == 3) {
                gear = new BalloonRules.Gear();
                if (hero == 4) gear.walls++;
                round = 1;
                myWins = 0;
                theirWins = 0;
                shop(gear.copy());
            } else survival();
        });
    }

    private void shop(BalloonRules.Gear before) {
        screen("Round " + round + " · Shop");
        say("Score: your team " + myWins + " – " + theirWins + " rivals. First to 4 wins.", 16);
        say("Coins: " + gear.coins, 20);
        say("You have: " + BalloonRules.THROWERS[gear.thrower] + " · Raincoat " + Math.round(gear.coat)
                + " · Towels " + gear.towels + " · Ice walls " + gear.walls + " · Bombs " + gear.bombs, 14);
        for (int i = 0; i < BalloonRules.SHOP.length; i++) {
            int item = i;
            button(BalloonRules.SHOP[i] + " — " + BalloonRules.PRICE[i], 0xff334155, () -> {
                if (gear.buy(item)) shop(before);
            });
        }
        button("Undo buying", 0xff303746, () -> {
            gear = before.copy();
            shop(before);
        });
        button("Fight!", 0xff28785d, this::teamRound);
    }

    private void survival() {
        BalloonRules rules = new BalloonRules(3600, level, true, SystemClock.uptimeMillis());
        rules.addCrates(90);
        screen("Where do you want to start?");
        String[] places = {"North beach", "Palm village", "East rocks", "Centre market",
                "South jetty", "West fort", "Lighthouse", "Fishing town"};
        float[][] spots = {{1800, 350}, {800, 850}, {3100, 1500}, {1800, 1800},
                {1500, 3250}, {400, 1900}, {3100, 500}, {2800, 2850}};
        for (int i = 0; i < places.length; i++) {
            float[] spot = spots[i];
            button(places[i], 0xff0369a1, () -> {
                int teamSize = mode == 0 ? 1 : mode == 1 ? 2 : 4;
                BalloonRules.Player me = rules.add(myName, 0, hero, true, spot[0], spot[1]);
                int bot = 0;
                for (int n = 1; n < 32; n++) {
                    int team = n / teamSize;
                    float x = me.x, y = me.y;
                    if (team > 0) {
                        double angle = team * Math.PI * 2 / (32 / teamSize - 1);
                        x = 1800 + (float) Math.cos(angle) * 1450 + n % teamSize * 25;
                        y = 1800 + (float) Math.sin(angle) * 1450;
                    }
                    rules.add(BOTS[bot++ % BOTS.length] + (bot > BOTS.length ? " 2" : ""), team, rules.random.nextInt(5), false, x, y);
                }
                fight(rules, me);
            });
        }
    }

    private void teamRound() {
        BalloonRules rules = new BalloonRules(1400, level, false, SystemClock.uptimeMillis());
        BalloonRules.Player me = rules.add(myName, 0, hero, true, 140, 700);
        me.gear = gear.copy();
        for (int i = 1; i < 8; i++) {
            int team = i < 4 ? 0 : 1;
            BalloonRules.Player p = rules.add(BOTS[i - 1], team, i % 5, false,
                    team == 0 ? 140 : 1260, 430 + (i % 4) * 180);
            for (int buys = 0; buys < round - 1; buys++) {
                p.gear.coins = 700;
                p.gear.buy(rules.random.nextInt(BalloonRules.SHOP.length));
            }
        }
        fight(rules, me);
    }

    private void fight(BalloonRules rules, BalloonRules.Player me) {
        field = new Field(this, rules, me);
        setContentView(field);
    }

    private void finished(BalloonRules rules, BalloonRules.Player me) {
        totalSoaks += me.soaks;
        boolean won = rules.winner == me.team;
        if (mode == 3) {
            if (won) myWins++;
            else theirWins++;
            gear = me.gear.copy();
            gear.coins += won ? BalloonRules.WIN_COINS : BalloonRules.LOSE_COINS;
            // Anything bought is lost if you were soaked out.
            if (me.out || me.down) {
                gear.thrower = 0;
                gear.coat = 0;
                gear.towels = 1;
                gear.walls = hero == 4 ? 3 : 2;
                gear.bombs = 1;
            }
            if (myWins < 4 && theirWins < 4) {
                screen(won ? "Your team won round " + round : "Rivals won round " + round);
                say("Your team " + myWins + " – " + theirWins + " rivals", 20);
                round++;
                button("Next round", 0xff28785d, () -> shop(gear.copy()));
                return;
            }
            won = myWins == 4;
        }
        playing = false;
        if (won) Winners.add(this, myName);
        int place = rules.teamsLeft() + 1;
        screen(won ? "🏆 " + myName + " wins!" : mode == 3 ? "The rivals win" : "Soaked! You came #" + place);
        if (mode == 3) say("Final score " + myWins + " – " + theirWins, 18);
        say("Players you soaked: " + totalSoaks, 18);
        button("Play again", 0xff28785d, this::menu);
        button("Home", 0xff303746, this::finish);
    }

    /** Head, body, arms and legs for the hero picker. */
    private static void fullBody(Canvas c, Paint paint, int hero) {
        int[] outfit = {0xff0891b2, 0xff15803d, 0xffea580c, 0xff6d28d9, 0xff374151, 0xff6b7280};
        paint.setStyle(Paint.Style.FILL);
        if (hero == 5) {
            paint.setColor(0xfffacc15);
            c.drawOval(-22, 10, 22, 60, paint);
        }
        paint.setColor(outfit[hero]);
        c.drawRoundRect(-14, 12, 14, 42, 7, 7, paint);
        c.drawRoundRect(-22, 15, -15, 38, 4, 4, paint);
        c.drawRoundRect(15, 15, 22, 38, 4, 4, paint);
        paint.setColor(0xff1f2937);
        c.drawRect(-12, 40, -2, 60, paint);
        c.drawRect(2, 40, 12, 60, paint);
        paint.setColor(0xffe5e7eb);
        c.drawRoundRect(-14, 59, -1, 65, 3, 3, paint);
        c.drawRoundRect(1, 59, 14, 65, 3, 3, paint);
        avatar(c, paint, 0, 0, hero);
        if (hero == 5) {
            // Hoodie strings and pocket, and a basketball spinning on one finger.
            paint.setColor(0xff374151);
            c.drawRect(-5, 13, -4, 26, paint);
            c.drawRect(4, 13, 5, 26, paint);
            c.drawRoundRect(-9, 29, 9, 37, 4, 4, paint);
            paint.setColor(0xff6b7280);
            c.drawRoundRect(-30, 14, -17, 21, 3, 3, paint);
            c.drawRoundRect(-31, 2, -25, 19, 3, 3, paint);
            paint.setColor(0xffc08050);
            c.drawCircle(-28, 1, 4, paint);
            c.drawRect(-29, -6, -27, 0, paint);
            paint.setColor(0xffc2611f);
            c.drawCircle(-28, -16, 10, paint);
            paint.setColor(0xff3b1d0a);
            c.drawRect(-38, -16.6f, -18, -15.4f, paint);
            c.drawRect(-28.6f, -26, -27.4f, -6, paint);
        }
    }

    /** Each hero's cartoon head: headband, helmet, cap with feather, hood or mask. */
    private static void avatar(Canvas c, Paint paint, float x, float y, int hero) {
        int[] skin = {0xffc68642, 0xffa86b3c, 0xffd99a62, 0xffb97a4a, 0xff9c6236, 0xffc08050};
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(skin[hero]);
        c.drawCircle(x, y, 13, paint);
        if (hero == 0) {
            paint.setColor(0xff1f2937);
            c.drawArc(x - 13, y - 15, x + 13, y + 11, 180, 180, true, paint);
            paint.setColor(0xff06b6d4);
            c.drawRect(x - 13, y - 8, x + 13, y - 4, paint);
        } else if (hero == 1) {
            paint.setColor(0xff16a34a);
            c.drawArc(x - 15, y - 17, x + 15, y + 11, 180, 180, true, paint);
            c.drawRect(x - 16, y - 4, x + 16, y - 1, paint);
        } else if (hero == 2) {
            paint.setColor(0xfff97316);
            c.drawArc(x - 13, y - 15, x + 13, y + 9, 180, 180, true, paint);
            c.drawRect(x, y - 5, x + 18, y - 2, paint);
            paint.setColor(0xffffffff);
            c.drawOval(x - 12, y - 22, x - 6, y - 9, paint);
        } else if (hero == 3) {
            paint.setColor(0xff7c3aed);
            c.drawArc(x - 16, y - 18, x + 16, y + 14, 150, 240, false, paint);
        } else if (hero == 5) {
            // Grey hood up, with thick black hair falling over the forehead.
            paint.setColor(0xff6b7280);
            c.drawArc(x - 18, y - 20, x + 18, y + 16, 140, 260, false, paint);
            paint.setColor(skin[hero]);
            c.drawCircle(x, y + 1, 12, paint);
            paint.setColor(0xff141010);
            c.drawArc(x - 13, y - 15, x + 13, y + 7, 180, 180, true, paint);
            c.drawOval(x - 12, y - 9, x + 3, y - 2, paint);
        } else {
            paint.setColor(0xff111827);
            c.drawArc(x - 13, y - 13, x + 13, y + 13, 10, 160, false, paint);
            c.drawArc(x - 13, y - 15, x + 13, y + 9, 180, 180, true, paint);
        }
        paint.setColor(0xff111111);
        c.drawCircle(x - 5, y + 1, 2, paint);
        c.drawCircle(x + 5, y + 1, 2, paint);
    }

    /** The match screen: draws the island and reads the thumbs. */
    private final class Field extends View {
        private final BalloonRules rules;
        private final BalloonRules.Player me;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d = getResources().getDisplayMetrics().density;
        private long last = SystemClock.uptimeMillis();
        private int stick = -1, aim = -1;
        private float stickX, stickY, moveX, moveY, aimStartX, aimStartY, aimX, aimY;
        private float ended;
        private boolean done;
        boolean paused;

        Field(Context context, BalloonRules rules, BalloonRules.Player me) {
            super(context);
            this.rules = rules;
            this.me = me;
        }

        void resume() {
            paused = false;
            last = SystemClock.uptimeMillis();
            invalidate();
        }

        @Override
        public void onWindowFocusChanged(boolean focus) {
            super.onWindowFocusChanged(focus);
            if (focus) {
                last = SystemClock.uptimeMillis();
                invalidate();
            } else {
                stick = -1;
                aim = -1;
                moveX = 0;
                moveY = 0;
            }
        }

        private float[] button(int i) {
            float w = getWidth(), h = getHeight();
            // shoot, skill, ice wall, towel, bomb
            float[][] at = {{w - 90 * d, h - 90 * d, 52 * d}, {w - 200 * d, h - 55 * d, 34 * d},
                    {w - 180 * d, h - 140 * d, 34 * d}, {w - 75 * d, h - 195 * d, 34 * d},
                    {w - 260 * d, h - 115 * d, 34 * d}};
            return at[i];
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked(), index = e.getActionIndex(), id = e.getPointerId(index);
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                float x = e.getX(index), y = e.getY(index);
                for (int i = 0; i < 5; i++) {
                    float[] b = button(i);
                    if (Math.hypot(x - b[0], y - b[1]) > b[2] * 1.15f) continue;
                    if (i == 0) {
                        aim = id;
                        aimStartX = x;
                        aimStartY = y;
                        aimX = 0;
                        aimY = 0;
                        shoot();
                    } else if (i == 1) rules.useSkill(me);
                    else if (i == 2) rules.buildWall(me);
                    else if (i == 3) rules.useTowel(me);
                    else bomb();
                    return true;
                }
                if (x < getWidth() / 2f && stick < 0) {
                    stick = id;
                    stickX = x;
                    stickY = y;
                }
            } else if (action == MotionEvent.ACTION_MOVE) {
                for (int i = 0; i < e.getPointerCount(); i++) {
                    if (e.getPointerId(i) == stick) {
                        moveX = (e.getX(i) - stickX) / (45 * d);
                        moveY = (e.getY(i) - stickY) / (45 * d);
                    } else if (e.getPointerId(i) == aim) {
                        aimX = e.getX(i) - aimStartX;
                        aimY = e.getY(i) - aimStartY;
                    }
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
                if (id == stick) {
                    stick = -1;
                    moveX = 0;
                    moveY = 0;
                } else if (id == aim) {
                    aim = -1;
                }
            } else if (action == MotionEvent.ACTION_CANCEL) {
                stick = -1;
                aim = -1;
                moveX = 0;
                moveY = 0;
            }
            return true;
        }

        /** Fires while the button is held: where you drag, or else at the nearest rival in sight. */
        private void shoot() {
            if (Math.hypot(aimX, aimY) > 25 * d) {
                rules.throwAt(me, aimX, aimY);
                return;
            }
            BalloonRules.Player best = nearest(rules.range(me) * 1.1);
            if (best != null) rules.throwAt(me, best.x - me.x, best.y - me.y);
            else rules.throwAt(me, me.aimX, me.aimY);
        }

        private void bomb() {
            BalloonRules.Player best = nearest(BalloonRules.BOMB_RANGE);
            if (best != null) rules.throwBomb(me, best.x, best.y);
            else rules.throwBomb(me, me.x + me.aimX * 250, me.y + me.aimY * 250);
        }

        private BalloonRules.Player nearest(double near) {
            BalloonRules.Player best = null;
            for (BalloonRules.Player p : rules.players) {
                double distance = Math.hypot(p.x - me.x, p.y - me.y);
                if (p.team != me.team && p.standing() && distance < near
                        && rules.canSee(me.x, me.y, p.x, p.y)) {
                    near = distance;
                    best = p;
                }
            }
            return best;
        }

        private void circle(Canvas c, float x, float y, float r, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            c.drawCircle(x, y, r, paint);
        }

        private void ring(Canvas c, float x, float y, float r, int color, float width) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setColor(color);
            c.drawCircle(x, y, r, paint);
        }

        private void rect(Canvas c, float l, float t, float r, float b, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            c.drawRect(l, t, r, b, paint);
        }

        private void text(Canvas c, String words, float x, float y, float size, int color, Paint.Align align) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setTextSize(size);
            paint.setTextAlign(align);
            c.drawText(words, x, y, paint);
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - last) / 1000f);
            last = now;
            if (!paused && hasWindowFocus()) {
                rules.move(me, moveX, moveY, dt);
                if (aim < 0 && Math.hypot(moveX, moveY) > 0.2) {
                    float length = (float) Math.hypot(moveX, moveY);
                    me.aimX = moveX / length;
                    me.aimY = moveY / length;
                }
                if (aim >= 0) shoot();
                rules.step(dt);
                // The match is over for you once your whole team is out.
                if (rules.winner != -1 || me.out && !teamAlive()) ended += dt;
            }
            draw2d(c);
            if (ended > 1.5f && !done) {
                done = true;
                post(() -> {
                    if (field == this) finished(rules, me);
                });
            } else if (!paused && hasWindowFocus() && !done) postInvalidateOnAnimation();
        }

        private boolean teamAlive() {
            for (BalloonRules.Player p : rules.players) if (p.team == me.team && p.standing()) return true;
            return false;
        }

        private BalloonRules.Player watched() {
            if (!me.out) return me;
            for (BalloonRules.Player p : rules.players) if (p.team == me.team && p.standing()) return p;
            return me;
        }

        private void draw2d(Canvas c) {
            float w = getWidth(), h = getHeight();
            BalloonRules.Player view = watched();
            float scale = h / 620f;
            c.drawColor(0xff0e7490);
            c.save();
            c.translate(w / 2, h / 2);
            c.scale(scale, scale);
            c.translate(-view.x, -view.y);
            float s = rules.size;
            rect(c, -30, -30, s + 30, s + 30, 0xffe7cf8f);
            rect(c, 30, 30, s - 30, s - 30, 0xff4d8c57);
            for (int x = 200; x < s; x += 200) {
                rect(c, x - 1, 30, x + 1, s - 30, 0x18ffffff);
                rect(c, 30, x - 1, s - 30, x + 1, 0x18ffffff);
            }
            for (BalloonRules.Box b : rules.huts) {
                rect(c, b.x, b.y, b.x + b.w, b.y + b.h, 0xff8b5e3c);
                rect(c, b.x + 8, b.y + 8, b.x + b.w - 8, b.y + b.h - 8, 0xffb7794b);
            }
            for (BalloonRules.Crate k : rules.crates) {
                rect(c, k.x - 11, k.y - 11, k.x + 11, k.y + 11, 0xfffacc15);
                text(c, k.item < 3 ? "T" : k.item == 3 ? "R" : k.item == 4 ? "+" : k.item == 5 ? "I" : "B",
                        k.x, k.y + 6, 17, 0xff3b2f00, Paint.Align.CENTER);
            }
            for (BalloonRules.Decoy k : rules.decoys) circle(c, k.x, k.y, BalloonRules.BODY, 0x99c4b5fd);
            for (BalloonRules.Player p : rules.players) {
                if (p.out) continue;
                boolean friend = p.team == me.team;
                if (p.shelter > 0) ring(c, p.x, p.y, 160, 0x66a5f3fc, 4);
                circle(c, p.x, p.y + 6, BalloonRules.BODY, 0x44000000);
                circle(c, p.x, p.y, BalloonRules.BODY, p.down ? 0xff64748b : friend ? FRIEND : RIVAL);
                paint.setStrokeWidth(7);
                paint.setColor(0xff1e293b);
                c.drawLine(p.x, p.y, p.x + p.aimX * 27, p.y + p.aimY * 27, paint);
                avatar(c, paint, p.x, p.y, p.hero);
                if (p == me) ring(c, p.x, p.y, BalloonRules.BODY + 5, 0xfffde047, 3);
                if (p.gear.coat > 0) ring(c, p.x, p.y, BalloonRules.BODY + 2, 0xfffacc15, 2);
                text(c, p.name, p.x, p.y - 30, 14, 0xffffffff, Paint.Align.CENTER);
                float share = p.down ? p.revive / BalloonRules.REVIVE_TIME : p.dry / 100;
                rect(c, p.x - 20, p.y - 26, p.x + 20, p.y - 21, 0x88000000);
                rect(c, p.x - 20, p.y - 26, p.x - 20 + 40 * share, p.y - 21, p.down ? 0xfffde047 : 0xff4ade80);
            }
            for (BalloonRules.Wall wall : rules.walls) {
                paint.setStrokeWidth(14);
                paint.setColor(0xff7dd3fc);
                c.drawLine(wall.x1, wall.y1, wall.x2, wall.y2, paint);
                paint.setStrokeWidth(4);
                paint.setColor(0xffffffff);
                c.drawLine(wall.x1, wall.y1, wall.x2, wall.y2, paint);
            }
            for (BalloonRules.Balloon b : rules.balloons) {
                circle(c, b.x, b.y, b.type == 3 ? 11 : 5, b.owner.team == me.team ? 0xff7dd3fc : 0xfff472b6);
            }
            for (BalloonRules.Bomb b : rules.bombs) {
                float t = 1 - b.fuse / BalloonRules.BOMB_TIME;
                ring(c, b.x, b.y, BalloonRules.BOMB_AREA, 0x66ffffff, 3);
                circle(c, b.fromX + (b.x - b.fromX) * t, b.fromY + (b.y - b.fromY) * t,
                        9 + (float) Math.sin(t * Math.PI) * 9, b.owner.team == me.team ? 0xff1d4ed8 : 0xffbe123c);
            }
            for (float[] burst : rules.bursts) circle(c, burst[0], burst[1], BalloonRules.BOMB_AREA, 0x8893c5fd);
            for (float[] bolt : rules.bolts) {
                // A zigzag from the sky down to the rival.
                paint.setStrokeWidth(8);
                paint.setColor(0xfffde047);
                float bx = bolt[0], by = bolt[1];
                c.drawLine(bx + 18, by - 150, bx - 12, by - 95, paint);
                c.drawLine(bx - 12, by - 95, bx + 14, by - 60, paint);
                c.drawLine(bx + 14, by - 60, bx, by, paint);
                ring(c, bx, by, 26, 0xfffde047, 4);
            }
            if (aim >= 0 && Math.hypot(aimX, aimY) > 25 * d) {
                float length = (float) Math.hypot(aimX, aimY), reach = rules.range(me);
                paint.setStrokeWidth(4);
                paint.setColor(0x99ffffff);
                c.drawLine(me.x, me.y, me.x + aimX / length * reach, me.y + aimY / length * reach, paint);
            }
            if (rules.shrinking) {
                // Rain falls everywhere outside the dry circle.
                ring(c, rules.zoneX, rules.zoneY, rules.zone + 1500, 0x553b82f6, 3000);
                ring(c, rules.zoneX, rules.zoneY, rules.zone, 0xffffffff, 4);
            }
            c.restore();
            hud(c, w, h);
        }

        private void hud(Canvas c, float w, float h) {
            int alive = 0, friends = 0, rivals = 0;
            for (BalloonRules.Player p : rules.players) {
                if (p.out) continue;
                alive++;
                if (p.team == me.team) friends++;
                else rivals++;
            }
            text(c, mode == 3 ? "Round " + round + "   " + myWins + " – " + theirWins + "   |  " + friends + " v " + rivals
                            : "Left: " + alive + "   Soaked by you: " + me.soaks,
                    w / 2, 24 * d, 16 * d, 0xffffffff, Paint.Align.CENTER);
            if (rules.shrinking && !me.out && Math.hypot(me.x - rules.zoneX, me.y - rules.zoneY) > rules.zone) {
                text(c, "☔ You are in the rain! Run to the circle", w / 2, 48 * d, 15 * d, 0xfffde047, Paint.Align.CENTER);
            }
            int first = Math.max(0, rules.news.size() - 4);
            for (int i = first; i < rules.news.size(); i++) {
                text(c, rules.news.get(i), 12 * d, (44 + (i - first) * 17) * d, 12 * d, 0xffffffff, Paint.Align.LEFT);
            }
            // Small map
            float m = 110 * d, left = w - m - 10 * d, top = 10 * d, k = m / rules.size;
            rect(c, left, top, left + m, top + m, 0xaa0f172a);
            if (rules.shrinking) {
                c.save();
                c.clipRect(left, top, left + m, top + m);
                ring(c, left + rules.zoneX * k, top + rules.zoneY * k, rules.zone * k, 0xffffffff, 2 * d);
                c.restore();
            }
            for (BalloonRules.Player p : rules.players) {
                if (!p.out && (p.team == me.team || me.echo > 0)) {
                    circle(c, left + p.x * k, top + p.y * k, 3 * d,
                            p == me ? 0xfffde047 : p.team == me.team ? FRIEND : RIVAL);
                }
            }
            if (stick >= 0) {
                ring(c, stickX, stickY, 45 * d, 0x88ffffff, 3 * d);
                float length = (float) Math.max(1, Math.hypot(moveX, moveY));
                circle(c, stickX + moveX / length * 45 * d, stickY + moveY / length * 45 * d, 20 * d, 0xaaffffff);
            } else {
                ring(c, 90 * d, h - 90 * d, 45 * d, 0x55ffffff, 3 * d);
            }
            String[] labels = {"SHOOT",
                    me.skillWait > 0 ? "" + (int) Math.ceil(me.skillWait) : BalloonRules.SKILLS[me.hero],
                    "Wall " + me.gear.walls, "Towel " + me.gear.towels, "Bomb " + me.gear.bombs};
            int[] shades = {0xcc0284c7, 0xcc7c3aed, 0xcc0891b2, 0xcc15803d, 0xccbe123c};
            for (int i = 0; i < 5; i++) {
                float[] b = button(i);
                circle(c, b[0], b[1], b[2], me.standing() ? shades[i] : 0x66475569);
                text(c, labels[i], b[0], b[1] + 4 * d, 12 * d, 0xffffffff, Paint.Align.CENTER);
            }
            text(c, BalloonRules.THROWERS[me.gear.thrower] + "   Dry " + Math.round(me.dry)
                            + (me.gear.coat > 0 ? "   Coat " + Math.round(me.gear.coat) : ""),
                    w / 2, h - 14 * d, 14 * d, 0xffffffff, Paint.Align.CENTER);
            String middle = me.out ? "You are out — watching your team"
                    : me.down ? "Down! Crawl to a friend" : me.towel > 0 ? "Drying…" : "";
            if (rules.winner != -1) middle = rules.winner == me.team ? "SPLASH VICTORY!" : "Your team is soaked";
            text(c, middle, w / 2, h / 2 - 60 * d, 22 * d, 0xffffffff, Paint.Align.CENTER);
        }
    }
}
