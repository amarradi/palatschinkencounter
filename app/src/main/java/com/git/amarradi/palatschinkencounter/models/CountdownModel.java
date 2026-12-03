package com.git.amarradi.palatschinkencounter.models;

import com.git.amarradi.palatschinkencounter.CountdownColor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A saved countdown: a title, the date/time it counts towards and when it started. */
public class CountdownModel {

    private final long id;
    private final String title;
    private final LocalDateTime target;
    private final LocalDateTime created;
    private final boolean timeSet;
    private final CountdownColor color;

    public CountdownModel(long id, String title, LocalDateTime target, LocalDateTime created, boolean timeSet,
                          CountdownColor color) {
        this.id = id;
        this.title = title;
        this.target = target;
        this.created = created;
        this.timeSet = timeSet;
        this.color = color;
    }

    public CountdownModel(long id, String title, LocalDateTime target, LocalDateTime created, boolean timeSet) {
        this(id, title, target, created, timeSet, CountdownColor.DEFAULT);
    }

    public CountdownModel(long id, String title, LocalDateTime target, LocalDateTime created) {
        this(id, title, target, created, true);
    }

    /** For countdowns saved without a creation date: the id is the creation time in millis. */
    public CountdownModel(long id, String title, LocalDateTime target) {
        this(id, title, target, LocalDateTime.ofInstant(Instant.ofEpochMilli(id), ZoneId.systemDefault()));
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public LocalDateTime getTarget() {
        return target;
    }

    /**
     * Start of the progress status: chosen by the user, otherwise the day the countdown was
     * created at noon (older countdowns: the moment they were created).
     */
    public LocalDateTime getCreated() {
        return created;
    }

    /** False when the user gave only a date; the target time is then noon and is not shown. */
    public boolean isTimeSet() {
        return timeSet;
    }

    public CountdownColor getColor() {
        return color;
    }
}
