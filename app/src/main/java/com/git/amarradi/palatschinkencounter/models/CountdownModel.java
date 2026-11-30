package com.git.amarradi.palatschinkencounter.models;

import java.time.LocalDateTime;

/** A saved countdown: a title and the date/time it counts towards. */
public class CountdownModel {

    private final long id;
    private final String title;
    private final LocalDateTime target;

    public CountdownModel(long id, String title, LocalDateTime target) {
        this.id = id;
        this.title = title;
        this.target = target;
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
}
