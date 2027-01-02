package com.my.sicachess;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.MotionEvent;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The Social test: your own book and map, four rounds, and your progress. All of it stays on the phone. */
public class SocialActivity extends Activity {
    private static final String[] ROUNDS = {"Who Am I?", "Timeline Race", "History Quiz", "Map Hunt"};
    private static final int BOOK = 1, PHOTOS = 2, MAP = 3, MAX_PAGES = 60;

    private final Random random = new Random();
    private android.widget.LinearLayout page;
    private boolean home = true;
    private volatile boolean closed;
    private int round, at, score, total;
    private List<SocialQuestions.Question> questions;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        menu();
    }

    @Override
    protected void onDestroy() {
        closed = true;
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (home) super.onBackPressed();
        else menu();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("social", MODE_PRIVATE);
    }

    private File book() {
        return new File(getFilesDir(), "social-book.txt");
    }

    private File map() {
        return new File(getFilesDir(), "social-map");
    }

    private String text() {
        try {
            return new String(Files.readAllBytes(book().toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    // ---- screen pieces ----

    private void screen(String title) {
        home = false;
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setBackgroundColor(0xff12151d);
        scroll.setFillViewport(true);
        page = new android.widget.LinearLayout(this);
        page.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        page.setPadding(pad, pad, pad, pad * 2);
        scroll.addView(page);
        setContentView(scroll);
        say(title, 24);
    }

    private TextView say(String words, int size) {
        TextView view = new TextView(this);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(0xffffffff);
        view.setPadding(0, 8, 0, 16);
        page.addView(view);
        return view;
    }

    private android.widget.Button button(String label, int color, Runnable tap) {
        android.widget.Button b = new android.widget.Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(0xffffffff);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        page.addView(b);
        b.setOnClickListener(v -> tap.run());
        return b;
    }

    private void menu() {
        screen("📚 Social");
        home = true;
        int level = prefs().getInt("level", 1);
        say("Level " + level + " of 3. Right answers raise it, mistakes lower it.", 15);
        for (int i = 0; i < ROUNDS.length; i++) {
            int which = i;
            String best = prefs().getString("best" + i, "");
            button("Round " + (i + 1) + ": " + ROUNDS[i] + (best.isEmpty() ? "" : "  •  last " + best), 0xff92400e, () -> begin(which));
        }
        say(book().length() > 0 ? "✅ Book added" : "No book yet", 15);
        button("📕 Add book (PDF)", 0xff2563eb, () -> choose(BOOK, "application/pdf", false));
        button("📷 Add book page photos", 0xff2563eb, () -> choose(PHOTOS, "image/*", true));
        say(map().length() > 0 ? "✅ Map added, " + places().length() + " places marked" : "No map yet", 15);
        button("🗺 Add map image", 0xff0f766e, () -> choose(MAP, "image/*", false));
        if (map().length() > 0) button("📍 Mark places on the map", 0xff0f766e, this::mark);
        button("Home", 0xff303746, this::finish);
    }

    private void choose(int code, String type, boolean many) {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(type).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, many), code);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "No file picker on this phone.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (result != RESULT_OK || data == null) return;
        List<Uri> picked = new ArrayList<>();
        ClipData many = data.getClipData();
        if (many != null) {
            for (int i = 0; i < many.getItemCount(); i++) picked.add(many.getItemAt(i).getUri());
        } else if (data.getData() != null) {
            picked.add(data.getData());
        }
        if (picked.isEmpty()) return;
        if (code == MAP) {
            try {
                copy(picked.get(0), map());
                prefs().edit().remove("places").apply();
                mark();
            } catch (IOException e) {
                Toast.makeText(this, "Could not open that picture.", Toast.LENGTH_LONG).show();
            }
        } else if (code == BOOK) {
            read(picked.get(0), null);
        } else {
            read(null, picked);
        }
    }

    private void copy(Uri from, File to) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(from); OutputStream out = new FileOutputStream(to)) {
            if (in == null) throw new IOException("empty");
            byte[] block = new byte[8192];
            for (int n; (n = in.read(block)) > 0; ) out.write(block, 0, n);
        }
    }

    // ---- reading the book ----

    private void read(Uri pdf, List<Uri> photos) {
        screen("Reading your book");
        TextView progress = say("Starting…", 18);
        say("This can take a few minutes. Keep this screen open.", 15);
        new Thread(() -> {
            TextRecognizer reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            StringBuilder all = new StringBuilder();
            String error = "";
            File copy = new File(getCacheDir(), "social.pdf");
            try {
                if (pdf != null) {
                    copy(pdf, copy);
                    try (ParcelFileDescriptor file = ParcelFileDescriptor.open(copy, ParcelFileDescriptor.MODE_READ_ONLY);
                            PdfRenderer renderer = new PdfRenderer(file)) {
                        int pages = Math.min(MAX_PAGES, renderer.getPageCount());
                        for (int i = 0; i < pages && !closed; i++) {
                            String now = "Page " + (i + 1) + " of " + pages;
                            runOnUiThread(() -> progress.setText(now));
                            try (PdfRenderer.Page one = renderer.openPage(i)) {
                                int width = 1400, height = Math.max(1, width * one.getHeight() / one.getWidth());
                                Bitmap picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
                                picture.eraseColor(Color.WHITE);
                                one.render(picture, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                                all.append(Tasks.await(reader.process(InputImage.fromBitmap(picture, 0))).getText()).append('\n');
                                picture.recycle();
                            }
                        }
                    }
                } else {
                    for (int i = 0; i < Math.min(MAX_PAGES, photos.size()) && !closed; i++) {
                        String now = "Photo " + (i + 1) + " of " + photos.size();
                        runOnUiThread(() -> progress.setText(now));
                        all.append(Tasks.await(reader.process(InputImage.fromFilePath(this, photos.get(i)))).getText()).append('\n');
                    }
                }
            } catch (Exception | OutOfMemoryError e) {
                error = "Could not read all of it. Try fewer pages or clearer photos.";
            }
            reader.close();
            copy.delete();
            String problem = error;
            int sentences = new SocialQuestions(all.toString()).sentences.size();
            runOnUiThread(() -> {
                if (closed) return;
                if (sentences >= 5) {
                    try {
                        Files.write(book().toPath(), all.toString().getBytes(StandardCharsets.UTF_8));
                    } catch (IOException e) {
                        Toast.makeText(this, "Could not save the book.", Toast.LENGTH_LONG).show();
                    }
                    Toast.makeText(this, sentences + " sentences read. " + problem, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, problem.isEmpty() ? "I could not read enough English text." : problem, Toast.LENGTH_LONG).show();
                }
                menu();
            });
        }).start();
    }

    // ---- the four rounds ----

    private void begin(int which) {
        round = which;
        at = score = 0;
        if (which == 3) {
            mapRound();
            return;
        }
        if (book().length() == 0) {
            Toast.makeText(this, "Add your book first.", Toast.LENGTH_SHORT).show();
            return;
        }
        SocialQuestions made = new SocialQuestions(text());
        if (which == 1) {
            total = 3;
            timeline(made);
            return;
        }
        questions = which == 0 ? made.whoAmI(6, random) : made.quiz(8, random);
        total = questions.size();
        if (total == 0) {
            Toast.makeText(this, "Add more pages of the book for this round.", Toast.LENGTH_LONG).show();
            return;
        }
        question();
    }

    private void level(boolean right) {
        int level = prefs().getInt("level", 1), run = right ? prefs().getInt("run", 0) + 1 : 0;
        if (!right) level = Math.max(1, level - 1);
        else if (run >= 3 && level < 3) {
            level++;
            run = 0;
        }
        prefs().edit().putInt("level", level).putInt("run", run).apply();
    }

    private void question() {
        if (at >= total) {
            end();
            return;
        }
        SocialQuestions.Question q = questions.get(at);
        screen(ROUNDS[round] + "  " + (at + 1) + "/" + total);
        say(q.ask, 19);
        List<String> choices = new ArrayList<>(q.choices);
        // The easy level shows one wrong answer less.
        if (prefs().getInt("level", 1) == 1 && choices.size() > 3) {
            for (int i = 0; i < choices.size(); i++) {
                if (!choices.get(i).equals(q.answer)) {
                    choices.remove(i);
                    break;
                }
            }
        }
        // At the top level the answer is typed, not chosen.
        if (prefs().getInt("level", 1) == 3) {
            EditText field = new EditText(this);
            field.setHint("Type the answer");
            field.setTextColor(0xffffffff);
            field.setHintTextColor(0xff8c93a5);
            field.setSingleLine();
            page.addView(field);
            button("Check", 0xff28785d, () -> answered(q, field.getText().toString().trim().equalsIgnoreCase(q.answer)));
        } else {
            for (String c : choices) button(c, 0xff303746, () -> answered(q, c.equals(q.answer)));
        }
        button("Bad question, skip it", 0xff4b5563, () -> {
            questions.remove(at);
            total--;
            question();
        });
    }

    private void answered(SocialQuestions.Question q, boolean right) {
        level(right);
        at++;
        if (right) {
            score++;
            screen("✅ Correct!");
        } else {
            screen("❌ The answer is " + q.answer);
            say("The book says:\n" + q.because, 18);
        }
        button("Next", 0xff28785d, this::question);
    }

    private void end() {
        if (total > 0) prefs().edit().putString("best" + round, score + "/" + total).apply();
        screen("🏁 " + ROUNDS[round] + ": " + score + " of " + total);
        say(score * 2 >= total ? "Well done. Try the next round." : "Read the chapter once more and try again.", 18);
        button("Play again", 0xff28785d, () -> begin(round));
        button("All rounds", 0xff303746, this::menu);
    }

    private void timeline(SocialQuestions made) {
        if (at >= total) {
            end();
            return;
        }
        List<String[]> events = made.timeline(random);
        if (events.isEmpty()) {
            Toast.makeText(this, "The book pages need at least four different years.", Toast.LENGTH_LONG).show();
            menu();
            return;
        }
        List<String[]> order = new ArrayList<>(events);
        Collections.sort(order, (a, b) -> a[0].compareTo(b[0]));
        screen("Timeline Race  " + (at + 1) + "/" + total);
        say("Tap the oldest first.", 16);
        int[] next = {0};
        boolean[] clean = {true};
        for (String[] e : events) {
            android.widget.Button[] b = new android.widget.Button[1];
            b[0] = button(e[1], 0xff303746, () -> {
                if (!e[0].equals(order.get(next[0])[0])) {
                    clean[0] = false;
                    Toast.makeText(this, "Not yet. Something is older.", Toast.LENGTH_SHORT).show();
                    return;
                }
                b[0].setText(e[0] + ": " + e[1]);
                b[0].setEnabled(false);
                if (++next[0] < order.size()) return;
                level(clean[0]);
                if (clean[0]) score++;
                at++;
                button("Next", 0xff28785d, () -> timeline(made));
            });
        }
    }

    // ---- the map ----

    private JSONArray places() {
        try {
            return new JSONArray(prefs().getString("places", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private Bitmap picture() {
        BitmapFactory.Options size = new BitmapFactory.Options();
        size.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(map().getPath(), size);
        BitmapFactory.Options small = new BitmapFactory.Options();
        small.inSampleSize = 1;
        while (size.outWidth / small.inSampleSize > 1600 || size.outHeight / small.inSampleSize > 1600) small.inSampleSize *= 2;
        return BitmapFactory.decodeFile(map().getPath(), small);
    }

    private interface Tapped {
        /** Where the map was touched, from 0 to 1 across and down. */
        void at(float x, float y, Canvas draw, int width, int height);
    }

    private void showMap(Bitmap original, Tapped tapped) {
        Bitmap drawn = original.copy(Bitmap.Config.ARGB_8888, true);
        ImageView view = new ImageView(this);
        view.setImageBitmap(drawn);
        view.setAdjustViewBounds(true);
        view.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float[] p = {e.getX(), e.getY()};
                android.graphics.Matrix back = new android.graphics.Matrix();
                view.getImageMatrix().invert(back);
                back.mapPoints(p);
                float x = p[0] / drawn.getWidth(), y = p[1] / drawn.getHeight();
                if (x >= 0 && x <= 1 && y >= 0 && y <= 1) {
                    tapped.at(x, y, new Canvas(drawn), drawn.getWidth(), drawn.getHeight());
                    view.invalidate();
                }
            }
            return true;
        });
        page.addView(view);
    }

    private static void dot(Canvas draw, float x, float y, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        draw.drawCircle(x * draw.getWidth(), y * draw.getHeight(), draw.getWidth() / 60f, paint);
    }

    private void mark() {
        Bitmap original = picture();
        if (original == null) {
            Toast.makeText(this, "Could not open that picture.", Toast.LENGTH_LONG).show();
            menu();
            return;
        }
        screen("Mark places");
        say("Tap a place on the map and type its name.", 15);
        TextView count = say(places().length() + " places marked", 15);
        showMap(original, (x, y, draw, width, height) -> {
            EditText name = new EditText(this);
            new AlertDialog.Builder(this).setTitle("Name of this place").setView(name)
                    .setPositiveButton("Save", (d, w) -> {
                        String words = name.getText().toString().trim();
                        if (words.isEmpty()) return;
                        try {
                            prefs().edit().putString("places", places().put(new JSONObject()
                                    .put("name", words).put("x", x).put("y", y)).toString()).apply();
                        } catch (JSONException ignored) { }
                        count.setText(places().length() + " places marked. Last: " + words);
                    })
                    .setNegativeButton("Cancel", null).show();
        });
        button("Done", 0xff28785d, this::menu);
        button("Clear all places", 0xff9f1239, () -> {
            prefs().edit().remove("places").apply();
            mark();
        });
    }

    private void mapRound() {
        JSONArray saved = places();
        if (map().length() == 0 || saved.length() < 3) {
            Toast.makeText(this, "Add a map and mark at least three places.", Toast.LENGTH_LONG).show();
            return;
        }
        List<JSONObject> order = new ArrayList<>();
        for (int i = 0; i < saved.length(); i++) order.add(saved.optJSONObject(i));
        Collections.shuffle(order, random);
        total = Math.min(8, order.size());
        find(order, picture());
    }

    private void find(List<JSONObject> order, Bitmap original) {
        if (at >= total || original == null) {
            end();
            return;
        }
        JSONObject place = order.get(at);
        screen("Map Hunt  " + (at + 1) + "/" + total);
        say("Tap: " + place.optString("name"), 22);
        boolean[] done = {false};
        showMap(original, (x, y, draw, width, height) -> {
            if (done[0]) return;
            done[0] = true;
            double px = place.optDouble("x"), py = place.optDouble("y");
            // A harder level needs a closer tap.
            double near = 0.11 - 0.02 * prefs().getInt("level", 1);
            boolean right = Math.hypot((x - px) * width, (y - py) * height) <= near * width;
            level(right);
            if (right) score++;
            at++;
            dot(draw, x, y, right ? 0xff22c55e : 0xffef4444);
            dot(draw, (float) px, (float) py, 0xff2563eb);
            say(right ? "✅ Correct!" : "❌ The blue dot is " + place.optString("name") + ".", 18);
            button("Next", 0xff28785d, () -> find(order, original));
        });
    }
}
