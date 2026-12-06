package com.git.amarradi.palatschinkencounter.util;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Splits the time between two points into years, months, weeks, days, hours, minutes and seconds.
 * Works on {@link LocalDateTime}, so daylight saving changes do not cause jumps.
 */
public final class DateDiff {

    public final long years;
    public final long months;
    public final long weeks;
    public final long days;
    public final long hours;
    public final long minutes;
    public final long seconds;
    /** True if {@code to} lies before {@code from} (the target has already passed). */
    public final boolean past;

    private DateDiff(long years, long months, long weeks, long days,
                     long hours, long minutes, long seconds, boolean past) {
        this.years = years;
        this.months = months;
        this.weeks = weeks;
        this.days = days;
        this.hours = hours;
        this.minutes = minutes;
        this.seconds = seconds;
        this.past = past;
    }

    /**
     * How much of the way from {@code start} to {@code target} is done at {@code now}, from 0 to 1.
     * A target at or before the start counts as done once it is reached.
     */
    public static double progress(LocalDateTime start, LocalDateTime target, LocalDateTime now) {
        if (!now.isBefore(target)) {
            return 1;
        }
        long total = start.until(target, ChronoUnit.SECONDS);
        if (total <= 0) {
            return 0;
        }
        long done = start.until(now, ChronoUnit.SECONDS);
        return Math.max(0, Math.min(1, (double) done / total));
    }

    public static DateDiff between(LocalDateTime from, LocalDateTime to) {
        boolean past = to.isBefore(from);
        LocalDateTime start = past ? to : from;
        LocalDateTime end = past ? from : to;

        long years = start.until(end, ChronoUnit.YEARS);
        start = start.plusYears(years);
        long months = start.until(end, ChronoUnit.MONTHS);
        start = start.plusMonths(months);
        long totalDays = start.until(end, ChronoUnit.DAYS);
        start = start.plusDays(totalDays);
        long rest = start.until(end, ChronoUnit.SECONDS);

        return new DateDiff(years, months, totalDays / 7, totalDays % 7,
                rest / 3600, (rest % 3600) / 60, rest % 60, past);
    }
}
