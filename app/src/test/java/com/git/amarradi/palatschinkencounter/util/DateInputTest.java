package com.git.amarradi.palatschinkencounter.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalTime;

public class DateInputTest {

    @Test
    public void flexibleDates() {
        LocalDate expected = LocalDate.of(2050, 1, 1);
        assertEquals(expected, DateInput.parseDate("01.01.2050"));
        assertEquals(expected, DateInput.parseDate("1.1.2050"));
        assertEquals(expected, DateInput.parseDate(" 1.1.50 "));
        assertEquals(expected, DateInput.parseDate("1-1-2050"));
        assertEquals(expected, DateInput.parseDate("1/1/2050"));
    }

    @Test
    public void invalidDates() {
        assertNull(DateInput.parseDate(""));
        assertNull(DateInput.parseDate(null));
        assertNull(DateInput.parseDate("31.02.2050"));
        assertNull(DateInput.parseDate("1.1"));
        assertNull(DateInput.parseDate("a.b.c"));
        assertNull(DateInput.parseDate("1.13.2050"));
    }

    @Test
    public void flexibleTimes() {
        assertEquals(LocalTime.NOON, DateInput.parseTime(""));
        assertEquals(LocalTime.NOON, DateInput.parseTime(null));
        assertEquals(LocalTime.of(8, 0), DateInput.parseTime("8"));
        assertEquals(LocalTime.of(8, 30), DateInput.parseTime("8:30"));
        assertEquals(LocalTime.of(8, 30), DateInput.parseTime("8.30"));
        assertEquals(LocalTime.of(23, 59, 59), DateInput.parseTime("23:59:59"));
    }

    @Test
    public void invalidTimes() {
        assertNull(DateInput.parseTime("24:00"));
        assertNull(DateInput.parseTime("12:60"));
        assertNull(DateInput.parseTime("x"));
        assertNull(DateInput.parseTime("1:2:3:4"));
    }

    @Test
    public void formatTime_showsSecondsOnlyWhenSet() {
        assertEquals("19:00", DateInput.formatTime(LocalTime.of(19, 0)));
        assertEquals("08:05", DateInput.formatTime(LocalTime.of(8, 5)));
        assertEquals("08:30:15", DateInput.formatTime(LocalTime.of(8, 30, 15)));
    }
}
