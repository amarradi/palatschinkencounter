package com.git.amarradi.palatschinkencounter.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.Set;

/**
 * The data older versions kept in the shared preferences, moved into {@link AppDatabase} once:
 * the countdowns (a JSON array, up to 2.1) and the pancake counter (up to 2.2).
 */
public final class LegacyPreferences {

    /** The countdowns as a JSON array. */
    public static final String COUNTDOWNS = "countdowns";
    /** The ids of the collapsed countdowns. */
    public static final String COLLAPSED = "countdowns_collapsed";
    /** The number of pancakes (an int; the key name is historical). */
    public static final String COUNTER = "text";
    /** The day of the last count as dd.MM.yyyy. */
    public static final String SAVE_DATE = "date";

    private LegacyPreferences() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(AppPreferences.NAME, Context.MODE_PRIVATE);
    }

    /** Copies the countdowns saved as JSON into the countdown table. */
    static void importCountdowns(Context context, SupportSQLiteDatabase db) {
        SharedPreferences prefs = prefs(context);
        String json = prefs.getString(COUNTDOWNS, null);
        if (json == null) {
            return;
        }
        Set<String> collapsed = prefs.getStringSet(COLLAPSED, Collections.emptySet());
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                importCountdown(db, array.getJSONObject(i), collapsed);
            }
        } catch (JSONException e) {
            Log.e("LegacyPreferences", "Could not read the old countdowns", e);
        }
    }

    private static void importCountdown(SupportSQLiteDatabase db, @NonNull JSONObject o, Set<String> collapsed) {
        try {
            long id = o.getLong("id");
            LocalDateTime target = LocalDateTime.parse(o.getString("target"));
            // Countdowns saved without a creation date: the id is the creation time in millis.
            LocalDateTime created = o.has("created")
                    ? LocalDateTime.parse(o.getString("created"))
                    : new CountdownModel(id, "", target).getCreated();
            ContentValues values = new ContentValues();
            values.put("id", id);
            values.put("title", o.getString("title"));
            values.put("target", CountdownStore.DATE_TIME.format(target));
            values.put("created", CountdownStore.DATE_TIME.format(created));
            values.put("time_set", o.optBoolean("timeSet", true) ? 1 : 0);
            values.put("color", CountdownColor.of(o.optString("color")).key);
            values.put("collapsed", collapsed.contains(String.valueOf(id)) ? 1 : 0);
            db.insert("countdowns", SQLiteDatabase.CONFLICT_REPLACE, values);
        } catch (JSONException | DateTimeParseException e) {
            Log.w("LegacyPreferences", "Skipping an old countdown that cannot be read", e);
        }
    }

    /** Copies the pancake counter and the day of the last count into their table. */
    static void importCounter(Context context, SupportSQLiteDatabase db) {
        SharedPreferences prefs = prefs(context);
        int count;
        try {
            count = prefs.getInt(COUNTER, 0);
        } catch (ClassCastException e) {
            Log.e("LegacyPreferences", "The old counter is not a number", e);
            count = 0;
        }
        String date;
        try {
            date = prefs.getString(SAVE_DATE, "");
        } catch (ClassCastException e) {
            date = "";
        }
        ContentValues values = new ContentValues();
        values.put("id", PancakeCounter.ID);
        values.put("count", count);
        values.put("last_count_date", date != null ? date : "");
        db.insert("pancake_counter", SQLiteDatabase.CONFLICT_REPLACE, values);
    }

    /** Removes the old keys; called once the database with the imported data is open. */
    static void remove(Context context) {
        SharedPreferences prefs = prefs(context);
        if (prefs.contains(COUNTDOWNS) || prefs.contains(COLLAPSED)
                || prefs.contains(COUNTER) || prefs.contains(SAVE_DATE)) {
            prefs.edit().remove(COUNTDOWNS).remove(COLLAPSED).remove(COUNTER).remove(SAVE_DATE).apply();
        }
    }
}
