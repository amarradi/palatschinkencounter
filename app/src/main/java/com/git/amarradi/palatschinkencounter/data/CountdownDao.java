package com.git.amarradi.palatschinkencounter.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
abstract class CountdownDao {

    /** All countdowns, earliest target first. */
    @Query("SELECT * FROM countdowns ORDER BY target, id")
    abstract List<CountdownEntity> all();

    /** Changes everything but the collapsed state; returns the number of changed rows. */
    @Query("UPDATE countdowns SET title = :title, target = :target, created = :created, "
            + "time_set = :timeSet, color = :color, count_up = :countUp WHERE id = :id")
    abstract int update(long id, String title, String target, String created, boolean timeSet, String color,
                        boolean countUp);

    @Insert
    abstract void insert(CountdownEntity countdown);

    /** Adds the countdown, or replaces the one with the same id; a collapsed card stays collapsed. */
    @Transaction
    void save(@NonNull CountdownEntity c) {
        if (update(c.id, c.title, c.target, c.created, c.timeSet, c.color, c.countUp) == 0) {
            insert(c);
        }
    }

    @Query("DELETE FROM countdowns WHERE id = :id")
    abstract void delete(long id);

    @Query("SELECT id FROM countdowns WHERE collapsed != 0")
    abstract List<Long> collapsed();

    @Query("UPDATE countdowns SET collapsed = :collapsed WHERE id = :id")
    abstract void setCollapsed(long id, boolean collapsed);

    @Nullable
    @Query("SELECT MAX(id) FROM countdowns")
    abstract Long maxId();
}
