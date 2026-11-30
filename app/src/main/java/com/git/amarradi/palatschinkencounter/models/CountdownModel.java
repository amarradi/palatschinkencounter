package com.git.amarradi.palatschinkencounter.models;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** A saved countdown: a title, the date/time it counts towards and when it was created. */
public class CountdownModel {

    private final long id;
    private final String title;
    private final LocalDateTime target;
    private final LocalDateTime created;

    public CountdownModel(long id, String title, LocalDateTime target, LocalDateTime created) {
        this.id = id;
        this.title = title;
        this.target = target;
        this.created = created;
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

    /** Start of the progress status: the moment the countdown was created. */
    public LocalDateTime getCreated() {
        return created;
    }
}
