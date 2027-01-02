package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Squad Battle: menus, shop and the match screen. */
public final class BattleActivity extends Activity {
    private static final String[] MODES = {"Team Rounds 4 v 4", "Island · Squad", "Island · Duo", "Island · Solo"};
    private static final String[] LEVELS = {"Easy", "Normal", "Hard"};
    private static final String ME = "Akhilesh";
    private static final String[] SQUAD = {"Ajith", "Vijay", "Surya"};
    private static final String[] RIVALS = {"Puyal", "Kaaval", "Kazhugu", "Maayan", "Nizhal"};
    private static final int FRIEND = 0xff38bdf8, RIVAL = 0xfff43f5e;
    private static final int PICK_PHOTO = 7;
    private static final int TEAM_SIZE_MAP = 1400, ISLAND = 3600;

    private LinearLayout page;
    private Field field;
    private BattleSounds sounds;
    private Bitmap photo;
    private CountDownTimer buyClock;
    private int mode, level = 1;
    private boolean playing;
    private BattleRules.Gear gear;
    private int round, myWins, theirWins;
    private final int[] kills = new int[4];

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        sounds = new BattleSounds();
        File saved = photoFile();
        if (saved.exists()) photo = BitmapFactory.decodeFile(saved.getPath());
        menu();
    }

    @Override
    protected void onDestroy() {
        stopBuyClock();
        sounds.release();
        super.onDestroy();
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

    private File photoFile() {
        return new File(getFilesDir(), "akhilesh-photo.png");
    }

    /** The picked picture stays in the app on this phone. */
    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_PHOTO || result != RESULT_OK || data == null || data.getData() == null) return;
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                BitmapFactory.decodeStream(in, null, options);
            }
            options.inSampleSize = Math.max(1, Math.min(options.outWidth, options.outHeight) / 256);
            options.inJustDecodeBounds = false;
            Bitmap full;
            try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                full = BitmapFactory.decodeStream(in, null, options);
            }
            if (full == null) throw new IOException("not a picture");
            int side = Math.min(full.getWidth(), full.getHeight());
            // The face is usually in the upper part of a tall picture.
            Bitmap square = Bitmap.createBitmap(full, (full.getWidth() - side) / 2,
                    (full.getHeight() - side) / 4, side, side);
            photo = Bitmap.createScaledBitmap(square, 192, 192, true);
            try (FileOutputStream out = new FileOutputStream(photoFile())) {
                photo.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
        } catch (IOException | RuntimeException e) {
            Toast.makeText(this, "That picture could not be opened.", Toast.LENGTH_SHORT).show();
        }
        menu();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void screen(String title) {
        stopBuyClock();
        field = null;
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xff0f1522);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(32), dp(12), dp(32), dp(28));
        scroll.addView(page);
        setContentView(scroll);
        say(title, 24);
    }

    private TextView say(String words, int size) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(0xffffffff);
        view.setPadding(0, dp(3), 0, dp(5));
        page.addView(view);
        return view;
    }

    private Button button(String label, int color, Runnable tap) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(0xffffffff);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(12));
        b.setBackground(shape);
        LinearLayout.LayoutParams space = new LinearLayout.LayoutParams(-1, -2);
        space.topMargin = dp(7);
        page.addView(b, space);
        b.setOnClickListener(v -> tap.run());
        return b;
    }

    private void menu() {
        playing = false;
        screen("🎯 Squad Battle");
        page.addView(new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas c) {
                String[] names = {ME, SQUAD[0], SQUAD[1], SQUAD[2]};
                float each = getWidth() / 4f, r = Math.min(each * 0.3f, getHeight() * 0.32f);
                for (int i = 0; i < 4; i++) {
                    float x = each * i + each / 2;
                    portrait(c, paint, x, r + 4, r, i);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setColor(0xffffffff);
                    paint.setTextSize(dp(14));
                    c.drawText(names[i], x, getHeight() - dp(20), paint);
                    paint.setColor(0xfffacc15);
                    paint.setTextSize(dp(11));
                    c.drawText(BattleRules.POWERS[i], x, getHeight() - dp(5), paint);
                }
            }
        }, new LinearLayout.LayoutParams(-1, dp(140)));
        say("Your power, " + BattleRules.POWERS[0] + ": " + BattleRules.POWER_HELP[0], 14);
        button("▶ Start", 0xffdc2626, this::startMatch);
        button("Mode: " + MODES[mode], 0xff334155, () -> {
            mode = (mode + 1) % MODES.length;
            menu();
        });
        button("Computer: " + LEVELS[level], 0xff334155, () -> {
            level = (level + 1) % LEVELS.length;
            menu();
        });
        button("📷 Photo for Akhilesh (stays on this phone)", 0xff334155, () -> {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
            pick.setType("image/*");
            try {
                startActivityForResult(pick, PICK_PHOTO);
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "No gallery app found.", Toast.LENGTH_SHORT).show();
            }
        });
        if (photo != null) button("Remove photo", 0xff334155, () -> {
            photoFile().delete();
            photo = null;
            menu();
        });
        button("📖 How to Play", 0xff2563eb, () -> HowTo.show(this, "Squad Battle", HowTo.BATTLE, null));
    }

    /** A head and shoulders badge. Akhilesh may use his own photo. */
    private void portrait(Canvas c, Paint paint, float x, float y, float r, int who) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xff1e293b);
        c.drawCircle(x, y, r, paint);
        if (who == 0 && photo != null) {
            Path round = new Path();
            round.addCircle(x, y, r - 2, Path.Direction.CW);
            c.save();
            c.clipPath(round);
            c.drawBitmap(photo, null, new RectF(x - r, y - r, x + r, y + r), paint);
            c.restore();
        } else {
            int[] skin = {0xffc08050, 0xffb97a4a, 0xffd99a62, 0xffa86b3c};
            int[] cloth = {0xff6b7280, 0xff1d4ed8, 0xffea580c, 0xff15803d};
            float u = r / 20;
            paint.setColor(cloth[who]);
            c.drawArc(x - 15 * u, y + 7 * u, x + 15 * u, y + 30 * u, 180, 180, true, paint);
            if (who == 0) {
                // Akhilesh wears his grey hood.
                c.drawCircle(x, y - u, 14 * u, paint);
            }
            paint.setColor(skin[who]);
            c.drawCircle(x, y, 10 * u, paint);
            paint.setColor(0xff171212);
            c.drawArc(x - 11 * u, y - 13 * u, x + 11 * u, y + 5 * u, 180, 180, true, paint);
            if (who == 1) {
                paint.setColor(0xff60a5fa);
                c.drawArc(x - 12 * u, y - 14 * u, x + 12 * u, y + 2 * u, 180, 180, true, paint);
            } else if (who == 2) {
                paint.setColor(0xfff97316);
                c.drawRect(x - 11 * u, y - 7 * u, x + 11 * u, y - 4 * u, paint);
            } else if (who == 3) {
                c.drawCircle(x - 6 * u, y - 11 * u, 5 * u, paint);
                c.drawCircle(x + 2 * u, y - 12 * u, 6 * u, paint);
            }
            paint.setColor(0xff111111);
            c.drawCircle(x - 4 * u, y, 1.6f * u, paint);
            c.drawCircle(x + 4 * u, y, 1.6f * u, paint);
            c.drawRect(x - 3 * u, y + 5 * u, x + 3 * u, y + 6 * u, paint);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(r / 10);
        paint.setColor(FRIEND);
        c.drawCircle(x, y, r, paint);
    }

    private void startMatch() {
        playing = true;
        for (int i = 0; i < kills.length; i++) kills[i] = 0;
        if (mode == 0) {
            gear = new BattleRules.Gear();
            round = 1;
            myWins = 0;
            theirWins = 0;
            shop(gear.copy(), 20);
        } else island();
    }

    private void stopBuyClock() {
        if (buyClock != null) buyClock.cancel();
        buyClock = null;
    }

    /** The buy phase. The round starts by itself when the time is up. */
    private void shop(BattleRules.Gear before, int seconds) {
        screen("Round " + round + "   ·   " + myWins + " – " + theirWins);
        TextView left = say("", 16);
        say("Coins: " + gear.coins + "   Gun: " + BattleRules.GUNS[gear.gun] + "   Vest " + Math.round(gear.vest)
                + "   Medkit " + gear.medkits + "   Ice walls " + gear.walls + "   Frag " + gear.grenades, 14);
        button("Fight!", 0xffdc2626, this::teamRound);
        int[] remaining = {seconds};
        for (int i = 0; i < BattleRules.SHOP.length; i++) {
            int item = i;
            button(BattleRules.SHOP[i] + " — " + BattleRules.PRICE[i], 0xff334155, () -> {
                if (gear.buy(item)) shop(before, remaining[0]);
            });
        }
        button("Undo buying", 0xff1f2937, () -> {
            gear = before.copy();
            shop(before, remaining[0]);
        });
        buyClock = new CountDownTimer(seconds * 1000L, 250) {
            @Override public void onTick(long ms) {
                remaining[0] = (int) ((ms + 999) / 1000);
                left.setText("Buy time: " + remaining[0] + " s");
            }
            @Override public void onFinish() {
                buyClock = null;
                teamRound();
            }
        }.start();
    }

    private void teamRound() {
        stopBuyClock();
        BattleRules rules = new BattleRules(TEAM_SIZE_MAP, level, 30, 60, SystemClock.uptimeMillis());
        BattleRules.Player me = rules.add(ME, 0, 0, true, 140, 700);
        rules.equip(me, gear.copy());
        for (int i = 1; i < 8; i++) {
            int team = i < 4 ? 0 : 1;
            BattleRules.Player p = rules.add(team == 0 ? SQUAD[i - 1] : RIVALS[i - 4], team, i % 4, false,
                    team == 0 ? 140 : 1260, 430 + (i % 4) * 180);
            BattleRules.Gear g = new BattleRules.Gear();
            g.gun = rules.random.nextInt(round > 1 ? 3 : 2);
            if (round > 2) g.vest = 100;
            rules.equip(p, g);
            p.powerWait = 5;
        }
        fight(rules, me);
    }

    private void island() {
        BattleRules rules = new BattleRules(ISLAND, level, 30, 240, SystemClock.uptimeMillis());
        rules.addCrates(90);
        screen("Where do you want to land?");
        String[] places = {"North beach", "Palm village", "East rocks", "Centre market", "South jetty", "West fort"};
        float[][] spots = {{1800, 350}, {800, 850}, {3100, 1500}, {1800, 1800}, {1500, 3250}, {400, 1900}};
        for (int i = 0; i < places.length; i++) {
            float[] spot = spots[i];
            button(places[i], 0xff0369a1, () -> {
                int teamSize = mode == 1 ? 4 : mode == 2 ? 2 : 1;
                BattleRules.Player me = rules.add(ME, 0, 0, true, spot[0], spot[1]);
                int rival = 0;
                for (int n = 1; n < 32; n++) {
                    int team = n / teamSize;
                    float x = me.x, y = me.y;
                    if (team > 0) {
                        double angle = team * Math.PI * 2 / (32 / teamSize - 1);
                        x = ISLAND / 2f + (float) Math.cos(angle) * 1450 + n % teamSize * 25;
                        y = ISLAND / 2f + (float) Math.sin(angle) * 1450;
                    }
                    String name = n <= 3 ? SQUAD[n - 1]
                            : rival < RIVALS.length ? RIVALS[rival++] : "Rival " + (++rival - RIVALS.length);
                    BattleRules.Player p = rules.add(name, team, n % 4, false, x, y);
                    p.powerWait = 8;
                }
                fight(rules, me);
            });
        }
    }

    private void fight(BattleRules rules, BattleRules.Player me) {
        field = new Field(this, rules, me);
        setContentView(field);
    }

    private void scoreboard(BattleRules rules) {
        say("Eliminations", 18);
        for (BattleRules.Player p : rules.players) {
            if (rules.players.size() > 8 && p.team != 0 && p.kills == 0) continue;
            say((p.team == 0 ? "🔵 " : "🔴 ") + p.name + "   " + p.kills + (p.out ? "   (out)" : ""), 15);
        }
    }

    private void finished(BattleRules rules, BattleRules.Player me) {
        boolean won = rules.winner == me.team;
        if (mode == 0) {
            if (won) myWins++;
            else theirWins++;
            for (int i = 0; i < 4; i++) kills[i] += rules.players.get(i).kills;
            gear = me.gear.copy();
            gear.coins += won ? BattleRules.WIN_COINS : BattleRules.LOSE_COINS;
            // Bought things are lost if you were knocked out.
            if (me.out || me.down) {
                gear.gun = 0;
                gear.vest = 0;
                gear.medkits = 2;
                gear.walls = 3;
                gear.grenades = 1;
            }
            if (myWins < 4 && theirWins < 4) {
                screen((won ? "Your squad won round " : "Rivals won round ") + round + "   ·   " + myWins + " – " + theirWins);
                round++;
                button("Next round", 0xffdc2626, () -> shop(gear.copy(), 20));
                scoreboard(rules);
                return;
            }
            won = myWins == 4;
        }
        playing = false;
        if (won) Winners.add(this, ME);
        screen(won ? "🏆 VICTORY! " + ME + "'s squad wins" : mode == 0 ? "The rivals win" : ME + " came #" + (rules.teamsLeft() + 1));
        button("Play again", 0xffdc2626, this::menu);
        button("Home", 0xff334155, this::finish);
        if (mode == 0) {
            int best = 0;
            for (int i = 1; i < 4; i++) if (kills[i] > kills[best]) best = i;
            say("Score " + myWins + " – " + theirWins, 18);
            say("MVP: " + rules.players.get(best).name + " with " + kills[best] + " eliminations", 18);
        } else scoreboard(rules);
    }

    /** The match screen: draws the world and reads the thumbs. */
    private final class Field extends View {
        private static final int FIRE = 0, POWER = 1, WALL = 2, MEDKIT = 3, GRENADE = 4, RELOAD = 5;
        private final BattleRules rules;
        private final BattleRules.Player me;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d = getResources().getDisplayMetrics().density;
        private final float[][] buttons = new float[6][3];
        private long last = SystemClock.uptimeMillis();
        private int stick = -1, aim = -1;
        private float stickX, stickY, moveX, moveY, aimStartX, aimStartY, aimX, aimY;
        private float ended;
        private boolean done;
        boolean paused;

        Field(Context context, BattleRules rules, BattleRules.Player me) {
            super(context);
            this.rules = rules;
            this.me = me;
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            // Each button has its own place: x and y from the bottom right corner, then radius.
            float[][] at = {{78, 82, 40}, {168, 46, 27}, {160, 116, 27}, {98, 170, 27}, {34, 170, 27}, {230, 78, 22}};
            for (int i = 0; i < at.length; i++) {
                buttons[i][0] = w - at[i][0] * d;
                buttons[i][1] = h - at[i][1] * d;
                buttons[i][2] = at[i][2] * d;
            }
        }

        void resume() {
            paused = false;
            last = SystemClock.uptimeMillis();
            invalidate();
        }

        private void release() {
            stick = -1;
            aim = -1;
            moveX = 0;
            moveY = 0;
        }

        @Override
        public void onWindowFocusChanged(boolean focus) {
            super.onWindowFocusChanged(focus);
            if (focus) {
                last = SystemClock.uptimeMillis();
                invalidate();
            } else release();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int action = e.getActionMasked(), index = e.getActionIndex(), id = e.getPointerId(index);
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                float x = e.getX(index), y = e.getY(index);
                for (int i = 0; i < buttons.length; i++) {
                    float[] b = buttons[i];
                    if (Math.hypot(x - b[0], y - b[1]) > b[2] + 5 * d) continue;
                    if (i == FIRE && me.down) {
                        rules.reviveSelf(me);
                    } else if (i == FIRE) {
                        aim = id;
                        aimStartX = x;
                        aimStartY = y;
                        aimX = 0;
                        aimY = 0;
                        fire();
                    } else if (i == POWER) rules.usePower(me);
                    else if (i == WALL) rules.buildWall(me);
                    else if (i == MEDKIT) rules.useMedkit(me);
                    else if (i == GRENADE) grenade();
                    else rules.reload(me);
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
                        moveX = (e.getX(i) - stickX) / (40 * d);
                        moveY = (e.getY(i) - stickY) / (40 * d);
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
                } else if (id == aim) aim = -1;
            } else if (action == MotionEvent.ACTION_CANCEL) release();
            return true;
        }

        /** Fires while held: where you drag, or else at the nearest enemy in sight. */
        private void fire() {
            if (Math.hypot(aimX, aimY) > 18 * d) {
                rules.shoot(me, aimX, aimY);
                return;
            }
            BattleRules.Player target = nearest(BattleRules.RANGE[me.gear.gun]);
            if (target != null) rules.shoot(me, target.x - me.x, target.y - me.y);
            else rules.shoot(me, me.aimX, me.aimY);
        }

        private void grenade() {
            BattleRules.Player target = nearest(BattleRules.GRENADE_RANGE);
            if (target != null) rules.throwGrenade(me, target.x, target.y);
            else rules.throwGrenade(me, me.x + me.aimX * 250, me.y + me.aimY * 250);
        }

        private BattleRules.Player nearest(float reach) {
            BattleRules.Player best = null;
            double near = reach;
            for (BattleRules.Player p : rules.players) {
                if (p.team == me.team || p.out) continue;
                double distance = Math.hypot(p.x - me.x, p.y - me.y) + (p.down ? 300 : 0);
                if (distance < near && rules.canSee(me.x, me.y, p.x, p.y)) {
                    near = distance;
                    best = p;
                }
            }
            return best;
        }

        private void fill(int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
        }

        private void stroke(int color, float width) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setColor(color);
        }

        private void text(Canvas c, String words, float x, float y, float size, int color, Paint.Align align) {
            fill(color);
            paint.setTextSize(size);
            paint.setTextAlign(align);
            c.drawText(words, x, y, paint);
        }

        private void bar(Canvas c, float x, float y, float wide, float high, float share, int color) {
            fill(0xaa000000);
            c.drawRect(x, y, x + wide, y + high, paint);
            fill(color);
            c.drawRect(x, y, x + wide * Math.max(0, Math.min(1, share)), y + high, paint);
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - last) / 1000f);
            last = now;
            boolean running = !paused && hasWindowFocus();
            if (running) {
                rules.move(me, moveX, moveY, dt);
                if (aim < 0 && Math.hypot(moveX, moveY) > 0.2) {
                    float length = (float) Math.hypot(moveX, moveY);
                    me.aimX = moveX / length;
                    me.aimY = moveY / length;
                }
                if (aim >= 0) fire();
                rules.step(dt);
                sounds.play(rules.sounds);
                rules.sounds = 0;
                if (rules.winner != -1 || me.out && !squadAlive()) ended += dt;
            }
            world(c);
            hud(c, getWidth(), getHeight());
            if (ended > 1.5f && !done) {
                done = true;
                post(() -> {
                    if (field == this) finished(rules, me);
                });
            } else if (running && !done) postInvalidateOnAnimation();
        }

        private boolean squadAlive() {
            for (BattleRules.Player p : rules.players) if (p.team == me.team && p.standing()) return true;
            return false;
        }

        private BattleRules.Player watched() {
            if (!me.out) return me;
            for (BattleRules.Player p : rules.players) if (p.team == me.team && p.standing()) return p;
            return me;
        }

        /** A person seen from above: shadow, feet, shoulders, arms, gun and head, facing the aim. */
        private void person(Canvas c, BattleRules.Player p) {
            boolean friend = p.team == me.team;
            int who = p == me ? 0 : friend && p.name.equals(SQUAD[0]) ? 1
                    : friend && p.name.equals(SQUAD[1]) ? 2 : friend && p.name.equals(SQUAD[2]) ? 3 : -1;
            fill(0x55000000);
            c.drawOval(p.x - 19, p.y - 10, p.x + 23, p.y + 24, paint);
            stroke(friend ? FRIEND : RIVAL, 3);
            c.drawCircle(p.x, p.y, BattleRules.BODY + 4, paint);
            c.save();
            c.translate(p.x, p.y);
            c.rotate((float) Math.toDegrees(Math.atan2(p.aimY, p.aimX)));
            if (p.down) c.scale(1.25f, 0.75f);
            float step = (float) Math.sin(p.walk / 9) * 9;
            fill(0xff111827);
            c.drawRoundRect(-8 + step, -11, 8 + step, -3, 4, 4, paint);
            c.drawRoundRect(-8 - step, 3, 8 - step, 11, 4, 4, paint);
            int[] cloth = {0xff6b7280, 0xff1d4ed8, 0xffea580c, 0xff15803d};
            int shirt = p.hurt > 0 ? 0xffffffff : who >= 0 ? cloth[who] : friend ? 0xff0e7490 : 0xff9f1239;
            fill(shirt);
            c.drawRoundRect(-10, -17, 6, 17, 8, 8, paint);
            stroke(shirt, 6);
            c.drawLine(-2, -13, 12, -3, paint);
            c.drawLine(-2, 13, 18, 4, paint);
            if (!p.down) {
                float[] longs = {24, 32, 28, 40};
                int gun = p.gear.gun;
                fill(0xff0b0f19);
                c.drawRect(6, -3, 6 + longs[gun], 3, paint);
                fill(gun == 1 ? 0xff92400e : 0xff475569);
                c.drawRect(8, -4, 18, 4, paint);
                if (gun == 0 || gun == 1) c.drawRect(15, 3, 20, 10, paint);
                if (gun == 3) c.drawRect(14, -7, 27, -3, paint);
                if (p.flash > 0) {
                    fill(0xfffde047);
                    c.drawCircle(10 + longs[gun], 0, 7, paint);
                    fill(0xffffffff);
                    c.drawCircle(9 + longs[gun], 0, 3, paint);
                }
            }
            fill(0xffb97a4a);
            c.drawCircle(13, -3, 3.5f, paint);
            c.drawCircle(17, 3, 3.5f, paint);
            fill(who == 0 ? 0xff9ca3af : who == 1 ? 0xff60a5fa : who == 2 ? 0xfff97316 : who == 3 ? 0xff171212
                    : friend ? 0xff155e75 : 0xff450a0a);
            c.drawCircle(-1, 0, 10, paint);
            // Hair or face peeks out at the front.
            fill(0xff171212);
            c.drawArc(-9, -8, 9, 8, -65, 130, true, paint);
            c.restore();
            if (p == me) {
                stroke(0xfffde047, 2);
                c.drawCircle(p.x, p.y, BattleRules.BODY + 9, paint);
                if (photo != null) portrait(c, paint, p.x, p.y - 62, 15, 0);
            }
            if (p.stun > 0) text(c, "⚡", p.x + 22, p.y, 18, 0xfffacc15, Paint.Align.CENTER);
            text(c, p.name, p.x, p.y - 32, 13, friend ? 0xffbae6fd : 0xfffecdd3, Paint.Align.CENTER);
            if (p.down) {
                bar(c, p.x - 22, p.y - 29, 44, 5, p.downHp / BattleRules.DOWN_HP, 0xfffb923c);
                if (p.revive > 0) bar(c, p.x - 22, p.y - 23, 44, 4, p.revive / BattleRules.REVIVE_TIME, 0xfffde047);
            } else {
                bar(c, p.x - 22, p.y - 29, 44, 5, p.hp / BattleRules.HP, friend ? 0xff4ade80 : 0xfff87171);
                if (p.gear.vest > 0) bar(c, p.x - 22, p.y - 23, 44, 3, p.gear.vest / 100, 0xffe2e8f0);
            }
        }

        private void world(Canvas c) {
            float w = getWidth(), h = getHeight(), s = rules.size;
            BattleRules.Player view = watched();
            float scale = h / 560f;
            c.drawColor(0xff0b4f6c);
            c.save();
            c.translate(w / 2, h / 2);
            c.scale(scale, scale);
            c.translate(-view.x, -view.y);
            float seeX = w / 2 / scale + 100, seeY = h / 2 / scale + 100;
            fill(0xffd6bd82);
            c.drawRect(-30, -30, s + 30, s + 30, paint);
            fill(0xff47704c);
            c.drawRect(30, 30, s - 30, s - 30, paint);
            fill(0x14000000);
            for (int x = 100; x < s; x += 200) {
                for (int y = 100; y < s; y += 200) {
                    if (Math.abs(x - view.x) < seeX && Math.abs(y - view.y) < seeY) c.drawRect(x, y, x + 100, y + 100, paint);
                }
            }
            for (BattleRules.Box b : rules.huts) {
                if (Math.abs(b.x - view.x) > seeX + 150 || Math.abs(b.y - view.y) > seeY + 150) continue;
                fill(0x55000000);
                c.drawRect(b.x + 10, b.y + 12, b.x + b.w + 10, b.y + b.h + 12, paint);
                fill(0xff78716c);
                c.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, paint);
                fill(0xff9a3412);
                c.drawRect(b.x + 7, b.y + 7, b.x + b.w - 7, b.y + b.h - 7, paint);
                fill(0xffc2410c);
                c.drawRect(b.x + 7, b.y + 7, b.x + b.w - 7, b.y + b.h / 2, paint);
            }
            for (BattleRules.Crate k : rules.crates) {
                if (Math.abs(k.x - view.x) > seeX || Math.abs(k.y - view.y) > seeY) continue;
                fill(0xff854d0e);
                c.drawRect(k.x - 13, k.y - 11, k.x + 13, k.y + 11, paint);
                text(c, BattleRules.SHOP[k.item].split(" ")[0], k.x, k.y - 15, 11, 0xfffde68a, Paint.Align.CENTER);
            }
            for (BattleRules.Player p : rules.players) {
                if (!p.out && Math.abs(p.x - view.x) < seeX && Math.abs(p.y - view.y) < seeY) person(c, p);
            }
            for (BattleRules.Wall wall : rules.walls) {
                stroke(0xcc38bdf8, 16);
                c.drawLine(wall.x1, wall.y1, wall.x2, wall.y2, paint);
                stroke(0xffe0f2fe, 5);
                c.drawLine(wall.x1, wall.y1, wall.x2, wall.y2, paint);
            }
            for (BattleRules.Grenade g : rules.grenades) {
                float t = 1 - g.fuse / BattleRules.GRENADE_TIME;
                stroke(0x88f87171, 3);
                c.drawCircle(g.x, g.y, BattleRules.GRENADE_AREA, paint);
                fill(0xff14532d);
                c.drawCircle(g.fromX + (g.x - g.fromX) * t, g.fromY + (g.y - g.fromY) * t,
                        7 + (float) Math.sin(t * Math.PI) * 8, paint);
            }
            for (BattleRules.Effect e : rules.effects) effect(c, e);
            if (aim >= 0 && Math.hypot(aimX, aimY) > 18 * d) {
                float length = (float) Math.hypot(aimX, aimY), reach = BattleRules.RANGE[me.gear.gun];
                stroke(0x66ffffff, 3);
                c.drawLine(me.x, me.y, me.x + aimX / length * reach, me.y + aimY / length * reach, paint);
            }
            // Outside the circle is the danger zone.
            stroke(0x556366f1, 3000);
            c.drawCircle(s / 2, s / 2, rules.zone + 1500, paint);
            stroke(0xffffffff, 4);
            c.drawCircle(s / 2, s / 2, rules.zone, paint);
            c.restore();
        }

        private void effect(Canvas c, BattleRules.Effect e) {
            if (e.kind == BattleRules.Effect.TRACER) {
                stroke(0xfffde68a, 3);
                c.drawLine(e.x, e.y, e.x2, e.y2, paint);
            } else if (e.kind == BattleRules.Effect.NUMBER) {
                text(c, "" + e.value, e.x, e.y - (0.7f - e.life) * 40, e.head ? 24 : 18,
                        e.head ? 0xffef4444 : e.mine ? 0xfffde047 : 0xffffffff, Paint.Align.CENTER);
            } else if (e.kind == BattleRules.Effect.BOLT) {
                for (int layer = 0; layer < 2; layer++) {
                    stroke(layer == 0 ? 0xfffacc15 : 0xffffffff, layer == 0 ? 11 : 4);
                    float px = e.x + 18, py = e.y - 240;
                    for (int part = 1; part <= 6; part++) {
                        float nx = part == 6 ? e.x : e.x + (part % 2 == 0 ? 20 : -20);
                        float ny = e.y - 240 + part * 40;
                        c.drawLine(px, py, nx, ny, paint);
                        px = nx;
                        py = ny;
                    }
                }
                fill(0x66fde047);
                c.drawCircle(e.x, e.y, 45, paint);
            } else if (e.kind == BattleRules.Effect.FIRE) {
                float r = 220 * (1 - e.life / 0.6f);
                stroke(0xffea580c, 22);
                c.drawCircle(e.x, e.y, r, paint);
                stroke(0xfffde047, 8);
                c.drawCircle(e.x, e.y, r, paint);
            } else {
                fill(0xaafb923c);
                c.drawCircle(e.x, e.y, BattleRules.GRENADE_AREA, paint);
                fill(0xccfef08a);
                c.drawCircle(e.x, e.y, BattleRules.GRENADE_AREA / 2, paint);
            }
        }

        private void hud(Canvas c, float w, float h) {
            int friends = 0, enemies = 0;
            for (BattleRules.Player p : rules.players) {
                if (p.out) continue;
                if (p.team == me.team) friends++;
                else enemies++;
            }
            fill(0xaa0f172a);
            c.drawRoundRect(w / 2 - 110 * d, 6 * d, w / 2 + 110 * d, 32 * d, 8 * d, 8 * d, paint);
            text(c, mode == 0 ? friends + "   ·   " + myWins + " – " + theirWins + "   ·   " + enemies
                            : "Alive " + (friends + enemies) + "   ·   Eliminations " + me.kills,
                    w / 2, 25 * d, 15 * d, 0xffffffff, Paint.Align.CENTER);
            // Squad health on the left.
            int row = 0;
            for (BattleRules.Player p : rules.players) {
                if (p.team != me.team || row >= 4) continue;
                float y = (10 + row++ * 22) * d;
                text(c, p.name, 10 * d, y + 9 * d, 11 * d, p.out ? 0xff64748b : 0xffffffff, Paint.Align.LEFT);
                bar(c, 10 * d, y + 12 * d, 80 * d, 5 * d, p.out ? 0 : p.down ? p.downHp / BattleRules.DOWN_HP
                        : p.hp / BattleRules.HP, p.down ? 0xfffb923c : 0xff4ade80);
            }
            int first = Math.max(0, rules.feed.size() - 4);
            for (int i = first; i < rules.feed.size(); i++) {
                text(c, rules.feed.get(i), 10 * d, (112 + (i - first) * 15) * d, 11 * d, 0xffffffff, Paint.Align.LEFT);
            }
            map(c, w);
            if (rules.hitMarker > 0) {
                stroke(0xffffffff, 2 * d);
                float x = w / 2, y = h / 2 - 30 * d, a = 5 * d, b = 11 * d;
                c.drawLine(x - b, y - b, x - a, y - a, paint);
                c.drawLine(x + b, y - b, x + a, y - a, paint);
                c.drawLine(x - b, y + b, x - a, y + a, paint);
                c.drawLine(x + b, y + b, x + a, y + a, paint);
            }
            if (stick >= 0) {
                stroke(0x88ffffff, 2 * d);
                c.drawCircle(stickX, stickY, 40 * d, paint);
                float length = (float) Math.max(1, Math.hypot(moveX, moveY));
                fill(0xaaffffff);
                c.drawCircle(stickX + moveX / length * 40 * d, stickY + moveY / length * 40 * d, 17 * d, paint);
            } else {
                stroke(0x55ffffff, 2 * d);
                c.drawCircle(80 * d, h - 80 * d, 40 * d, paint);
            }
            if (me.down) {
                float[] b = buttons[FIRE];
                boolean ready = !me.selfUsed;
                fill(ready ? 0xee16a34a : 0x88475569);
                c.drawCircle(b[0], b[1], b[2], paint);
                text(c, ready ? "REVIVE" : me.selfRevive > 0 ? "" + (int) Math.ceil(me.selfRevive) : "USED",
                        b[0], b[1] + 5 * d, 13 * d, 0xffffffff, Paint.Align.CENTER);
            } else button(c, FIRE, "FIRE", "", 0xbbdc2626);
            button(c, POWER, me.powerWait > 0 ? "" + (int) Math.ceil(me.powerWait) : "POWER", "",
                    me.powerWait > 0 ? 0x88475569 : 0xddca8a04);
            button(c, WALL, "Ice", "" + me.gear.walls, 0xbb0284c7);
            button(c, MEDKIT, "Medkit", "" + me.gear.medkits, 0xbb15803d);
            button(c, GRENADE, "Frag", "" + me.gear.grenades, 0xbb4d7c0f);
            button(c, RELOAD, "⟳", "", 0xbb334155);
            // Health and ammo at the bottom centre.
            float left = w / 2 - 90 * d;
            bar(c, left, h - 22 * d, 180 * d, 11 * d, me.hp / BattleRules.HP, me.hp > 70 ? 0xff4ade80 : 0xfff87171);
            text(c, "HP " + Math.round(me.hp) + (me.gear.vest > 0 ? "   Vest " + Math.round(me.gear.vest) : ""),
                    w / 2, h - 13 * d, 10 * d, 0xff000000, Paint.Align.CENTER);
            text(c, BattleRules.GUNS[me.gear.gun] + "   " + (me.reload > 0 ? "Reloading…"
                            : me.ammo + " / " + BattleRules.MAGAZINE[me.gear.gun]),
                    w / 2, h - 29 * d, 13 * d, 0xffffffff, Paint.Align.CENTER);
            String middle = me.out ? "You are out — watching your squad" : me.down ? (me.selfRevive > 0 ? "Getting up…" : "Knocked! " + (int) Math.ceil(me.downLeft)
                    + " s — tap REVIVE or crawl to a friend")
                    : me.stun > 0 ? "Stunned!" : me.medkit > 0 ? "Using medkit…" : me.focus > 0 ? "EAGLE FOCUS" : "";
            if (Math.hypot(me.x - rules.size / 2, me.y - rules.size / 2) > rules.zone && !me.out) {
                middle = "Outside the zone! Run to the circle";
            }
            if (rules.winner != -1) middle = rules.winner == me.team ? "VICTORY!" : "Your squad is out";
            text(c, middle, w / 2, 56 * d, 17 * d, 0xfffde047, Paint.Align.CENTER);
        }

        private void button(Canvas c, int which, String label, String count, int color) {
            float[] b = buttons[which];
            fill(me.standing() ? color : 0x66475569);
            c.drawCircle(b[0], b[1], b[2], paint);
            stroke(0x88ffffff, 1.5f * d);
            c.drawCircle(b[0], b[1], b[2], paint);
            text(c, label, b[0], b[1] + (count.isEmpty() ? 4 : 0) * d, 11 * d, 0xffffffff, Paint.Align.CENTER);
            if (!count.isEmpty()) text(c, count, b[0], b[1] + 13 * d, 12 * d, 0xffffffff, Paint.Align.CENTER);
        }

        private void map(Canvas c, float w) {
            float m = 88 * d, left = w - m - 8 * d, top = 8 * d, k = m / rules.size;
            fill(0xbb0f172a);
            c.drawRect(left, top, left + m, top + m, paint);
            fill(0x88a8a29e);
            for (BattleRules.Box b : rules.huts) {
                c.drawRect(left + b.x * k, top + b.y * k, left + (b.x + b.w) * k, top + (b.y + b.h) * k, paint);
            }
            c.save();
            c.clipRect(left, top, left + m, top + m);
            stroke(0xffffffff, 1.5f * d);
            c.drawCircle(left + m / 2, top + m / 2, rules.zone * k, paint);
            c.restore();
            for (BattleRules.Player p : rules.players) {
                // Enemies show on the map only while they are shooting.
                if (p.out || p.team != me.team && p.flash <= 0) continue;
                fill(p == me ? 0xfffde047 : p.team == me.team ? FRIEND : RIVAL);
                c.drawCircle(left + p.x * k, top + p.y * k, 2.5f * d, paint);
            }
        }
    }
}
