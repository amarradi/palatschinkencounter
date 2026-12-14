package com.git.amarradi.palatschinkencounter.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** A row of the countdown table; {@link CountdownStore} turns it into a {@code CountdownModel}. */
@Entity(tableName = "countdowns", indices = @Index(value = "target", name = "countdowns_target"))
class CountdownEntity {

    @PrimaryKey
    public long id;

    @NonNull
    public String title = "";

    /** Date and time as {@link CountdownStore#DATE_TIME}, so the text sorts by time. */
    @NonNull
    public String target = "";

    /** Start of the progress bar, as {@link CountdownStore#DATE_TIME}. */
    @NonNull
    public String created = "";

    @ColumnInfo(name = "time_set", defaultValue = "1")
    public boolean timeSet = true;

    /** {@link CountdownColor#key}; empty for the default color. */
    @NonNull
    @ColumnInfo(defaultValue = "")
    public String color = "";

    /** Counts up from {@link #target} (its start) instead of down to it. */
    @ColumnInfo(name = "count_up", defaultValue = "0")
    public boolean countUp;

    /** The card is collapsed to two lines. */
    @ColumnInfo(defaultValue = "0")
    public boolean collapsed;
}
