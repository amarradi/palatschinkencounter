package com.git.amarradi.palatschinkencounter;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.Set;

/**
 * The SQLite database holding the countdowns. Up to version 2.2 they were kept as a JSON array in
 * the shared preferences; when the database is created, those are moved over and removed there.
 */
final class CountdownDatabase extends SQLiteOpenHelper {

    static final String NAME = "countdowns.db";
    private static final int VERSION = 1;

    static final String TABLE = "countdowns";
    static final String ID = "id";
    static final String TITLE = "title";
    /** Date and time as {@link CountdownStore#DATE_TIME}, so the text sorts by time. */
    static final String TARGET = "target";
    static final String CREATED = "created";
    static final String TIME_SET = "time_set";
    /** {@link CountdownColor#key}; empty for the default color. */
    static final String COLOR = "color";
    static final String COLLAPSED = "collapsed";

    /** The former shared preference keys, read once for the migration. */
    static final String LEGACY_COUNTDOWNS = "countdowns";
    static final String LEGACY_COLLAPSED = "countdowns_collapsed";

    private static CountdownDatabase instance;

    private final Context context;

    private CountdownDatabase(Context context) {
        super(context, NAME, null, VERSION);
        this.context = context;
    }

    /** One helper per application, so there is only one connection. */
    static synchronized CountdownDatabase get(Context context) {
        Context app = context.getApplicationContext();
        // A new application (e.g. in tests) gets a fresh helper for its own files.
        if (instance == null || instance.context != app) {
            instance = new CountdownDatabase(app);
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + ID + " INTEGER PRIMARY KEY, "
                + TITLE + " TEXT NOT NULL, "
                + TARGET + " TEXT NOT NULL, "
                + CREATED + " TEXT NOT NULL, "
                + TIME_SET + " INTEGER NOT NULL DEFAULT 1, "
                + COLOR + " TEXT NOT NULL DEFAULT '', "
                + COLLAPSED + " INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX " + TABLE + "_" + TARGET + " ON " + TABLE + " (" + TARGET + ")");
        importFromPreferences(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Only version 1 so far.
    }

    /** Moves the countdowns saved as JSON in the shared preferences into the new table. */
    private void importFromPreferences(SQLiteDatabase db) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.SHARED_PREFS, Context.MODE_PRIVATE);
        String json = prefs.getString(LEGACY_COUNTDOWNS, null);
        Set<String> collapsed = prefs.getStringSet(LEGACY_COLLAPSED, Collections.emptySet());
        if (json != null) {
            try {
                JSONArray array = new JSONArray(json);
                for (int i = 0; i < array.length(); i++) {
                    importOne(db, array.getJSONObject(i), collapsed);
                }
            } catch (JSONException e) {
                Log.e("CountdownDatabase", "Could not read the old countdowns", e);
            }
        }
        prefs.edit().remove(LEGACY_COUNTDOWNS).remove(LEGACY_COLLAPSED).apply();
    }

    private static void importOne(SQLiteDatabase db, @NonNull JSONObject o, Set<String> collapsed) {
        try {
            long id = o.getLong("id");
            LocalDateTime target = LocalDateTime.parse(o.getString("target"));
            // Countdowns saved without a creation date: the id is the creation time in millis.
            LocalDateTime created = o.has("created")
                    ? LocalDateTime.parse(o.getString("created"))
                    : new CountdownModel(id, "", target).getCreated();
            ContentValues values = new ContentValues();
            values.put(ID, id);
            values.put(TITLE, o.getString("title"));
            values.put(TARGET, CountdownStore.DATE_TIME.format(target));
            values.put(CREATED, CountdownStore.DATE_TIME.format(created));
            values.put(TIME_SET, o.optBoolean("timeSet", true) ? 1 : 0);
            values.put(COLOR, CountdownColor.of(o.optString("color")).key);
            values.put(COLLAPSED, collapsed.contains(String.valueOf(id)) ? 1 : 0);
            db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (JSONException | DateTimeParseException e) {
            Log.w("CountdownDatabase", "Skipping an old countdown that cannot be read", e);
        }
    }
}
