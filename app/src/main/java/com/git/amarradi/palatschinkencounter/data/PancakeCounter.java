package com.git.amarradi.palatschinkencounter.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/** The pancakes counted so far and the day of the last one; the table has only this one row. */
@Entity(tableName = "pancake_counter")
public class PancakeCounter {

    /** Always {@link #ID}: there is a single counter. */
    static final int ID = 0;

    @PrimaryKey
    public int id = ID;

    public int count;

    /** The day of the last count as dd.MM.yyyy; empty when nothing was counted. */
    @NonNull
    @ColumnInfo(name = "last_count_date", defaultValue = "")
    public String lastCountDate = "";

    PancakeCounter() {
    }

    @Ignore
    PancakeCounter(int count, @NonNull String lastCountDate) {
        this.count = count;
        this.lastCountDate = lastCountDate;
    }
}
