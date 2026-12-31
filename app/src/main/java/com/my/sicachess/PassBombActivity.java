package com.my.sicachess;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

public final class PassBombActivity extends Activity {
    private static final int BACKGROUND = 0xff101116;
    private static final int PANEL = 0xff1a1b24;
    private static final int MUTED = 0xffa7a9b5;
    private static final int RED = 0xffff3b4e;
    private static final int YELLOW = 0xffffd166;
    private static final int GREEN = 0xff67f5b2;
    private static final long MIN_FUSE_MS = 1_000L;
    private static final long MAX_FUSE_MS = 300_000L;

    private static final String[] EASY_TOPICS = {
            "Fruits", "Colors", "Animals", "Cartoon characters", "Fast food",
            "Sports", "Drinks", "Things in a school bag", "Body parts", "Vegetables",
            "Countries", "Vehicles", "Ice cream flavors", "Musical instruments",
            "Things at the beach", "Jobs", "Things that fly", "Board games",
            "Things in a kitchen", "Superheroes", "Flowers", "Things that are round",
            "Things you wear", "Breakfast foods", "Things at a zoo", "Pets"
    };
    private static final String[] HARD_TOPICS = {
            "Words starting with S that aren't animals", "4-letter words with two vowels",
            "Things that are cold and white", "Movies released after 2020",
            "Cities without the letter A", "Chess terms", "Words that rhyme with LIGHT",
            "Things found only in a hospital", "Brands with 2 words",
            "Words containing a silent letter", "Countries with exactly 5 letters",
            "Authors whose surnames start with M", "Things with a hexadecimal color code",
            "Shakespeare characters", "Chemical elements with one-letter symbols",
            "Words ending in -ology", "European capitals on a river",
            "Animals with an odd number of letters", "Classic novels published before 1900",
            "Things measured in decibels", "Words with three consecutive consonants",
            "Constellations in the zodiac", "Languages written right to left",
            "Things shaped like a Möbius strip", "Oscar-winning films from the 1990s"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private boolean hardMode;
    private boolean muted;
    private boolean roundRunning;
    private boolean exploded;
    private long fuseDeadline;
    private String currentTopic;
    private TextView topicView;
    private TextView statusView;
    private TextView difficultyView;
    private TextView soundButton;
    private LinearLayout controls;
    private Button startButton;
    private Button skipButton;
    private Button passButton;
    private Button againButton;
    private BombView bombView;
    private ToneGenerator toneGenerator;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!roundRunning) return;
            long remaining = fuseDeadline - SystemClock.elapsedRealtime();
            if (remaining <= 0) {
                explode();
                return;
            }
            if (!muted) playTickTone();
            handler.postDelayed(this, 850L);
        }
    };

    private final Runnable fuseCheck = new Runnable() {
        @Override
        public void run() {
            if (!roundRunning) return;
            long remaining = fuseDeadline - SystemClock.elapsedRealtime();
            if (remaining <= 0) {
                explode();
            } else {
                handler.postDelayed(this, Math.min(remaining, 200L));
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 72);
        buildScreen();
        chooseTopic(false);
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(22), dp(12), dp(22), dp(20));
        scroll.addView(page);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("VISAGAMES", 13, YELLOW, true);
        brand.setLetterSpacing(0.16f);
        top.addView(brand, new LinearLayout.LayoutParams(0, dp(44), 1));
        soundButton = text("🔊 Sound on", 14, 0xffffffff, true);
        soundButton.setGravity(Gravity.CENTER);
        soundButton.setPadding(dp(12), 0, dp(12), 0);
        soundButton.setBackground(background(PANEL, 12));
        soundButton.setOnClickListener(v -> toggleMute());
        top.addView(soundButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(44)));
        page.addView(top, matchWrap());

        TextView title = text("Pass the\nBomb!", 48, 0xffffffff, true);
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(-dp(4), 1f);
        page.addView(title, matchWrap());
        TextView subtitle = text("Say something that fits. Pass it fast.", 15, MUTED, false);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(7), 0, dp(17));
        page.addView(subtitle, matchWrap());

        LinearLayout difficultyRow = new LinearLayout(this);
        difficultyRow.setGravity(Gravity.CENTER);
        TextView label = text("Topic level", 14, MUTED, true);
        difficultyRow.addView(label);
        difficultyView = text("   Easy  ▾", 15, 0xffffffff, true);
        difficultyView.setGravity(Gravity.CENTER);
        difficultyView.setPadding(dp(14), 0, dp(14), 0);
        difficultyView.setBackground(background(PANEL, 12));
        difficultyView.setOnClickListener(v -> toggleDifficulty());
        LinearLayout.LayoutParams difficultyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(46));
        difficultyParams.leftMargin = dp(10);
        difficultyRow.addView(difficultyView, difficultyParams);
        page.addView(difficultyRow, matchWrap());

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(background(PANEL, 20));
        card.setPadding(dp(15), dp(14), dp(15), dp(14));
        TextView labelTopic = text("YOUR TOPIC", 11, MUTED, true);
        labelTopic.setLetterSpacing(0.14f);
        card.addView(labelTopic);
        topicView = text("", 24, 0xffffffff, true);
        topicView.setGravity(Gravity.CENTER);
        topicView.setPadding(0, dp(5), 0, 0);
        card.addView(topicView, matchWrap());
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.topMargin = dp(18);
        page.addView(card, cardParams);

        bombView = new BombView(this);
        LinearLayout.LayoutParams bombParams = new LinearLayout.LayoutParams(
                dp(236), dp(236));
        bombParams.gravity = Gravity.CENTER;
        bombParams.topMargin = dp(8);
        page.addView(bombView, bombParams);

        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setGravity(Gravity.CENTER);
        startButton = button("Start Round", YELLOW, 0xff20180a, 58, 18);
        skipButton = button("Skip Topic", PANEL, 0xffffffff, 48, 15);
        passButton = button("PASS!", GREEN, 0xff08251a, 82, 36);
        againButton = button("Play Again", YELLOW, 0xff20180a, 60, 19);
        controls.addView(startButton, matchWrap());
        LinearLayout.LayoutParams skipParams = matchWrap();
        skipParams.topMargin = dp(11);
        controls.addView(skipButton, skipParams);
        LinearLayout.LayoutParams passParams = matchWrap();
        passParams.topMargin = dp(3);
        controls.addView(passButton, passParams);
        LinearLayout.LayoutParams againParams = matchWrap();
        againParams.topMargin = dp(3);
        controls.addView(againButton, againParams);
        LinearLayout.LayoutParams controlsParams = matchWrap();
        controlsParams.topMargin = dp(6);
        page.addView(controls, controlsParams);

        statusView = text("Ready? Gather everyone around!", 14, MUTED, false);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(0, dp(12), 0, dp(3));
        page.addView(statusView, matchWrap());
        setContentView(scroll);

        startButton.setOnClickListener(v -> startRound(false));
        skipButton.setOnClickListener(v -> {
            if (!roundRunning && !exploded) chooseTopic(true);
        });
        passButton.setOnClickListener(v -> passBomb());
        againButton.setOnClickListener(v -> startRound(true));
        updateControls();
    }

    private void startRound(boolean chooseNewTopic) {
        if (chooseNewTopic) chooseTopic(true);
        roundRunning = true;
        exploded = false;
        handler.removeCallbacks(tick);
        handler.removeCallbacks(fuseCheck);
        bombView.setExploded(false);
        bombView.setVisibility(View.VISIBLE);
        bombView.startPulse();

        long fuseLength = MIN_FUSE_MS
                + (long) (random.nextDouble() * (MAX_FUSE_MS - MIN_FUSE_MS + 1));
        fuseDeadline = SystemClock.elapsedRealtime() + fuseLength;
        statusView.setText("Keep it moving — no peeking!");
        updateControls();
        if (!muted) playTickTone();
        handler.postDelayed(tick, 850L);
        handler.postDelayed(fuseCheck, Math.min(fuseLength, 200L));
    }

    private void passBomb() {
        if (!roundRunning) return;
        bombView.animatePass();
        if (!muted && toneGenerator != null) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 160);
        }
    }

    private void explode() {
        if (!roundRunning) return;
        roundRunning = false;
        exploded = true;
        handler.removeCallbacks(tick);
        handler.removeCallbacks(fuseCheck);
        bombView.setVisibility(View.VISIBLE);
        bombView.setExploded(true);
        bombView.stopPulse();
        statusView.setText("The bomb went off! Who was holding it?");
        updateControls();
        if (!muted && toneGenerator != null) {
            toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 700);
            handler.postDelayed(() -> {
                if (!muted && toneGenerator != null) {
                    toneGenerator.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 450);
                }
            }, 170L);
        }
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createWaveform(new long[] {0, 220, 80, 320}, -1));
            } else {
                vibrator.vibrate(new long[] {0, 220, 80, 320}, -1);
            }
        }
    }

    private void toggleDifficulty() {
        if (roundRunning || exploded) return;
        hardMode = !hardMode;
        difficultyView.setText(hardMode ? "   Hard  ▾" : "   Easy  ▾");
        chooseTopic(true);
    }

    private void toggleMute() {
        muted = !muted;
        soundButton.setText(muted ? "🔇 Sound off" : "🔊 Sound on");
        if (muted && toneGenerator != null) toneGenerator.stopTone();
    }

    private void chooseTopic(boolean avoidPrevious) {
        String[] pool = hardMode ? HARD_TOPICS : EASY_TOPICS;
        String next = currentTopic;
        if (pool.length > 1 && avoidPrevious) {
            while (next.equals(currentTopic)) next = pool[random.nextInt(pool.length)];
        } else {
            next = pool[random.nextInt(pool.length)];
        }
        currentTopic = next;
        if (topicView != null) topicView.setText(currentTopic);
    }

    private void updateControls() {
        if (startButton == null) return;
        startButton.setVisibility(roundRunning || exploded ? View.GONE : View.VISIBLE);
        skipButton.setVisibility(roundRunning || exploded ? View.GONE : View.VISIBLE);
        passButton.setVisibility(roundRunning ? View.VISIBLE : View.GONE);
        againButton.setVisibility(exploded ? View.VISIBLE : View.GONE);
        difficultyView.setEnabled(!roundRunning && !exploded);
        skipButton.setEnabled(!roundRunning && !exploded);
        controls.setVisibility(exploded ? View.GONE : View.VISIBLE);
        if (exploded) {
            controls.setVisibility(View.VISIBLE);
            startButton.setVisibility(View.GONE);
            skipButton.setVisibility(View.GONE);
            passButton.setVisibility(View.GONE);
            againButton.setVisibility(View.VISIBLE);
            againButton.setBackground(background(YELLOW, 16));
        } else {
            againButton.setBackground(background(YELLOW, 16));
        }
    }

    private void playTickTone() {
        if (!muted && toneGenerator != null) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 45);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (roundRunning) {
            handler.removeCallbacks(tick);
            handler.removeCallbacks(fuseCheck);
            handler.post(tick);
            handler.post(fuseCheck);
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(fuseCheck);
        if (toneGenerator != null) toneGenerator.stopTone();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }
        super.onDestroy();
    }

    private Button button(String label, int fill, int foreground, int height, int sizeSp) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(foreground);
        button.setTextSize(sizeSp);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTransformationMethod(null);
        button.setMinHeight(dp(height));
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        button.setBackground(background(fill, 16));
        button.setStateListAnimator(null);
        return button;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable background(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class BombView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float density;
        private boolean exploded;

        BombView(Context context) {
            super(context);
            density = getResources().getDisplayMetrics().density;
            setContentDescription("Pulsing bomb");
        }

        void startPulse() {
            clearAnimation();
            ScaleAnimation pulse = new ScaleAnimation(1f, 1.045f, 1f, 1.045f,
                    Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            pulse.setDuration(1_100L);
            pulse.setRepeatMode(Animation.REVERSE);
            pulse.setRepeatCount(Animation.INFINITE);
            pulse.setInterpolator(new AccelerateDecelerateInterpolator());
            startAnimation(pulse);
        }

        void stopPulse() {
            clearAnimation();
        }

        void setExploded(boolean exploded) {
            this.exploded = exploded;
            invalidate();
        }

        void animatePass() {
            clearAnimation();
            ScaleAnimation pass = new ScaleAnimation(1f, 0.86f, 1f, 0.86f,
                    Animation.RELATIVE_TO_SELF, 0.5f, Animation.RELATIVE_TO_SELF, 0.5f);
            pass.setDuration(150L);
            pass.setRepeatMode(Animation.REVERSE);
            pass.setRepeatCount(1);
            startAnimation(pass);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f + 8 * density;
            float radius = Math.min(getWidth(), getHeight()) * 0.34f;
            if (exploded) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xffff753b);
                canvas.drawCircle(cx, cy, radius * 1.18f, paint);
                paint.setColor(0xff351420);
                canvas.drawCircle(cx, cy, radius * 0.73f, paint);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
                paint.setTextSize(radius * 0.48f);
                paint.setColor(0xffffffff);
                canvas.drawText("BOOM!", cx, cy + radius * 0.17f, paint);
                return;
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff777984);
            canvas.drawRoundRect(cx - 18 * density, cy - radius - 17 * density,
                    cx + 18 * density, cy - radius + 12 * density, 9 * density, 9 * density, paint);
            paint.setColor(0xff555762);
            canvas.drawRoundRect(cx - 16 * density, cy - radius - 26 * density,
                    cx + 16 * density, cy - radius - 2 * density, 9 * density, 9 * density, paint);
            paint.setColor(0xff292a33);
            canvas.drawCircle(cx, cy, radius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(7 * density);
            paint.setColor(0xff50515c);
            canvas.drawCircle(cx, cy, radius - 4 * density, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(RED);
            paint.setShadowLayer(18 * density, 0, 0, RED);
            canvas.drawCircle(cx, cy, 10 * density, paint);
            paint.clearShadowLayer();
        }
    }
}
