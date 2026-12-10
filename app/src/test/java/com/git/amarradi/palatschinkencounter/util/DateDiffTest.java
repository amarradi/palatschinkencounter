package com.git.amarradi.palatschinkencounter.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDateTime;

public class DateDiffTest {

    private static LocalDateTime dt(int y, int mo, int d, int h, int mi, int s) {
        return LocalDateTime.of(y, mo, d, h, mi, s);
    }

    private static void assertDiff(DateDiff diff, long y, long mo, long w, long d, long h, long mi, long s) {
        assertEquals("years", y, diff.years);
        assertEquals("months", mo, diff.months);
        assertEquals("weeks", w, diff.weeks);
        assertEquals("days", d, diff.days);
        assertEquals("hours", h, diff.hours);
        assertEquals("minutes", mi, diff.minutes);
        assertEquals("seconds", s, diff.seconds);
    }

    @Test
    public void exampleFromRequest() {
        DateDiff diff = DateDiff.between(dt(2026, 11, 29, 0, 0, 0), dt(2028, 1, 1, 23, 59, 59));
        assertDiff(diff, 1, 1, 0, 3, 23, 59, 59);
        assertFalse(diff.past);
    }

    @Test
    public void samePoint_isAllZero() {
        DateDiff diff = DateDiff.between(dt(2028, 1, 1, 0, 0, 0), dt(2028, 1, 1, 0, 0, 0));
        assertDiff(diff, 0, 0, 0, 0, 0, 0, 0);
        assertFalse(diff.past);
    }

    @Test
    public void targetInPast_sameAmountsAndPastFlag() {
        DateDiff diff = DateDiff.between(dt(2028, 1, 1, 23, 59, 59), dt(2026, 11, 29, 0, 0, 0));
        assertDiff(diff, 1, 1, 0, 3, 23, 59, 59);
        assertTrue(diff.past);
    }

    @Test
    public void daysAreSplitIntoWeeks() {
        assertDiff(DateDiff.between(dt(2027, 3, 1, 0, 0, 0), dt(2027, 3, 18, 0, 0, 0)),
                0, 0, 2, 3, 0, 0, 0);
    }

    @Test
    public void leapYearAndMonthEnds() {
        assertDiff(DateDiff.between(dt(2028, 1, 31, 0, 0, 0), dt(2028, 2, 29, 0, 0, 0)),
                0, 0, 4, 1, 0, 0, 0);
        assertDiff(DateDiff.between(dt(2028, 2, 29, 0, 0, 0), dt(2029, 2, 28, 0, 0, 0)),
                0, 11, 4, 2, 0, 0, 0);
        assertDiff(DateDiff.between(dt(2028, 2, 29, 0, 0, 0), dt(2029, 3, 1, 0, 0, 0)),
                1, 0, 0, 1, 0, 0, 0);
    }

    @Test
    public void timeCrossingMidnight() {
        assertDiff(DateDiff.between(dt(2027, 6, 1, 22, 30, 15), dt(2027, 6, 2, 1, 15, 10)),
                0, 0, 0, 0, 2, 44, 55);
    }

    @Test
    public void progress_betweenStartAndTarget() {
        LocalDateTime start = dt(2026, 11, 28, 0, 0, 0);
        LocalDateTime target = dt(2026, 12, 2, 0, 0, 0);
        assertEquals(0.0, DateDiff.progress(start, target, start), 1e-9);
        assertEquals(0.25, DateDiff.progress(start, target, dt(2026, 11, 29, 0, 0, 0)), 1e-9);
        assertEquals(1.0, DateDiff.progress(start, target, target), 1e-9);
        assertEquals("After the target it stays done", 1.0,
                DateDiff.progress(start, target, dt(2030, 1, 1, 0, 0, 0)), 1e-9);
        assertEquals("Before the start nothing is done", 0.0,
                DateDiff.progress(start, target, dt(2026, 1, 1, 0, 0, 0)), 1e-9);
    }
}
