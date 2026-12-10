package com.git.amarradi.palatschinkencounter.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

@Dao
abstract class PancakeCounterDao {

    @Nullable
    @Query("SELECT * FROM pancake_counter WHERE id = " + PancakeCounter.ID)
    abstract PancakeCounter find();

    /** The counter; zero and without a date if nothing was saved yet. */
    @NonNull
    PancakeCounter get() {
        PancakeCounter counter = find();
        return counter != null ? counter : new PancakeCounter();
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract void insertOrReplace(PancakeCounter counter);

    void save(int count, @NonNull String lastCountDate) {
        insertOrReplace(new PancakeCounter(count, lastCountDate));
    }
}
