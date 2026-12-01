package com.git.amarradi.palatschinkencounter;

import static com.git.amarradi.palatschinkencounter.CountdownDatabase.COLLAPSED;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.COLOR;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.CREATED;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.ID;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.TABLE;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.TARGET;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.TIME_SET;
import static com.git.amarradi.palatschinkencounter.CountdownDatabase.TITLE;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Keeps the countdowns in the SQLite database ({@link CountdownDatabase}) and their alarms in sync. */
public final class CountdownStore {

    /** Fixed width with seconds, so that the stored text sorts by time. */
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss");

    private final CountdownDatabase database;
    private final Context context;

    public CountdownStore(Context context) {
        this.context = context.getApplicationContext();
        database = CountdownDatabase.get(context);
    }

    /** All countdowns, sorted by target date (earliest first). */
    public List<CountdownModel> load() {
        List<CountdownModel> result = new ArrayList<>();
        try (Cursor c = database.getReadableDatabase().query(TABLE,
                new String[]{ID, TITLE, TARGET, CREATED, TIME_SET, COLOR},
                null, null, null, null, TARGET + ", " + ID)) {
            while (c.moveToNext()) {
                try {
                    result.add(new CountdownModel(c.getLong(0), c.getString(1),
                            LocalDateTime.parse(c.getString(2)), LocalDateTime.parse(c.getString(3)),
                            c.getInt(4) != 0, CountdownColor.of(c.getString(5))));
                } catch (DateTimeParseException e) {
                    Log.w("CountdownStore", "Skipping countdown with invalid date", e);
                }
            }
        }
        return result;
    }

    /** Adds the countdown, or replaces the one with the same id; a collapsed card stays collapsed. */
    public void save(CountdownModel countdown) {
        ContentValues values = new ContentValues();
        values.put(TITLE, countdown.getTitle());
        values.put(TARGET, DATE_TIME.format(countdown.getTarget()));
        values.put(CREATED, DATE_TIME.format(countdown.getCreated()));
        values.put(TIME_SET, countdown.isTimeSet() ? 1 : 0);
        values.put(COLOR, countdown.getColor().key);
        SQLiteDatabase db = database.getWritableDatabase();
        if (db.update(TABLE, values, ID + " = ?", id(countdown.getId())) == 0) {
            values.put(ID, countdown.getId());
            db.insertOrThrow(TABLE, null, values);
        }
        CountdownAlarms.schedule(context, countdown);
    }

    public void delete(long id) {
        database.getWritableDatabase().delete(TABLE, ID + " = ?", id(id));
        CountdownAlarms.cancel(context, id);
    }

    /** Ids of the countdowns whose card is collapsed to two lines. */
    public Set<Long> collapsed() {
        Set<Long> ids = new HashSet<>();
        try (Cursor c = database.getReadableDatabase().query(TABLE, new String[]{ID},
                COLLAPSED + " != 0", null, null, null, null)) {
            while (c.moveToNext()) {
                ids.add(c.getLong(0));
            }
        }
        return ids;
    }

    public void setCollapsed(long id, boolean collapsed) {
        ContentValues values = new ContentValues();
        values.put(COLLAPSED, collapsed ? 1 : 0);
        database.getWritableDatabase().update(TABLE, values, ID + " = ?", id(id));
    }

    public long newId() {
        long id = System.currentTimeMillis();
        try (Cursor c = database.getReadableDatabase().rawQuery("SELECT MAX(" + ID + ") FROM " + TABLE, null)) {
            if (c.moveToFirst() && !c.isNull(0) && c.getLong(0) >= id) {
                id = c.getLong(0) + 1;
            }
        }
        return id;
    }

    private static String[] id(long id) {
        return new String[]{String.valueOf(id)};
    }
}
