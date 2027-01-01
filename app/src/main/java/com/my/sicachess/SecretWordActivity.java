package com.my.sicachess;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public final class SecretWordActivity extends Activity {
    private static final int BACKGROUND = 0xff101116;
    private static final int PANEL = 0xff1a1b24;
    private static final int TEXT = 0xffffffff;
    private static final int MUTED = 0xffa7a9b5;
    private static final int PURPLE = 0xff9a8cff;
    private static final int YELLOW = 0xffffd166;
    private static final String PREFS = "secret_word_match";
    private static final int REQUEST_AUDIO = 510;
    private static final int REQUEST_GUESS_AUDIO = 511;
    private static final String[] WORD_BANK = {
            "penguin", "construction", "umbrella", "volcano", "accordion", "avalanche",
            "ballet", "bamboo", "barbecue", "binoculars", "blizzard", "blueprint",
            "burrito", "cactus", "calendar", "camouflage", "cappuccino", "carousel",
            "cathedral", "chameleon", "chandelier", "chocolate", "compass", "conspiracy",
            "crocodile", "cryptocurrency", "dandelion", "dentist", "diamond", "dinosaur",
            "disguise", "dragonfly", "earthquake", "eclipse", "electricity", "elephant",
            "envelope", "espresso", "excavator", "fireworks", "flamingo", "fountain",
            "galaxy", "garlic", "geyser", "glacier", "glitter", "gorilla", "gravity",
            "harmonica", "helicopter", "hologram", "hurricane", "igloo", "jellyfish",
            "kangaroo", "ketchup", "labyrinth", "lighthouse", "macaroni", "magnet",
            "marshmallow", "mermaid", "microscope", "mimic", "monsoon", "motorcycle",
            "mushroom", "mystery", "nachos", "nightmare", "octopus", "orchestra",
            "origami", "oxygen", "pancake", "parachute", "parrot", "passport", "peacock",
            "piano", "pickle", "pineapple", "pirate", "planetarium", "platypus",
            "popcorn", "pyramid", "quicksand", "rainbow", "raspberry", "refrigerator",
            "robot", "saxophone", "scarecrow", "sculpture", "seahorse", "silhouette",
            "skateboard", "spaceship", "spaghetti", "sparkle", "sphinx", "spiderweb",
            "stethoscope", "submarine", "suitcase", "sunglasses", "superhero", "telescope",
            "thermometer", "thunderstorm", "tornado", "trombone", "turtle", "typewriter",
            "unicorn", "vacuum", "vampire", "velociraptor", "waterfall", "watermelon",
            "whirlpool", "whistle", "wizard", "xylophone", "yogurt", "zeppelin"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final List<Player> players = new ArrayList<>();
    private final List<EditText> nameInputs = new ArrayList<>();
    private int screen;
    private int revealIndex;
    private int activeSpeaker;
    private int selectedDurationMinutes = 30;
    private long remainingMs = 30 * 60_000L;
    private long deadlineElapsed;
    private boolean paused;
    private boolean micEnabled;
    private boolean eliminateAtZero;
    private boolean botMode;
    private boolean wordRevealed;
    private int setupPlayerCount = 2;
    private String customWord = "";
    private CountDownTimer timer;
    private SpeechRecognizer speechRecognizer;

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout nameContainer;
    private Spinner countSpinner;
    private TextView statusView;
    private TextView timerView;
    private TextView logView;
    private TextView counterView;
    private Spinner speakerSpinner;
    private Button micButton;
    private EditText guessWordInput;

    private static final class Player {
        String name;
        String word;
        int count;
        int chances = 2;
        boolean eliminated;
        boolean bot;

        Player(String name, String word, boolean bot) {
            this.name = name;
            this.word = word;
            this.bot = bot;
        }
    }

    private final Runnable botTurn = new Runnable() {
        @Override
        public void run() {
            if (screen != 2 || paused) return;
            for (Player player : players) {
                if (screen != 2) return;
                if (!player.bot || player.eliminated) continue;
                if (random.nextInt(4) != 0) {
                    player.count++;
                    addEvent(player.name + " said their secret word.");
                }
                if (player.chances > 0 && random.nextInt(9) == 0) botGuess(player);
                if (screen != 2) return;
            }
            updateMatchUi();
            saveMatch();
            handler.postDelayed(this, 20_000L + random.nextInt(20_001));
        }
    };

    private final Runnable speechRestart = () -> {
        if (micEnabled && screen == 2 && !paused) startRecognition();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        restoreMatch();
        render();
    }

    private void render() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);

        TextView title = text("Secret Word", 30, TEXT, true);
        content.addView(title);
        TextView subtitle = text("A word is yours. Try not to say it.", 14, MUTED, false);
        subtitle.setPadding(0, 0, 0, dp(12));
        content.addView(subtitle);
        if (screen == 0) renderSetup();
        else if (screen == 1) renderReveal();
        else if (screen == 2) renderMatch();
        else renderResults();
    }

    private void renderSetup() {
        addLabel("Game mode");
        Spinner modeSpinner = spinner(new String[] {"Pass-and-play", "1 vs Computer"});
        modeSpinner.setSelection(botMode ? 1 : 0);
        content.addView(modeSpinner, matchWrap());
        modeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean nextBotMode = position == 1;
                if (nextBotMode != botMode) {
                    botMode = nextBotMode;
                    countSpinner.setAdapter(new ArrayAdapter<>(SecretWordActivity.this,
                            android.R.layout.simple_spinner_item, playerCounts(botMode)));
                    countSpinner.setSelection(setupPlayerCount - 2);
                    populateNameInputs();
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        LinearLayout countRow = new LinearLayout(this);
        countRow.setGravity(Gravity.CENTER_VERTICAL);
        addLabel("Players");
        countSpinner = spinner(playerCounts(botMode));
        countSpinner.setSelection(setupPlayerCount - 2);
        countRow.addView(countSpinner, matchWrap());
        content.addView(countRow, matchWrap());
        countSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                setupPlayerCount = position + 2;
                populateNameInputs();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        addLabel("Player names");
        nameContainer = new LinearLayout(this);
        nameContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(nameContainer, matchWrap());
        populateNameInputs();

        addLabel("Match timer");
        Spinner durationSpinner = spinner(new String[] {"5 minutes", "10 minutes", "15 minutes", "30 minutes"});
        durationSpinner.setSelection(selectedDurationMinutes == 5 ? 0
                : selectedDurationMinutes == 10 ? 1 : selectedDurationMinutes == 15 ? 2 : 3);
        content.addView(durationSpinner, matchWrap());
        durationSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDurationMinutes = new int[] {5, 10, 15, 30}[position];
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        addLabel("Optional custom word (replaces one random word)");
        EditText customWordInput = editText("Custom word");
        content.addView(customWordInput, matchWrap());
        CheckBox zeroChance = new CheckBox(this);
        zeroChance.setText("Eliminate a player when their chances reach 0");
        zeroChance.setTextColor(TEXT);
        zeroChance.setChecked(eliminateAtZero);
        content.addView(zeroChance, matchWrap());
        Button start = button("Assign Secret Words", PURPLE);
        content.addView(start, matchWrap());
        start.setOnClickListener(v -> {
            ArrayList<String> namesList = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < nameInputs.size(); i++) {
                String name = nameInputs.get(i).getText().toString().trim();
                if (name.isEmpty()) name = "Player " + (i + 1);
                if (!seen.add(name.toLowerCase(Locale.ROOT))) {
                    nameInputs.get(i).setError("Each player needs a different name.");
                    return;
                }
                namesList.add(name);
            }
            customWord = customWordInput.getText().toString().trim();
            if (customWord.contains(" ") || customWord.matches(".*[^A-Za-z0-9'-].*")) {
                customWordInput.setError("Enter one word using letters or numbers.");
                return;
            }
            customWord = customWord.toLowerCase(Locale.ROOT);
            eliminateAtZero = zeroChance.isChecked();
            beginMatch(namesList, botMode, setupPlayerCount);
        });
        if (getPreferences(MODE_PRIVATE).getBoolean("has_saved_match", false)) {
            Button resume = button("Resume saved match", 0xff303746);
            content.addView(resume, matchWrap());
            resume.setOnClickListener(v -> {
                restoreMatch();
                render();
                if (screen == 2 && !paused) startTimer();
            });
        }
    }

    private String[] playerCounts(boolean forBots) {
        String[] values = new String[9];
        for (int i = 0; i < values.length; i++) {
            int total = i + 2;
            values[i] = forBots ? "1 human + " + (total - 1) + (total == 2 ? " bot" : " bots")
                    : total + " players";
        }
        return values;
    }

    private void populateNameInputs() {
        if (nameContainer == null) return;
        ArrayList<String> names = new ArrayList<>();
        for (EditText input : nameInputs) names.add(input.getText().toString());
        nameContainer.removeAllViews();
        nameInputs.clear();
        int humanCount = botMode ? 1 : setupPlayerCount;
        for (int i = 0; i < humanCount; i++) {
            EditText name = editText("Player " + (i + 1));
            if (i < names.size()) name.setText(names.get(i));
            else if (i < players.size() && !players.get(i).bot) name.setText(players.get(i).name);
            nameContainer.addView(name, matchWrap());
            nameInputs.add(name);
        }
    }

    private void renderReveal() {
        if (revealIndex >= players.size()) {
            beginLiveMatch();
            return;
        }
        Player player = players.get(revealIndex);
        TextView instructions = text("Pass the phone to", 16, MUTED, false);
        instructions.setGravity(Gravity.CENTER);
        content.addView(instructions, matchWrap());
        TextView name = text(player.name, 28, PURPLE, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(8), 0, dp(12));
        content.addView(name, matchWrap());
        if (player.bot) {
            TextView botHint = text("This bot's word stays secret.", 16, MUTED, false);
            botHint.setGravity(Gravity.CENTER);
            content.addView(botHint, matchWrap());
            Button next = button(revealIndex == players.size() - 1 ? "Start match" : "Next player", PURPLE);
            content.addView(next, matchWrap());
            next.setOnClickListener(v -> {
                revealIndex++;
                saveMatch();
                render();
            });
            return;
        }
        TextView word = text("Touch and hold to see your word", 19, TEXT, true);
        word.setGravity(Gravity.CENTER);
        word.setBackground(background(PANEL, 18));
        word.setMinHeight(dp(130));
        content.addView(word, matchWrap());
        Button next = button(revealIndex == players.size() - 1 ? "Start match" : "Next player", PURPLE);
        next.setEnabled(false);
        LinearLayout.LayoutParams nextParams = matchWrap();
        nextParams.topMargin = dp(18);
        content.addView(next, nextParams);
        word.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                word.setText(player.word);
                word.setTextColor(YELLOW);
                wordRevealed = true;
                next.setEnabled(true);
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                word.setText("Word hidden. Pass the phone.");
                word.setTextColor(TEXT);
                view.performClick();
                return true;
            }
            return true;
        });
        next.setOnClickListener(v -> {
            if (!wordRevealed) return;
            wordRevealed = false;
            revealIndex++;
            saveMatch();
            render();
        });
    }

    private void beginLiveMatch() {
        screen = 2;
        paused = false;
        remainingMs = selectedDurationMinutes * 60_000L;
        deadlineElapsed = android.os.SystemClock.elapsedRealtime() + remainingMs;
        activeSpeaker = 0;
        saveMatch();
        render();
        startTimer();
        handler.postDelayed(botTurn, 20_000L + random.nextInt(20_001));
    }

    private void renderMatch() {
        timerView = text("", 34, PURPLE, true);
        timerView.setGravity(Gravity.CENTER);
        timerView.setPadding(0, 0, 0, dp(8));
        content.addView(timerView, matchWrap());
        statusView = text(paused ? "Paused" : "Match in progress", 14, MUTED, false);
        statusView.setGravity(Gravity.CENTER);
        content.addView(statusView, matchWrap());

        LinearLayout timerActions = new LinearLayout(this);
        timerActions.setGravity(Gravity.CENTER);
        Button pause = button(paused ? "Resume" : "Pause", 0xff303746);
        Button end = button("End now", 0xff733b46);
        timerActions.addView(pause, new LinearLayout.LayoutParams(0, dp(48), 1));
        timerActions.addView(end, new LinearLayout.LayoutParams(0, dp(48), 1));
        content.addView(timerActions, matchWrap());
        pause.setOnClickListener(v -> {
            if (paused) resumeMatch();
            else pauseMatch();
        });
        end.setOnClickListener(v -> finishMatch());

        addLabel("Who is speaking? Tap their name before they talk.");
        speakerSpinner = spinner(activeHumanNames());
        content.addView(speakerSpinner, matchWrap());
        speakerSpinner.setSelection(activeHumanSpinnerIndex());
        speakerSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                activeSpeaker = playerIndexForHumanSpinner(position);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        LinearLayout micRow = new LinearLayout(this);
        micRow.setGravity(Gravity.CENTER_VERTICAL);
        micButton = button(micEnabled ? "Mic ON · Tap to stop" : "Mic OFF · Tap to listen",
                micEnabled ? 0xff28785d : 0xff303746);
        micRow.addView(micButton, new LinearLayout.LayoutParams(0, dp(50), 1));
        content.addView(micRow, matchWrap());
        micButton.setOnClickListener(v -> toggleMic());
        TextView manual = text("Speech may not work on every phone. Use manual counts too.", 13, MUTED, false);
        manual.setPadding(0, dp(5), 0, dp(6));
        content.addView(manual, matchWrap());
        TextView micPrivacy = text("Turn the mic on only if everyone agrees. Your phone's speech service "
                + "may process audio online. Manual counting does not use the mic.", 12, MUTED, false);
        micPrivacy.setPadding(0, 0, 0, dp(7));
        content.addView(micPrivacy, matchWrap());
        LinearLayout manualRow = new LinearLayout(this);
        manualRow.setGravity(Gravity.CENTER);
        Button minus = button("−1", 0xff303746);
        counterView = text(countFor(activeSpeaker) + " times", 18, TEXT, true);
        counterView.setGravity(Gravity.CENTER);
        Button plus = button("+1", 0xff303746);
        manualRow.addView(minus, new LinearLayout.LayoutParams(0, dp(56), 1));
        manualRow.addView(counterView, new LinearLayout.LayoutParams(0, dp(56), 2));
        manualRow.addView(plus, new LinearLayout.LayoutParams(0, dp(56), 1));
        content.addView(manualRow, matchWrap());
        minus.setOnClickListener(v -> changeCount(activeSpeaker, -1));
        plus.setOnClickListener(v -> changeCount(activeSpeaker, 1));

        Button callout = button("Call out / Guess", PURPLE);
        LinearLayout.LayoutParams calloutParams = matchWrap();
        calloutParams.topMargin = dp(10);
        content.addView(callout, calloutParams);
        callout.setOnClickListener(v -> showCalloutDialog());
        addLabel("Players · status · word count · call-out chances");
        addPlayerCards();
        addLabel("Match event log");
        logView = text("", 13, MUTED, false);
        logView.setPadding(dp(12), dp(10), dp(12), dp(10));
        logView.setBackground(background(PANEL, 14));
        content.addView(logView, matchWrap());
        refreshEventLog();
        updateTimerText();
    }

    private void addPlayerCards() {
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(5), dp(12), dp(5));
            row.setBackground(background(player.eliminated ? 0xff24242b : PANEL, 12));
            LinearLayout.LayoutParams rowParams = matchWrap();
            rowParams.topMargin = dp(5);
            content.addView(row, rowParams);
            TextView name = text(player.name + (player.bot ? " · Bot" : ""), 15,
                    player.eliminated ? MUTED : TEXT, true);
            row.addView(name, new LinearLayout.LayoutParams(0, dp(36), 1));
            TextView stats = text((player.eliminated ? "Eliminated" : "Active")
                    + " · " + player.count + " · " + player.chances + " chances",
                    12, player.eliminated ? MUTED : PURPLE, false);
            row.addView(stats);
        }
    }

    private void updateMatchUi() {
        if (screen != 2) return;
        render();
    }

    private void renderResults() {
        addLabel("Match complete");
        List<Player> ranked = new ArrayList<>(players);
        ranked.sort((a, b) -> Integer.compare(b.count, a.count));
        Player winner = null;
        if (!players.isEmpty()) {
            boolean[] eliminated = new boolean[players.size()];
            int[] counts = new int[players.size()];
            for (int i = 0; i < players.size(); i++) {
                eliminated[i] = players.get(i).eliminated;
                counts[i] = players.get(i).count;
            }
            winner = players.get(SecretWordRules.winnerIndex(eliminated, counts));
        }
        TextView resultTitle = text(winner == null ? "Game over" : winner.name + " wins!",
                28, PURPLE, true);
        resultTitle.setGravity(Gravity.CENTER);
        content.addView(resultTitle, matchWrap());
        addLabel("Name · secret word · count · status · chances");
        for (Player player : ranked) {
            boolean won = player == winner;
            TextView row = text(player.name + " · " + player.word + " · " + player.count
                    + " · " + (won ? "Winner" : player.eliminated ? "Eliminated" : "Survived")
                    + " · " + player.chances + " chances", 14, won ? PURPLE : TEXT, true);
            row.setPadding(dp(12), dp(12), dp(12), dp(12));
            row.setBackground(background(PANEL, 12));
            LinearLayout.LayoutParams params = matchWrap();
            params.topMargin = dp(5);
            content.addView(row, params);
        }
        Button again = button("Play Again · New Words", PURPLE);
        content.addView(again, matchWrap());
        again.setOnClickListener(v -> {
            clearSavedMatch();
            screen = 0;
            players.clear();
            render();
        });
        Button lobby = button("Back to Lobby", 0xff303746);
        content.addView(lobby, matchWrap());
        lobby.setOnClickListener(v -> {
            clearSavedMatch();
            finish();
        });
    }

    private void beginMatch(List<String> names, boolean withBots, int totalCount) {
        players.clear();
        List<String> words = new ArrayList<>();
        Collections.addAll(words, WORD_BANK);
        if (!customWord.isEmpty()) {
            words.remove(customWord.toLowerCase(Locale.ROOT));
            words.add(customWord);
        }
        Collections.shuffle(words, random);
        for (int i = 0; i < names.size(); i++) {
            players.add(new Player(names.get(i), words.get(i), false));
        }
        if (withBots) {
            int bots = Math.max(1, totalCount - players.size());
            for (int i = 0; i < bots; i++) {
                players.add(new Player("Bot " + (i + 1), words.get(players.size()), true));
            }
        }
        if (players.size() > 10) players.subList(10, players.size()).clear();
        screen = 1;
        revealIndex = 0;
        remainingMs = selectedDurationMinutes * 60_000L;
        saveMatch();
        render();
    }

    private void showCalloutDialog() {
        List<Integer> callers = new ArrayList<>();
        List<Integer> targets = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            if (!players.get(i).eliminated && players.get(i).chances > 0 && !players.get(i).bot) callers.add(i);
            if (!players.get(i).eliminated && !players.get(i).bot) targets.add(i);
        }
        if (callers.isEmpty() || targets.size() < 2) {
            statusView.setText("No human call-out is available right now.");
            return;
        }
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(10), dp(18), 0);
        Spinner callerSpinner = spinner(namesFor(callers));
        Spinner targetSpinner = spinner(namesFor(targets));
        form.addView(callerSpinner, matchWrap());
        form.addView(targetSpinner, matchWrap());
        ArrayList<Integer> allowedTargets = new ArrayList<>();
        for (int targetId : targets) if (targetId != callers.get(0)) allowedTargets.add(targetId);
        targetSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, namesFor(allowedTargets)));
        callerSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int callerId = callers.get(position);
                allowedTargets.clear();
                for (int targetId : targets) if (targetId != callerId) allowedTargets.add(targetId);
                targetSpinner.setAdapter(new ArrayAdapter<>(SecretWordActivity.this,
                        android.R.layout.simple_spinner_item, namesFor(allowedTargets)));
                targetSpinner.setSelection(0);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        guessWordInput = editText("Guess the secret word");
        form.addView(guessWordInput, matchWrap());
        Button speakGuess = button("Speak your guess", 0xff303746);
        form.addView(speakGuess, matchWrap());
        speakGuess.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, REQUEST_GUESS_AUDIO);
            } else {
                startVoiceGuess();
            }
        });
        new AlertDialog.Builder(this).setTitle("Call out / Guess")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Guess", (dialog, which) -> {
                    int caller = callers.get(callerSpinner.getSelectedItemPosition());
                    int target = allowedTargets.get(targetSpinner.getSelectedItemPosition());
                    resolveGuess(caller, target, guessWordInput.getText().toString().trim());
                }).show();
    }

    private void resolveGuess(int callerIndex, int targetIndex, String guess) {
        if (callerIndex == targetIndex || guess.isEmpty()) return;
        Player caller = players.get(callerIndex);
        Player target = players.get(targetIndex);
        SecretWordRules.CalloutResult result = SecretWordRules.resolveCallout(
                guess, target.word, caller.chances, eliminateAtZero);
        caller.chances = result.callerChances;
        if (result.targetEliminated) {
            target.eliminated = result.targetEliminated;
            addEvent(caller.name + " guessed " + target.name + "'s word correctly. "
                    + target.name + " is eliminated.");
        } else {
            addEvent(caller.name + " guessed " + target.name + "'s word incorrectly — "
                    + caller.chances + " chance" + (caller.chances == 1 ? "" : "s") + " left.");
            if (result.callerEliminated) {
                caller.eliminated = result.callerEliminated;
                addEvent(caller.name + " is eliminated after using both call-out chances.");
            }
        }
        if (activeSpeaker >= players.size() || players.get(activeSpeaker).eliminated) {
            activeSpeaker = firstActiveHuman();
        }
        if (activePlayerCount() <= 1) finishMatch();
        else {
            saveMatch();
            render();
        }
    }

    private void botGuess(Player caller) {
        List<Player> targets = new ArrayList<>();
        for (Player player : players) if (!player.bot && !player.eliminated) targets.add(player);
        if (targets.isEmpty()) return;
        Player target = targets.get(random.nextInt(targets.size()));
        boolean lucky = random.nextInt(35) == 0;
        String guess = lucky ? target.word : WORD_BANK[random.nextInt(WORD_BANK.length)];
        if (guess.equalsIgnoreCase(target.word)) {
            target.eliminated = true;
            addEvent(caller.name + " guessed " + target.name + "'s word correctly. "
                    + target.name + " is eliminated.");
        } else {
            caller.chances = Math.max(0, caller.chances - 1);
            addEvent(caller.name + " guessed " + target.name + "'s word incorrectly — "
                    + caller.chances + " chance" + (caller.chances == 1 ? "" : "s") + " left.");
            if (caller.chances == 0 && eliminateAtZero) caller.eliminated = true;
        }
        if (activeSpeaker >= players.size() || players.get(activeSpeaker).eliminated) {
            activeSpeaker = firstActiveHuman();
        }
        if (activePlayerCount() <= 1) {
            finishMatch();
            return;
        }
    }

    private int firstActiveHuman() {
        for (int i = 0; i < players.size(); i++) {
            if (!players.get(i).bot && !players.get(i).eliminated) return i;
        }
        return 0;
    }

    private void changeCount(int playerIndex, int amount) {
        if (playerIndex < 0 || playerIndex >= players.size() || players.get(playerIndex).eliminated) return;
        Player player = players.get(playerIndex);
        player.count = Math.max(0, player.count + amount);
        counterView.setText(player.count + " times");
        saveMatch();
        updatePlayerCards();
    }

    private void updatePlayerCards() {
        render();
    }

    private void toggleMic() {
        if (micEnabled) {
            micEnabled = false;
            stopRecognition();
            micButton.setText("Mic OFF · Tap to listen");
            saveMatch();
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusView.setText("Speech recognition is not available. Manual counting still works.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO);
            return;
        }
        micEnabled = true;
        micButton.setText("Mic ON · Tap to stop");
        saveMatch();
        startRecognition();
    }

    private void startRecognition() {
        if (!micEnabled || screen != 2 || paused) return;
        try {
            if (speechRecognizer == null) {
                if (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
                    speechRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
                } else {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                }
                speechRecognizer.setRecognitionListener(new RecognitionListener() {
                    @Override public void onReadyForSpeech(Bundle params) {
                        if (statusView != null) statusView.setText("Listening · " + players.get(activeSpeaker).name);
                    }
                    @Override public void onBeginningOfSpeech() { }
                    @Override public void onRmsChanged(float rmsdB) { }
                    @Override public void onBufferReceived(byte[] buffer) { }
                    @Override public void onEndOfSpeech() { }
                    @Override public void onError(int error) {
                        if (micEnabled) handler.postDelayed(speechRestart, 900L);
                    }
                    @Override public void onResults(Bundle results) {
                        ArrayList<String> phrases = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (phrases != null && !phrases.isEmpty()) countRecognizedWords(phrases.get(0));
                        if (micEnabled) handler.postDelayed(speechRestart, 350L);
                    }
                    @Override public void onPartialResults(Bundle partialResults) { }
                    @Override public void onEvent(int eventType, Bundle params) { }
                });
            }
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            if (Build.VERSION.SDK_INT >= 31) {
                intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
            }
            speechRecognizer.startListening(intent);
        } catch (Exception ex) {
            micEnabled = false;
            if (micButton != null) micButton.setText("Mic OFF · Manual count available");
            if (statusView != null) statusView.setText("Could not start speech recognition. Manual count is ready.");
        }
    }

    private void countRecognizedWords(String phrase) {
        if (activeSpeaker < 0 || activeSpeaker >= players.size()) return;
        Player player = players.get(activeSpeaker);
        if (player.eliminated) return;
        int found = SecretWordRules.countWordOccurrences(phrase, player.word);
        if (found > 0) {
            player.count += found;
            addEvent("Heard " + player.word + " for " + player.name + " +" + found + ".");
            saveMatch();
            render();
        }
    }

    private void stopRecognition() {
        handler.removeCallbacks(speechRestart);
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
            speechRecognizer.cancel();
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_GUESS_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startVoiceGuess();
            } else if (statusView != null) {
                statusView.setText("Microphone permission denied. Type your guess instead.");
            }
            return;
        }
        if (requestCode == REQUEST_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                micEnabled = true;
                if (micButton != null) micButton.setText("Mic ON · Tap to stop");
                startRecognition();
            } else if (statusView != null) {
                statusView.setText("Microphone permission denied. Manual word counts remain available.");
            }
        }
    }

    private void startVoiceGuess() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusView.setText("Speech recognition is not available. Type your guess instead.");
            return;
        }
        micEnabled = false;
        stopRecognition();
        if (micButton != null) micButton.setText("Mic OFF · Tap to listen");
        saveMatch();
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try {
            startActivityForResult(intent, REQUEST_GUESS_AUDIO);
        } catch (android.content.ActivityNotFoundException ex) {
            statusView.setText("Speech recognition is not available. Type your guess instead.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_GUESS_AUDIO && resultCode == RESULT_OK && data != null
                && guessWordInput != null) {
            ArrayList<String> guesses = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (guesses != null && !guesses.isEmpty()) guessWordInput.setText(guesses.get(0));
        }
    }

    private void startTimer() {
        if (screen != 2 || paused) return;
        if (timer != null) timer.cancel();
        long millis = Math.max(0, deadlineElapsed - android.os.SystemClock.elapsedRealtime());
        timer = new CountDownTimer(millis, 1_000L) {
            @Override public void onTick(long left) {
                remainingMs = left;
                if (timerView != null) timerView.setText(formatTime(left));
                saveMatch();
            }
            @Override public void onFinish() {
                remainingMs = 0;
                finishMatch();
            }
        }.start();
    }

    private void pauseMatch() {
        if (timer != null) timer.cancel();
        remainingMs = Math.max(0, deadlineElapsed - android.os.SystemClock.elapsedRealtime());
        paused = true;
        micEnabled = false;
        stopRecognition();
        handler.removeCallbacks(botTurn);
        saveMatch();
        render();
    }

    private void resumeMatch() {
        paused = false;
        deadlineElapsed = android.os.SystemClock.elapsedRealtime() + remainingMs;
        saveMatch();
        render();
        startTimer();
        handler.postDelayed(botTurn, 20_000L + random.nextInt(20_001));
    }

    private void finishMatch() {
        if (timer != null) timer.cancel();
        handler.removeCallbacks(botTurn);
        micEnabled = false;
        stopRecognition();
        if (screen != 3 && !players.isEmpty()) {
            boolean[] gone = new boolean[players.size()];
            int[] said = new int[players.size()];
            for (int i = 0; i < players.size(); i++) {
                gone[i] = players.get(i).eliminated;
                said[i] = players.get(i).count;
            }
            Player best = players.get(SecretWordRules.winnerIndex(gone, said));
            if (!best.bot) Winners.add(this, best.name);
        }
        screen = 3;
        saveMatch();
        render();
    }

    private int activePlayerCount() {
        int count = 0;
        for (Player player : players) if (!player.eliminated) count++;
        return count;
    }

    private void addEvent(String event) {
        String prior = getPreferences(MODE_PRIVATE).getString("events", "");
        String next = (prior.isEmpty() ? "" : prior + "\n") + "• " + event;
        getPreferences(MODE_PRIVATE).edit().putString("events", next).apply();
        if (logView != null) refreshEventLog();
    }

    private void refreshEventLog() {
        if (logView != null) {
            String events = getPreferences(MODE_PRIVATE).getString("events", "");
            logView.setText(events.isEmpty() ? "No events yet." : events);
        }
    }

    private void saveMatch() {
        if (players.isEmpty()) return;
        try {
            JSONArray array = new JSONArray();
            for (Player player : players) {
                JSONObject item = new JSONObject();
                item.put("name", player.name);
                item.put("word", player.word);
                item.put("count", player.count);
                item.put("chances", player.chances);
                item.put("eliminated", player.eliminated);
                item.put("bot", player.bot);
                array.put(item);
            }
            getPreferences(MODE_PRIVATE).edit()
                    .putString("players", array.toString())
                    .putInt("screen", screen)
                    .putInt("reveal", revealIndex)
                    .putInt("speaker", activeSpeaker)
                    .putInt("duration", selectedDurationMinutes)
                    .putLong("remaining", screen == 2 && !paused
                            ? Math.max(0, deadlineElapsed - android.os.SystemClock.elapsedRealtime())
                            : remainingMs)
                    .putBoolean("paused", paused)
                    .putBoolean("eliminate_zero", eliminateAtZero)
                    .putBoolean("bot_mode", botMode)
                    .putBoolean("has_saved_match", screen > 0)
                    .apply();
        } catch (Exception ex) {
            statusViewIfAvailable("Could not save this match.");
        }
    }

    private void restoreMatch() {
        try {
            String stored = getPreferences(MODE_PRIVATE).getString("players", "");
            if (stored.isEmpty()) return;
            JSONArray array = new JSONArray(stored);
            players.clear();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                Player player = new Player(item.optString("name"), item.optString("word"),
                        item.optBoolean("bot"));
                player.count = item.optInt("count");
                player.chances = item.optInt("chances", 2);
                player.eliminated = item.optBoolean("eliminated");
                players.add(player);
            }
            screen = getPreferences(MODE_PRIVATE).getInt("screen", 0);
            revealIndex = getPreferences(MODE_PRIVATE).getInt("reveal", 0);
            activeSpeaker = getPreferences(MODE_PRIVATE).getInt("speaker", 0);
            selectedDurationMinutes = getPreferences(MODE_PRIVATE).getInt("duration", 30);
            remainingMs = getPreferences(MODE_PRIVATE).getLong("remaining", 30 * 60_000L);
            deadlineElapsed = android.os.SystemClock.elapsedRealtime() + remainingMs;
            paused = getPreferences(MODE_PRIVATE).getBoolean("paused", true);
            eliminateAtZero = getPreferences(MODE_PRIVATE).getBoolean("eliminate_zero", false);
            botMode = getPreferences(MODE_PRIVATE).getBoolean("bot_mode", false);
        } catch (Exception ex) {
            clearSavedMatch();
            players.clear();
            screen = 0;
        }
    }

    private void clearSavedMatch() {
        getPreferences(MODE_PRIVATE).edit().clear().apply();
        players.clear();
        screen = 0;
    }

    private void updateTimerText() {
        if (timerView != null) timerView.setText(formatTime(paused ? remainingMs
                : Math.max(0, deadlineElapsed - android.os.SystemClock.elapsedRealtime())));
    }

    private int countFor(int player) {
        return player >= 0 && player < players.size() ? players.get(player).count : 0;
    }

    private String[] activeHumanNames() {
        ArrayList<String> names = new ArrayList<>();
        for (Player player : players) if (!player.bot && !player.eliminated) names.add(player.name);
        return names.toArray(new String[0]);
    }

    private int activeHumanSpinnerIndex() {
        int index = 0;
        for (int i = 0; i < players.size(); i++) {
            if (i == activeSpeaker) return index;
            if (!players.get(i).bot && !players.get(i).eliminated) index++;
        }
        return 0;
    }

    private int playerIndexForHumanSpinner(int spinnerIndex) {
        int index = 0;
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).bot || players.get(i).eliminated) continue;
            if (index++ == spinnerIndex) return i;
        }
        return 0;
    }

    private String[] namesFor(List<Integer> indices) {
        String[] names = new String[indices.size()];
        for (int i = 0; i < indices.size(); i++) names[i] = players.get(indices.get(i)).name;
        return names;
    }

    private String formatTime(long millis) {
        long seconds = Math.max(0, millis / 1_000);
        return String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60);
    }

    private void statusViewIfAvailable(String message) {
        if (statusView != null) statusView.setText(message);
    }

    private void addLabel(String label) {
        TextView view = text(label, 14, MUTED, true);
        view.setPadding(dp(2), dp(11), 0, dp(5));
        content.addView(view, matchWrap());
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setBackground(background(PANEL, 12));
        spinner.setPadding(dp(8), 0, dp(8), 0);
        return spinner;
    }

    private EditText editText(String hint) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(hint);
        input.setTextColor(TEXT);
        input.setHintTextColor(MUTED);
        input.setPadding(dp(12), 0, dp(12), 0);
        input.setBackground(background(PANEL, 12));
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(5);
        input.setLayoutParams(params);
        return input;
    }

    private Button button(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(TEXT);
        button.setTextSize(15);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTransformationMethod(null);
        button.setMinHeight(dp(50));
        button.setBackground(background(color, 14));
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(6);
        button.setLayoutParams(params);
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

    private android.graphics.drawable.GradientDrawable background(int color, int radiusDp) {
        android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (screen == 2 && !paused) {
            startTimer();
            handler.postDelayed(botTurn, 20_000L + random.nextInt(20_001));
            if (micEnabled) startRecognition();
        }
    }

    @Override
    protected void onPause() {
        if (screen == 2 && !paused) {
            remainingMs = Math.max(0, deadlineElapsed - android.os.SystemClock.elapsedRealtime());
            saveMatch();
        }
        handler.removeCallbacks(botTurn);
        stopRecognition();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        handler.removeCallbacksAndMessages(null);
        stopRecognition();
        super.onDestroy();
    }
}
