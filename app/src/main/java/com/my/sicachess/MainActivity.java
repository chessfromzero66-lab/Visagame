package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BACKGROUND = Color.rgb(15, 18, 24);
    private static final int PANEL = Color.rgb(27, 33, 41);
    private static final int TEXT = Color.rgb(246, 245, 239);
    private static final int MUTED = Color.rgb(177, 185, 194);
    private static final int ACCENT = Color.rgb(255, 202, 91);
    private static final String[] MODES = {
            "Play computer", "Two players on this phone", "Coach game",
            "Offline puzzles", "Lessons", "Online play"
    };
    private static final String[] BOT_LEVELS = {
            "Beginner · 600", "Easy · 900", "Medium · 1200",
            "Strong · 1500", "Champion · 1800"
    };
    private static final int[] SEARCH_DEPTH = {0, 1, 2, 3, 4};

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService engineWorker = Executors.newSingleThreadExecutor();
    private final List<ChessEngine.Move> moveHistory = new ArrayList<>();
    private final List<ChessEngine> positions = new ArrayList<>();
    private final List<String> coachNotes = new ArrayList<>();

    private ChessEngine engine = new ChessEngine();
    private ChessBoardView board;
    private TextView statusView;
    private TextView moveListView;
    private TextView coachView;
    private TextView ratingView;
    private Spinner modeSpinner;
    private Spinner levelSpinner;
    private Spinner sideSpinner;
    private Button undoButton;
    private Button hintButton;
    private Button reviewButton;
    private String mode = MODES[0];
    private boolean computerWhite;
    private boolean aiThinking;
    private boolean finished;
    private boolean puzzleSecondMove;
    private int gameGeneration;
    private int puzzleIndex;
    private boolean ratingRecorded;
    private int selectedSquare = -1;
    private List<ChessEngine.Move> selectedMoves = new ArrayList<>();
    private ChessEngine.Move lastMove;
    private ChessEngine.Move currentCoachHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildScreen();
        resetGame();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACKGROUND);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(14), dp(18), dp(24));
        scroll.addView(content);

        TextView title = text("SicaGames", 30, TEXT, true);
        content.addView(title);
        TextView subtitle = text("Sica Chess · சிகா செஸ் — Play. Learn. Think ahead.", 15, MUTED, false);
        subtitle.setPadding(0, dp(1), 0, dp(16));
        content.addView(subtitle);
        Button balloons = button("💦 Water Balloon Battle");
        balloons.setTextSize(17);
        balloons.setBackground(roundBackground(0xff0284c7, 16));
        LinearLayout.LayoutParams balloonParams = matchWrap();
        balloonParams.setMargins(0, 0, 0, dp(12));
        content.addView(balloons, balloonParams);
        balloons.setOnClickListener(v -> startActivity(new android.content.Intent(this, BalloonActivity.class)));
        Button passBomb = button("Play Pass the Bomb");
        passBomb.setTextSize(17);
        passBomb.setBackground(roundBackground(0xff67f5b2, 16));
        LinearLayout.LayoutParams passBombParams = matchWrap();
        passBombParams.setMargins(0, 0, 0, dp(12));
        content.addView(passBomb, passBombParams);
        passBomb.setOnClickListener(v -> HowTo.show(this, "Pass the Bomb", HowTo.PASS_BOMB,
                () -> startActivity(new android.content.Intent(this, PassBombActivity.class))));
        Button secretWord = button("Play Secret Word");
        secretWord.setTextSize(17);
        secretWord.setBackground(roundBackground(0xff9a8cff, 16));
        LinearLayout.LayoutParams secretWordParams = matchWrap();
        secretWordParams.setMargins(0, 0, 0, dp(12));
        content.addView(secretWord, secretWordParams);
        secretWord.setOnClickListener(v -> HowTo.show(this, "Secret Word", HowTo.SECRET_WORD,
                () -> startActivity(new android.content.Intent(this, SecretWordActivity.class))));
        int[] colors = {0xff9f1239, 0xff0f766e, 0xff6d28d9, 0xffb45309, 0xff1d4ed8};
        for (int i = 0; i < PartyActivity.NAMES.length; i++) {
            if ("Spy Hunt".equals(PartyActivity.NAMES[i])) continue;
            int game = i;
            Button party = button("Play " + PartyActivity.NAMES[i]);
            party.setTextSize(17);
            party.setBackground(roundBackground(colors[i], 16));
            LinearLayout.LayoutParams partyParams = matchWrap();
            partyParams.setMargins(0, 0, 0, dp(12));
            content.addView(party, partyParams);
            party.setOnClickListener(v -> HowTo.show(this, PartyActivity.NAMES[game], PartyActivity.RULES[game],
                    () -> startActivity(new android.content.Intent(this, PartyActivity.class)
                            .putExtra("game", game))));
        }
        Button moreChess = button("Chess: Secret Queen · Online · Two phones");
        moreChess.setTextSize(16);
        moreChess.setBackground(roundBackground(0xff2563eb, 16));
        LinearLayout.LayoutParams moreChessParams = matchWrap();
        moreChessParams.setMargins(0, 0, 0, dp(12));
        content.addView(moreChess, moreChessParams);
        moreChess.setOnClickListener(v -> HowTo.show(this, "Chess", HowTo.CHESS,
                () -> startActivity(new android.content.Intent(this, ChessActivity.class))));
        String[][] newer = {MoreGameActivity.NAMES, ShowGameActivity.NAMES, WordGameActivity.NAMES, BoardGameActivity.NAMES, HistoryGameActivity.NAMES};
        String[][] newerRules = {MoreGameActivity.RULES, ShowGameActivity.RULES, WordGameActivity.RULES, BoardGameActivity.RULES, HistoryGameActivity.RULES};
        Class<?>[] screens = {MoreGameActivity.class, ShowGameActivity.class, WordGameActivity.class, BoardGameActivity.class, HistoryGameActivity.class};
        int[] shades = {0xff7e22ce, 0xffbe185d, 0xff0369a1, 0xff4d7c0f, 0xff92400e};
        for (int kind = 0; kind < newer.length; kind++) {
            for (int i = 0; i < newer[kind].length; i++) {
                int k = kind, which = i;
                Button game = button("Play " + newer[k][which]);
                game.setTextSize(17);
                game.setBackground(roundBackground(shades[k], 16));
                LinearLayout.LayoutParams gameParams = matchWrap();
                gameParams.setMargins(0, 0, 0, dp(12));
                content.addView(game, gameParams);
                game.setOnClickListener(v -> HowTo.show(this, newer[k][which], newerRules[k][which],
                        () -> startActivity(new android.content.Intent(this, screens[k]).putExtra("game", which))));
            }
        }
        Button social = button("📚 Social: your book and map");
        social.setTextSize(17);
        social.setBackground(roundBackground(0xff92400e, 16));
        LinearLayout.LayoutParams socialParams = matchWrap();
        socialParams.setMargins(0, 0, 0, dp(12));
        content.addView(social, socialParams);
        social.setOnClickListener(v -> startActivity(new android.content.Intent(this, SocialActivity.class)));
        Button winners = button("🏆 Winners board");
        winners.setTextSize(16);
        LinearLayout.LayoutParams winnersParams = matchWrap();
        winnersParams.setMargins(0, 0, 0, dp(12));
        content.addView(winners, winnersParams);
        winners.setOnClickListener(v -> Winners.show(this));
        Button serverSetup = button("Chess Online · Server setup");
        serverSetup.setTextSize(15);
        serverSetup.setBackground(roundBackground(0xff303746, 16));
        LinearLayout.LayoutParams serverSetupParams = matchWrap();
        serverSetupParams.setMargins(0, 0, 0, dp(12));
        content.addView(serverSetup, serverSetupParams);
        serverSetup.setOnClickListener(v -> showFirebaseSetup());

        TextView safety = text("Use a nickname online. Ask a parent before playing online. "
                + "Do not use the coach or any help in a game against a real person.\n"
                + "இணையத்தில் புனைப்பெயரைப் பயன்படுத்தவும். பெற்றோரிடம் அனுமதி கேளுங்கள்.", 13, MUTED, false);
        safety.setBackground(roundBackground(PANEL, 14));
        safety.setPadding(dp(13), dp(12), dp(13), dp(12));
        content.addView(safety, matchWrap());

        LinearLayout ratingRow = new LinearLayout(this);
        ratingRow.setGravity(Gravity.CENTER_VERTICAL);
        ratingView = text("", 14, ACCENT, true);
        ratingRow.addView(ratingView, new LinearLayout.LayoutParams(0, dp(44), 1));
        Button leaderboardButton = button("Leaderboard");
        ratingRow.addView(leaderboardButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));
        content.addView(ratingRow, matchWrap());
        leaderboardButton.setOnClickListener(v -> showLeaderboard());

        modeSpinner = spinner(MODES);
        addLabel(content, "Game mode");
        content.addView(modeSpinner, matchWrap());
        modeSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String next = MODES[position];
                if (!next.equals(mode)) {
                    mode = next;
                    puzzleIndex = 0;
                    resetGame();
                    if ("Lessons".equals(mode)) showLessons();
                    if ("Online play".equals(mode)) showOnlineSetupMessage();
                    if ("Two players on this phone".equals(mode)) askNames();
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.HORIZONTAL);
        options.setGravity(Gravity.CENTER_VERTICAL);
        addLabel(content, "Bot level · Your side");
        levelSpinner = spinner(BOT_LEVELS);
        options.addView(levelSpinner, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(dp(10), 1);
        options.addView(new View(this), gap);
        sideSpinner = spinner(new String[] {"Play White", "Play Black", "Random side"});
        options.addView(sideSpinner, new LinearLayout.LayoutParams(0, dp(52), 1));
        content.addView(options, matchWrap());

        statusView = text("", 17, TEXT, true);
        statusView.setGravity(Gravity.CENTER);
        statusView.setMinHeight(dp(48));
        content.addView(statusView, matchWrap());

        board = new ChessBoardView(this);
        board.setSquareListener(this::onSquareTapped);
        LinearLayout.LayoutParams boardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(380));
        boardParams.gravity = Gravity.CENTER_HORIZONTAL;
        boardParams.setMargins(0, dp(5), 0, dp(12));
        content.addView(board, boardParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        undoButton = button("Undo");
        hintButton = button("Coach hint");
        reviewButton = button("Review");
        actions.addView(undoButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        actions.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        actions.addView(hintButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        actions.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        actions.addView(reviewButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        content.addView(actions, matchWrap());

        Button newGame = button("New game");
        newGame.setTextSize(17);
        newGame.setTextColor(Color.rgb(38, 29, 13));
        newGame.setBackground(roundBackground(ACCENT, 16));
        LinearLayout.LayoutParams newGameParams = matchWrap();
        newGameParams.setMargins(0, dp(10), 0, 0);
        content.addView(newGame, newGameParams);
        newGame.setOnClickListener(v -> {
            resetGame();
            askNames();
        });

        coachView = text("", 14, ACCENT, false);
        coachView.setPadding(dp(4), dp(12), dp(4), dp(5));
        content.addView(coachView, matchWrap());

        TextView movesLabel = text("Moves", 17, TEXT, true);
        movesLabel.setPadding(0, dp(12), 0, dp(5));
        content.addView(movesLabel);
        moveListView = text("No moves yet", 14, MUTED, false);
        moveListView.setBackground(roundBackground(PANEL, 14));
        moveListView.setPadding(dp(12), dp(12), dp(12), dp(12));
        content.addView(moveListView, matchWrap());
        setContentView(scroll);

        levelSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (!finished && "Play computer".equals(mode)) refreshStatus();
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        sideSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) { }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        undoButton.setOnClickListener(v -> {
            if ("Offline puzzles".equals(mode)) retryPuzzle();
            else undo();
        });
        hintButton.setOnClickListener(v -> showCoachHint());
        reviewButton.setOnClickListener(v -> {
            if ("Offline puzzles".equals(mode)) nextPuzzle();
            else showReview();
        });
    }

    private void askNames() {
        boolean two = "Two players on this phone".equals(mode);
        if (two || "Play computer".equals(mode) || "Coach game".equals(mode)) {
            Winners.askChessNames(this, two, !computerWhite, this::refreshStatus);
        }
    }

    private void resetGame() {
        gameGeneration++;
        engine = "Offline puzzles".equals(mode)
                ? new ChessEngine(PuzzleCatalog.all().get(puzzleIndex % PuzzleCatalog.all().size()).fen)
                : new ChessEngine();
        moveHistory.clear();
        positions.clear();
        coachNotes.clear();
        positions.add(engine.copy());
        selectedSquare = -1;
        selectedMoves.clear();
        lastMove = null;
        finished = false;
        ratingRecorded = false;
        puzzleSecondMove = false;
        aiThinking = false;
        currentCoachHint = null;
        coachView.setText("");
        moveListView.setText("No moves yet");
        reviewButton.setEnabled("Offline puzzles".equals(mode));
        undoButton.setEnabled(false);
        boolean local = "Two players on this phone".equals(mode);
        boolean coach = "Coach game".equals(mode);
        levelSpinner.setEnabled("Play computer".equals(mode));
        sideSpinner.setEnabled("Play computer".equals(mode));
        undoButton.setText("Offline puzzles".equals(mode) ? "Try again" : "Undo");
        hintButton.setText("Offline puzzles".equals(mode) ? "Hint" : "Coach hint");
        reviewButton.setText("Offline puzzles".equals(mode) ? "Next" : "Review");
        hintButton.setEnabled(coach || "Offline puzzles".equals(mode));
        if ("Play computer".equals(mode)) {
            int choice = sideSpinner.getSelectedItemPosition();
            computerWhite = choice == 1 || choice == 2 && Math.random() < 0.5;
        } else {
            computerWhite = false;
        }
        updateBoard();
        if ("Offline puzzles".equals(mode)) {
            PuzzleCatalog.Puzzle puzzle = PuzzleCatalog.all().get(puzzleIndex % PuzzleCatalog.all().size());
            statusView.setText("Puzzle " + (puzzleIndex + 1) + "/" + PuzzleCatalog.all().size()
                    + " — " + puzzle.title);
            coachView.setText("Find the checkmate. Hint shows one winning move.");
        } else if (coach) scheduleCoachHint();
        else if (!local && !"Play computer".equals(mode)) {
            statusView.setText(mode.equals("Online play") ? "Add Firebase details in Chess Online · Server setup."
                    : mode.equals("Offline puzzles") ? "Puzzle pack is coming next" : "Choose a lesson");
        } else {
            refreshStatus();
        }
        updateRatingLabel();
        if ("Play computer".equals(mode) && computerWhite) requestComputerMove();
    }

    private void onSquareTapped(int square) {
        if (finished || aiThinking || "Lessons".equals(mode) || "Online play".equals(mode)) return;
        if ("Coach game".equals(mode) && currentCoachHint == null) {
            statusView.setText("Wait for the coach's best-move hint.");
            return;
        }
        if ("Play computer".equals(mode) && engine.isWhiteToMove() == computerWhite) return;
        if (selectedSquare >= 0) {
            for (ChessEngine.Move move : selectedMoves) {
                if (move.to == square) {
                    if (move.promotion != '\0') {
                        choosePromotion(move);
                    } else {
                        commitMove(move);
                    }
                    return;
                }
            }
        }
        char piece = engine.pieceAt(square);
        if (piece != '\0' && Character.isUpperCase(piece) == engine.isWhiteToMove()) {
            selectedSquare = square;
            selectedMoves = new ArrayList<>();
            for (ChessEngine.Move move : engine.legalMoves()) {
                if (move.from == square) selectedMoves.add(move);
            }
        } else {
            selectedSquare = -1;
            selectedMoves.clear();
        }
        updateBoard();
    }

    private void choosePromotion(ChessEngine.Move sample) {
        String[] choices = {"Queen", "Rook", "Bishop", "Knight"};
        char[] promotions = {'Q', 'R', 'B', 'N'};
        new AlertDialog.Builder(this)
                .setTitle("Choose a promotion")
                .setItems(choices, (dialog, index) -> commitMove(
                        new ChessEngine.Move(sample.from, sample.to, promotions[index])))
                .show();
    }

    private void commitMove(ChessEngine.Move move) {
        if ("Offline puzzles".equals(mode)) {
            ChessEngine trial = engine.copy();
            if (!trial.play(move)) {
                retryPuzzle();
                statusView.setText("Not mate yet — try again.");
                return;
            }
            if (trial.result() != ChessEngine.Result.CHECKMATE) {
                PuzzleCatalog.Puzzle puzzle = PuzzleCatalog.all().get(puzzleIndex % PuzzleCatalog.all().size());
                if (puzzle.mateIn != 2 || puzzleSecondMove || !hasForcedMateInOneForEveryReply(trial)) {
                    retryPuzzle();
                    statusView.setText("Not mate yet — try again.");
                    return;
                }
                if (!engine.play(move)) return;
                moveHistory.add(move);
                positions.add(engine.copy());
                ChessEngine.Move defense = trial.legalMoves().get(0);
                if (!engine.play(defense)) {
                    retryPuzzle();
                    statusView.setText("Puzzle error. Please try again.");
                    return;
                }
                moveHistory.add(defense);
                positions.add(engine.copy());
                lastMove = defense;
                puzzleSecondMove = true;
                refreshMoveList();
                updateBoard();
                statusView.setText("Good first move! Find checkmate.");
                coachView.setText("Now find the finishing move.");
                return;
            }
        }
        int evaluationBefore = engine.evaluateForSideToMove();
        boolean matchesHint = currentCoachHint != null && currentCoachHint.equals(move);
        boolean missedMate = !matchesHint && isMateMove(engine, currentCoachHint);
        String openingBefore = identifyOpening();
        if (!engine.play(move)) {
            statusView.setText("That move is not legal.");
            return;
        }
        lastMove = move;
        moveHistory.add(move);
        positions.add(engine.copy());
        selectedSquare = -1;
        selectedMoves.clear();
        if ("Coach game".equals(mode)) {
            int moverEvaluationAfter = -engine.evaluateForSideToMove();
            String note = gradeMove(move, matchesHint, missedMate, evaluationBefore,
                    moverEvaluationAfter, openingBefore);
            coachNotes.add(note);
            coachView.setText(note);
            currentCoachHint = null;
        }
        refreshMoveList();
        updateBoard();
        ChessEngine.Result result = engine.result();
        if (result != ChessEngine.Result.PLAYING && result != ChessEngine.Result.CHECK) {
            finished = true;
            showResult(result);
            reviewButton.setEnabled(true);
            return;
        }
        if (result == ChessEngine.Result.CHECK) {
            statusView.setText((engine.isWhiteToMove() ? "White" : "Black") + " is in check.");
        }
        if ("Play computer".equals(mode) && engine.isWhiteToMove() == computerWhite) {
            requestComputerMove();
        } else if ("Coach game".equals(mode)) {
            scheduleCoachHint();
        } else {
            refreshStatus();
        }
    }

    private void requestComputerMove() {
        if (finished || aiThinking) return;
        aiThinking = true;
        int generation = gameGeneration;
        statusView.setText("The computer is thinking…");
        updateBoard();
        ChessEngine searchPosition = engine.copy();
        int level = levelSpinner.getSelectedItemPosition();
        engineWorker.execute(() -> {
            List<ChessEngine.Move> legal = searchPosition.legalMoves();
            ChessEngine.Move choice;
            if (legal.isEmpty()) {
                choice = null;
            } else if (level == 0) {
                choice = legal.get((int) (Math.random() * legal.size()));
            } else {
                choice = searchPosition.bestMove(SEARCH_DEPTH[level]);
            }
            ChessEngine.Move finalChoice = choice;
            mainHandler.post(() -> {
                if (generation != gameGeneration) return;
                aiThinking = false;
                if (finished || finalChoice == null) {
                    refreshStatus();
                    return;
                }
                commitMove(finalChoice);
            });
        });
    }

    private void scheduleCoachHint() {
        if (finished || !"Coach game".equals(mode)) return;
        int generation = gameGeneration;
        ChessEngine snapshot = engine.copy();
        coachView.setText("Finding the best move…");
        engineWorker.execute(() -> {
            ChessEngine.Move best = snapshot.bestMove(3);
            mainHandler.post(() -> {
                if (generation != gameGeneration || finished || !"Coach game".equals(mode)
                        || engine.isWhiteToMove() != snapshot.isWhiteToMove()) return;
                currentCoachHint = best;
                coachView.setText(best == null ? "No legal moves." : "Coach's best move: " + best);
                refreshStatus();
            });
        });
    }

    private void showCoachHint() {
        if ("Offline puzzles".equals(mode)) {
            ChessEngine.Move hint;
            if (puzzleSecondMove) hint = findMateInOne(engine);
            else hint = PuzzleCatalog.all().get(puzzleIndex % PuzzleCatalog.all().size()).solution;
            coachView.setText(hint == null ? "No hint is available." : "Hint: look at " + hint + ".");
            return;
        }
        if (!"Coach game".equals(mode)) {
            coachView.setText("Coach help is only for Coach game. Never use it against a real person.");
            return;
        }
        if (currentCoachHint == null) scheduleCoachHint();
        else coachView.setText("Best move: " + currentCoachHint);
    }

    private void undo() {
        if ("Offline puzzles".equals(mode)) {
            retryPuzzle();
            return;
        }
        if (positions.size() < 2 || aiThinking) return;
        int removeCount = "Play computer".equals(mode) && positions.size() >= 3 ? 2 : 1;
        while (removeCount-- > 0 && positions.size() > 1) {
            positions.remove(positions.size() - 1);
            moveHistory.remove(moveHistory.size() - 1);
            if (!coachNotes.isEmpty()) coachNotes.remove(coachNotes.size() - 1);
        }
        engine = positions.get(positions.size() - 1).copy();
        lastMove = moveHistory.isEmpty() ? null : moveHistory.get(moveHistory.size() - 1);
        finished = false;
        puzzleSecondMove = false;
        selectedSquare = -1;
        selectedMoves.clear();
        refreshMoveList();
        updateBoard();
        if ("Coach game".equals(mode)) scheduleCoachHint();
        else refreshStatus();
        reviewButton.setEnabled(false);
        undoButton.setEnabled(!moveHistory.isEmpty());
    }

    private void showResult(ChessEngine.Result result) {
        if ("Offline puzzles".equals(mode) && result == ChessEngine.Result.CHECKMATE) {
            finished = true;
            statusView.setText("Correct! Checkmate.");
            coachView.setText("Great move. Tap Next for another puzzle.");
            reviewButton.setEnabled(true);
            return;
        }
        String message;
        switch (result) {
            case CHECKMATE:
                boolean whiteWon = !engine.isWhiteToMove();
                message = (whiteWon ? "White" : "Black") + " wins by checkmate.\n"
                        + Winners.chessResult(this, whiteWon, !"Two players on this phone".equals(mode), computerWhite);
                break;
            case STALEMATE: message = "Draw by stalemate."; break;
            case FIFTY_MOVE_DRAW: message = "Draw by the fifty-move rule."; break;
            case THREEFOLD_DRAW: message = "Draw by threefold repetition."; break;
            case INSUFFICIENT_MATERIAL: message = "Draw: not enough pieces to checkmate."; break;
            default: message = "Game finished.";
        }
        statusView.setText(message);
        recordGameRating(result);
        coachView.setText("Game over. Tap Review to see the moves.");
        reviewButton.setEnabled(!moveHistory.isEmpty());
    }

    private void refreshStatus() {
        if (finished) return;
        ChessEngine.Result result = engine.result();
        String side = engine.isWhiteToMove() ? "White" : "Black";
        if ("Play computer".equals(mode)) {
            boolean playerTurn = engine.isWhiteToMove() != computerWhite;
            statusView.setText(result == ChessEngine.Result.CHECK ? side + " is in check."
                    : playerTurn ? "Your move — you are " + side + "." : "Computer to move.");
        } else {
            statusView.setText(result == ChessEngine.Result.CHECK ? side + " is in check."
                    : side + " to move.");
        }
    }

    private void updateBoard() {
        boolean flipped;
        if ("Two players on this phone".equals(mode)) flipped = !engine.isWhiteToMove();
        else if ("Play computer".equals(mode)) flipped = !computerWhite;
        else if ("Offline puzzles".equals(mode)) flipped = !engine.isWhiteToMove();
        else flipped = false;
        board.setPosition(engine, flipped, selectedSquare, selectedMoves, lastMove);
        undoButton.setEnabled("Offline puzzles".equals(mode) || !moveHistory.isEmpty() && !aiThinking);
        hintButton.setEnabled("Coach game".equals(mode) || "Offline puzzles".equals(mode));
    }

    private void refreshMoveList() {
        if (moveHistory.isEmpty()) {
            moveListView.setText("No moves yet");
            return;
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < moveHistory.size(); i++) {
            if (i % 2 == 0) {
                if (text.length() > 0) text.append('\n');
                text.append(i / 2 + 1).append(". ");
            } else {
                text.append("   ");
            }
            text.append(moveHistory.get(i));
        }
        moveListView.setText(text.toString());
    }

    private String gradeMove(ChessEngine.Move move, boolean matchedHint, boolean missedMate,
                             int before, int after, String openingBefore) {
        if (!openingBefore.isEmpty()) return "Book — " + openingBefore + ". This is a known opening move.";
        int loss = before - after;
        String grade;
        String reason;
        if (missedMate) {
            grade = "Missed checkmate";
            reason = "There was a move that ended the game immediately.";
        } else if (matchedHint && move.promotion != '\0') {
            grade = "Brilliant";
            reason = "You found a strong promotion that keeps the king safe.";
        } else if (matchedHint) {
            grade = "Best";
            reason = "You chose the strongest move found by the coach.";
        } else if (loss > 350) {
            grade = "Blunder";
            reason = "This leaves a large amount of material or safety at risk.";
        } else if (loss > 180) {
            grade = "Mistake";
            reason = "A stronger move was available; check for undefended pieces.";
        } else if (loss > 70) {
            grade = "Inaccuracy";
            reason = "This is playable, but gives up some of your advantage.";
        } else if (loss <= 20) {
            grade = "Great";
            reason = "This is very close to the strongest move.";
        } else {
            grade = "Good";
            reason = "This keeps the position balanced.";
        }
        String note = grade + " — " + reason;
        coachView.setText(note);
        return note;
    }

    private boolean isMateMove(ChessEngine position, ChessEngine.Move move) {
        if (move == null) return false;
        ChessEngine after = position.copy();
        return after.play(move) && after.result() == ChessEngine.Result.CHECKMATE;
    }

    private String identifyOpening() {
        StringBuilder line = new StringBuilder();
        for (ChessEngine.Move move : moveHistory) line.append(move).append(' ');
        String moves = line.toString();
        if (moves.startsWith("e2e4 e7e5 g1f3 b8c6 f1b5")) return "Ruy Lopez";
        if (moves.startsWith("e2e4 e7e5 g1f3 b8c6 f1c4")) return "Italian Game";
        if (moves.startsWith("e2e4 c7c5")) return "Sicilian Defense";
        if (moves.startsWith("e2e4 e7e6")) return "French Defense";
        if (moves.startsWith("e2e4 c7c6")) return "Caro-Kann Defense";
        if (moves.startsWith("d2d4 d7d5 c2c4")) return "Queen's Gambit";
        if (moves.startsWith("d2d4 g8f6 c2c4 g7g6")) return "King's Indian Defense";
        return "";
    }

    private void showReview() {
        StringBuilder review = new StringBuilder();
        for (int i = 0; i < moveHistory.size(); i++) {
            review.append(i / 2 + 1).append(i % 2 == 0 ? ". " : "... ")
                    .append(moveHistory.get(i)).append('\n');
            if ("Coach game".equals(mode) && i < coachNotes.size()) {
                review.append("   ").append(coachNotes.get(i)).append('\n');
            }
        }
        if (review.length() == 0) review.append("No moves to review yet.");
        new AlertDialog.Builder(this)
                .setTitle("Game review")
                .setMessage(review.toString())
                .setPositiveButton("Done", null)
                .show();
    }

    private void recordGameRating(ChessEngine.Result result) {
        if (ratingRecorded || "Coach game".equals(mode) || "Offline puzzles".equals(mode)
                || "Online play".equals(mode)) return;
        ratingRecorded = true;
        RatingBook ratings = new RatingBook(this);
        double whiteScore = result == ChessEngine.Result.CHECKMATE
                ? (engine.isWhiteToMove() ? 0.0 : 1.0) : 0.5;
        if ("Two players on this phone".equals(mode)) {
            ratings.recordLocalGame("Player 1", "Player 2", whiteScore);
        } else {
            boolean playerWhite = !computerWhite;
            double playerScore = playerWhite ? whiteScore : 1.0 - whiteScore;
            int level = levelSpinner.getSelectedItemPosition();
            int opponentRating = new int[] {600, 900, 1200, 1500, 1800}[level];
            ratings.recordAgainstRating("Player", opponentRating, playerScore);
        }
        updateRatingLabel();
    }

    private void showLeaderboard() {
        List<String> rows = new RatingBook(this).leaderboard();
        StringBuilder message = new StringBuilder();
        for (String row : rows) message.append(row).append('\n');
        new AlertDialog.Builder(this)
                .setTitle("On this phone")
                .setMessage(message.length() == 0
                        ? "Everyone starts at 1200. Finish a game to add a rating." : message.toString())
                .setPositiveButton("Done", null)
                .show();
    }

    private void updateRatingLabel() {
        RatingBook ratings = new RatingBook(this);
        String name = "Two players on this phone".equals(mode) ? "Player 1" : "Player";
        ratingView.setText("Local rating · " + ratings.rating(name));
    }

    private void showLessons() {
        String[] lessons = {
                "Opening rules — develop your pieces, control the center, and castle early.",
                "Before every move — is your king safe, is a piece hanging, and what can your opponent do?",
                "Fork — one piece attacks two or more targets at once.",
                "Pin — a piece cannot move without exposing a more valuable piece or the king.",
                "Skewer — attack a valuable piece so it moves and reveals a target behind it.",
                "Endgames — activate your king and make passed pawns move.",
                "Study habits — review your own games, look for turning points, and learn from master games.",
                "From Magnus Carlsen's games — improve your pieces, keep the king safe, and keep creating useful pressure."
        };
        new AlertDialog.Builder(this)
                .setTitle("Short lessons")
                .setItems(lessons, (dialog, which) -> new AlertDialog.Builder(this)
                        .setTitle("Lesson")
                        .setMessage(lessons[which])
                        .setPositiveButton("Got it", null)
                        .show())
                .setNegativeButton("Close", null)
                .show();
    }

    private void retryPuzzle() {
        if (!"Offline puzzles".equals(mode)) return;
        engine = new ChessEngine(PuzzleCatalog.all().get(puzzleIndex % PuzzleCatalog.all().size()).fen);
        moveHistory.clear();
        positions.clear();
        positions.add(engine.copy());
        coachNotes.clear();
        finished = false;
        puzzleSecondMove = false;
        selectedSquare = -1;
        selectedMoves.clear();
        lastMove = null;
        moveListView.setText("No moves yet");
        statusView.setText("Puzzle " + (puzzleIndex + 1) + "/" + PuzzleCatalog.all().size() + " — Try again.");
        updateBoard();
        reviewButton.setEnabled(true);
    }

    private void nextPuzzle() {
        if (!"Offline puzzles".equals(mode)) return;
        puzzleIndex = (puzzleIndex + 1) % PuzzleCatalog.all().size();
        resetGame();
    }

    private boolean hasForcedMateInOneForEveryReply(ChessEngine position) {
        List<ChessEngine.Move> replies = position.legalMoves();
        if (replies.isEmpty()) return false;
        for (ChessEngine.Move reply : replies) {
            ChessEngine afterReply = position.copy();
            if (!afterReply.play(reply) || findMateInOne(afterReply) == null) return false;
        }
        return true;
    }

    private ChessEngine.Move findMateInOne(ChessEngine position) {
        for (ChessEngine.Move move : position.legalMoves()) {
            ChessEngine after = position.copy();
            if (after.play(move) && after.result() == ChessEngine.Result.CHECKMATE) return move;
        }
        return null;
    }

    private void showOnlineSetupMessage() {
        showFirebaseSetup();
    }

    private void showFirebaseSetup() {
        FirebaseConfig config = new FirebaseConfig(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(4));
        EditText databaseUrl = new EditText(this);
        databaseUrl.setSingleLine(true);
        databaseUrl.setHint("Firebase Realtime Database URL");
        databaseUrl.setText(config.databaseUrl());
        databaseUrl.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        form.addView(databaseUrl, matchWrap());
        EditText apiKey = new EditText(this);
        apiKey.setSingleLine(true);
        apiKey.setHint("Firebase Web API key");
        apiKey.setText(config.webApiKey());
        apiKey.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        form.addView(apiKey, matchWrap());
        EditText nickname = new EditText(this);
        nickname.setSingleLine(true);
        nickname.setHint("Nickname (up to 16 characters)");
        nickname.setText(config.nickname());
        nickname.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(16)});
        form.addView(nickname, matchWrap());
        TextView help = text("A parent should enter the Firebase URL and Web API key. "
                + "Use a nickname, never a full real name.", 13, MUTED, false);
        help.setPadding(0, dp(8), 0, 0);
        form.addView(help, matchWrap());

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Online play · Server setup")
                .setView(form)
                .setNegativeButton("Close", null)
                .setNeutralButton("Save", null)
                .setPositiveButton("Save & test", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                try {
                    validateAndSaveFirebase(config, databaseUrl, apiKey, nickname);
                    statusView.setText("Firebase settings saved on this phone.");
                    dialog.dismiss();
                } catch (IllegalArgumentException ex) {
                    databaseUrl.setError(ex.getMessage());
                }
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                try {
                    validateAndSaveFirebase(config, databaseUrl, apiKey, nickname);
                } catch (IllegalArgumentException ex) {
                    databaseUrl.setError(ex.getMessage());
                    return;
                }
                statusView.setText("Testing Firebase connection…");
                engineWorker.execute(() -> {
                    String outcome;
                    try {
                        outcome = config.verifyConnection();
                    } catch (Exception ex) {
                        outcome = ex.getMessage() == null ? "Firebase connection failed." : ex.getMessage();
                    }
                    String finalOutcome = outcome;
                    mainHandler.post(() -> {
                        statusView.setText(finalOutcome);
                        new AlertDialog.Builder(this).setTitle("Firebase setup")
                                .setMessage(finalOutcome).setPositiveButton("OK", null).show();
                    });
                });
            });
        });
        dialog.show();
    }

    private void validateAndSaveFirebase(FirebaseConfig config, EditText databaseUrl,
                                         EditText apiKey, EditText nickname) {
        if (databaseUrl.getText().toString().trim().isEmpty()) {
            databaseUrl.setError("Enter your Realtime Database URL.");
            throw new IllegalArgumentException("Database URL is required.");
        }
        if (apiKey.getText().toString().trim().isEmpty()) {
            apiKey.setError("Enter your Firebase Web API key.");
            throw new IllegalArgumentException("Web API key is required.");
        }
        if (nickname.length() > 16) {
            nickname.setError("Use 16 characters or fewer.");
            throw new IllegalArgumentException("Nickname is too long.");
        }
        config.save(databaseUrl.getText().toString(), apiKey.getText().toString(),
                nickname.getText().toString());
    }

    private void addLabel(LinearLayout parent, String label) {
        TextView view = text(label, 13, MUTED, true);
        view.setPadding(dp(2), dp(10), 0, dp(5));
        parent.addView(view);
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setBackground(roundBackground(PANEL, 12));
        spinner.setPadding(dp(8), 0, dp(8), 0);
        return spinner;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTransformationMethod(null);
        button.setTextSize(13);
        button.setTextColor(TEXT);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(roundBackground(PANEL, 14));
        return button;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private android.graphics.drawable.GradientDrawable roundBackground(int color, int radiusDp) {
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
    protected void onDestroy() {
        engineWorker.shutdownNow();
        super.onDestroy();
    }
}
