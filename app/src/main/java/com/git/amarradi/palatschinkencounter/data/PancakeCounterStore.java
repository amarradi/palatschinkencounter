package com.git.amarradi.palatschinkencounter.data;

import android.content.Context;

import androidx.annotation.NonNull;

/** Keeps the pancake counter in the Room database ({@link AppDatabase}). */
public final class PancakeCounterStore {

    private final PancakeCounterDao dao;

    public PancakeCounterStore(Context context) {
        dao = AppDatabase.get(context).pancakeCounter();
    }

    /** The counter; zero and without a date if nothing was counted yet. */
    @NonNull
    public PancakeCounter load() {
        return dao.get();
    }

    public void save(int count, @NonNull String lastCountDate) {
        dao.save(count, lastCountDate);
    }
}
