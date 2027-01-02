package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.Test;

public class SocialQuestionsTest {
    private static final String BOOK = "The French Revolution began in the year 1789 in the city of Paris. "
            + "Many people stormed the Bastille, which was a prison used by the king. "
            + "Napoleon Bonaparte became the emperor of France in the year 1804. "
            + "The army of Napoleon Bonaparte was defeated at Waterloo in the year 1815. "
            + "The First World War started in Europe during the year 1914. "
            + "India got its independence from British rule in the year 1947.";

    @Test
    public void makesQuestionsOnlyFromTheBook() {
        SocialQuestions q = new SocialQuestions(BOOK);
        assertEquals(6, q.sentences.size());
        assertTrue(q.names.containsKey("Napoleon Bonaparte"));
        for (SocialQuestions.Question one : q.quiz(8, new Random(1))) {
            assertTrue(one.choices.contains(one.answer));
            assertTrue(BOOK.contains(one.because));
            assertTrue(one.ask.contains("_____"));
        }
        assertTrue(!q.whoAmI(6, new Random(1)).isEmpty());
        assertEquals(4, q.timeline(new Random(1)).size());
        assertTrue(new SocialQuestions("Too short.").quiz(8, new Random(1)).isEmpty());
    }
}
