package com.git.amarradi.palatschinkencounter;

import androidx.annotation.Nullable;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.Locale;

/**
 * Lenient parsing of typed dates and times, e.g. "1.1.2050", "01.01.50", "1-1-2050"
 * and "8", "8:30", "08:30:15". Formats back to "dd.MM.yyyy" / "HH:mm" or "HH:mm:ss".
 */
public final class DateInput {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.GERMAN);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.GERMAN);
    private static final DateTimeFormatter TIME_SHORT = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN);

    private DateInput() {
    }

    @Nullable
    public static LocalDate parseDate(@Nullable CharSequence text) {
        int[] parts = numbers(text, "[.\\-/ ]+", 3, 3);
        if (parts == null) {
            return null;
        }
        int year = parts[2] < 100 ? 2000 + parts[2] : parts[2];
        try {
            return LocalDate.of(year, parts[1], parts[0]);
        } catch (DateTimeException e) {
            return null;
        }
    }

    /** "08:30" for a time on the full minute, otherwise "08:30:15", as the countdown cards show it. */
    public static String formatTime(TemporalAccessor time) {
        return (time.get(ChronoField.SECOND_OF_MINUTE) == 0 ? TIME_SHORT : TIME).format(time);
    }

    /** The time used when only a date is given. */
    public static final LocalTime DEFAULT_TIME = LocalTime.NOON;

    /** An empty time means {@link #DEFAULT_TIME} (noon); returns null only for invalid input. */
    @Nullable
    public static LocalTime parseTime(@Nullable CharSequence text) {
        if (text == null || text.toString().trim().isEmpty()) {
            return DEFAULT_TIME;
        }
        int[] parts = numbers(text, "[:.]+", 1, 3);
        if (parts == null) {
            return null;
        }
        try {
            return LocalTime.of(parts[0], parts.length > 1 ? parts[1] : 0, parts.length > 2 ? parts[2] : 0);
        } catch (DateTimeException e) {
            return null;
        }
    }

    @Nullable
    private static int[] numbers(@Nullable CharSequence text, String separators, int min, int max) {
        if (text == null) {
            return null;
        }
        String trimmed = text.toString().trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String[] tokens = trimmed.split(separators);
        if (tokens.length < min || tokens.length > max) {
            return null;
        }
        int[] result = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            if (!tokens[i].matches("\\d{1,4}")) {
                return null;
            }
            result[i] = Integer.parseInt(tokens[i]);
        }
        return result;
    }
}
