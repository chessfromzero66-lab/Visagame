package com.my.sicachess;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.Test;

public class HistoryDataTest {
    @Test
    public void cardsAreComplete() {
        for (String[] p : HistoryData.PEOPLE) assertEquals(4, p.length);
        for (String[] q : HistoryData.QUIZ) assertEquals(q[0], 4, new HashSet<>(Arrays.asList(q).subList(1, 5)).size());
        Set<Object> years = new HashSet<>();
        for (Object[] e : HistoryData.EVENTS) assertTrue("two events in " + e[0], years.add(e[0]));
        for (String[] p : HistoryData.PLACES) {
            List<String> c = HistoryData.choices(HistoryData.PLACES, 1, p[1], new Random(1));
            assertEquals(4, new HashSet<>(c).size());
            assertTrue(c.contains(p[1]));
        }
    }

    @Test
    public void scoresTheTimeline() {
        assertEquals(4, HistoryData.inPlace(Arrays.asList(0, 1, 2, 3)));
        assertEquals(2, HistoryData.inPlace(Arrays.asList(1, 0, 2, 3)));
        assertEquals("326 BCE", HistoryData.year(-326));
        assertEquals(4, new HashSet<>(HistoryData.round(new Random(3))).size());
    }
}
