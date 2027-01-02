package com.my.sicachess;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Makes questions from the book's own sentences. Nothing is made up. Plain Java. */
final class SocialQuestions {
    private static final String BLANK = "_____";
    private static final Pattern YEAR = Pattern.compile("\\b(?:1[0-9]{3}|20[0-4][0-9])\\b");
    private static final Pattern NAME = Pattern.compile("\\b[A-Z][a-z]+(?: (?:of |the )?[A-Z][a-z]+)*\\b");
    private static final String STOP = "(?:The|This|That|These|Those|They|Their|There|Then|When|While|Where|What|Which|Who|How|Why"
            + "|He|She|His|Her|It|Its|In|On|At|As|After|Before|During|Since|From|For|With|By|But|And|Also|However|Thus|Hence"
            + "|Although|Because|If|So|Some|Many|Most|Each|Every|All|Other|Another|One|Two|Three|First|Second|Later|Today"
            + "|Lesson|Unit|Chapter|Figure|Fig|Table|Activity|Exercise|Answer|Choose|Fill|Match|Write|Let|We|You|Our|Find)";

    final List<String> sentences = new ArrayList<>();
    /** Each name, with the sentences that mention it. */
    final Map<String, List<String>> names = new LinkedHashMap<>();
    private final Map<String, String> years = new LinkedHashMap<>();

    static final class Question {
        final String ask, answer, because;
        final List<String> choices;

        Question(String ask, String answer, List<String> choices, String because) {
            this.ask = ask;
            this.answer = answer;
            this.choices = choices;
            this.because = because;
        }
    }

    SocialQuestions(String book) {
        String flat = book.replaceAll("-\\s*\\n\\s*(?=[a-z])", "").replaceAll("\\s+", " ");
        LinkedHashSet<String> found = new LinkedHashSet<>();
        for (String part : flat.split("(?<=[.!])\\s+(?=[A-Z])")) {
            String s = part.trim();
            if (s.length() < 40 || s.length() > 220 || !s.endsWith(".") || s.contains("?") || s.contains("..")
                    || s.replaceAll("[A-Za-z ]", "").length() > s.length() / 5) continue;
            found.add(s);
        }
        sentences.addAll(found);
        for (String s : sentences) {
            Matcher y = YEAR.matcher(s);
            if (y.find() && !years.containsKey(y.group())) years.put(y.group(), s);
            Matcher m = NAME.matcher(s);
            while (m.find()) {
                String name = m.group().replaceFirst("^(?:" + STOP + ")(?: |$)", "");
                // A single capital word at the start of a sentence is often not a name.
                if (name.length() < 4 || name.matches(STOP) || (m.start() == 0 && !name.contains(" "))) continue;
                List<String> in = names.get(name);
                if (in == null) names.put(name, in = new ArrayList<>());
                if (!in.contains(s)) in.add(s);
            }
        }
    }

    private static String hide(String sentence, String word) {
        return sentence.replaceAll("\\b" + Pattern.quote(word) + "\\b", BLANK);
    }

    private List<String> choices(String answer, List<String> pool, int count, Random random) {
        List<String> others = new ArrayList<>(pool);
        others.remove(answer);
        others.removeIf(o -> o.contains(answer) || answer.contains(o));
        Collections.shuffle(others, random);
        List<String> out = new ArrayList<>(others.subList(0, Math.min(count - 1, others.size())));
        out.add(answer);
        Collections.shuffle(out, random);
        return out;
    }

    /** Fill in a year or a name. */
    List<Question> quiz(int count, Random random) {
        List<Question> all = new ArrayList<>();
        for (Map.Entry<String, String> y : years.entrySet()) {
            if (years.size() < 3) break;
            all.add(new Question(hide(y.getValue(), y.getKey()), y.getKey(),
                    new ArrayList<>(years.keySet()), y.getValue()));
        }
        for (Map.Entry<String, List<String>> n : names.entrySet()) {
            if (names.size() < 3) break;
            String s = n.getValue().get(random.nextInt(n.getValue().size()));
            all.add(new Question(hide(s, n.getKey()), n.getKey(), new ArrayList<>(names.keySet()), s));
        }
        return pick(all, count, random);
    }

    /** "Who or what am I?" with up to three clues from the book. Names used most make the best ones. */
    List<Question> whoAmI(int count, Random random) {
        List<Question> all = new ArrayList<>();
        for (Map.Entry<String, List<String>> n : names.entrySet()) {
            if (names.size() < 3 || n.getValue().size() < 2) continue;
            StringBuilder clues = new StringBuilder();
            for (String s : n.getValue().subList(0, Math.min(3, n.getValue().size()))) {
                clues.append("• ").append(hide(s, n.getKey())).append('\n');
            }
            all.add(new Question(clues.toString().trim(), n.getKey(), new ArrayList<>(names.keySet()), n.getValue().get(0)));
        }
        return pick(all, count, random);
    }

    private List<Question> pick(List<Question> all, int count, Random random) {
        Collections.shuffle(all, random);
        List<Question> out = new ArrayList<>(all.subList(0, Math.min(count, all.size())));
        for (int i = 0; i < out.size(); i++) {
            Question q = out.get(i);
            out.set(i, new Question(q.ask, q.answer, choices(q.answer, q.choices, 4, random), q.because));
        }
        return out;
    }

    /** Four events with different years, as {year, sentence without the year}. Empty when there are too few. */
    List<String[]> timeline(Random random) {
        List<String[]> out = new ArrayList<>();
        if (years.size() < 4) return out;
        List<String> keys = new ArrayList<>(years.keySet());
        Collections.shuffle(keys, random);
        for (String y : keys) {
            String s = years.get(y);
            // Another year left in the sentence would give the order away.
            String shown = YEAR.matcher(s).replaceAll(BLANK);
            out.add(new String[]{y, shown});
            if (out.size() == 4) break;
        }
        return out;
    }
}
