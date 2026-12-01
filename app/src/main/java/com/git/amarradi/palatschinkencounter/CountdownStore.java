package com.git.amarradi.palatschinkencounter;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Keeps the countdowns as a JSON array in the app's shared preferences and their alarms in sync. */
public final class CountdownStore {

    public static final String COUNTDOWNS = "countdowns";
    /** Ids of the countdowns whose card is collapsed to two lines. */
    public static final String COLLAPSED = "countdowns_collapsed";

    private final SharedPreferences prefs;
    private final Context context;

    public CountdownStore(Context context) {
        this.context = context.getApplicationContext();
        prefs = context.getSharedPreferences(MainActivity.SHARED_PREFS, Context.MODE_PRIVATE);
    }

    /** All countdowns, sorted by target date (earliest first). */
    public List<CountdownModel> load() {
        List<CountdownModel> result = new ArrayList<>();
        String json = prefs.getString(COUNTDOWNS, null);
        if (json == null) {
            return result;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                try {
                    long id = o.getLong("id");
                    String title = o.getString("title");
                    LocalDateTime target = LocalDateTime.parse(o.getString("target"));
                    LocalDateTime created = o.has("created")
                            ? LocalDateTime.parse(o.getString("created"))
                            : new CountdownModel(id, title, target).getCreated();
                    result.add(new CountdownModel(id, title, target, created, o.optBoolean("timeSet", true),
                            CountdownColor.of(o.optString("color"))));
                } catch (DateTimeParseException e) {
                    Log.w("CountdownStore", "Skipping countdown with invalid date", e);
                }
            }
        } catch (JSONException e) {
            Log.e("CountdownStore", "Could not read countdowns", e);
        }
        result.sort(Comparator.comparing(CountdownModel::getTarget));
        return result;
    }

    /** Adds the countdown, or replaces the one with the same id. */
    public void save(CountdownModel countdown) {
        List<CountdownModel> all = load();
        all.removeIf(c -> c.getId() == countdown.getId());
        all.add(countdown);
        write(all);
        CountdownAlarms.schedule(context, countdown);
    }

    public void delete(long id) {
        List<CountdownModel> all = load();
        all.removeIf(c -> c.getId() == id);
        write(all);
        CountdownAlarms.cancel(context, id);
    }

    /**
     * Ids of the collapsed cards. Deleting a countdown keeps its id here, so undoing the delete
     * brings the card back as it was.
     */
    public Set<Long> collapsed() {
        Set<Long> ids = new HashSet<>();
        for (String id : prefs.getStringSet(COLLAPSED, Collections.emptySet())) {
            try {
                ids.add(Long.parseLong(id));
            } catch (NumberFormatException e) {
                Log.w("CountdownStore", "Skipping invalid collapsed id " + id);
            }
        }
        return ids;
    }

    public void setCollapsed(long id, boolean collapsed) {
        Set<String> ids = new HashSet<>(prefs.getStringSet(COLLAPSED, Collections.emptySet()));
        if (collapsed) {
            ids.add(String.valueOf(id));
        } else {
            ids.remove(String.valueOf(id));
        }
        prefs.edit().putStringSet(COLLAPSED, ids).apply();
    }

    public long newId() {
        long id = System.currentTimeMillis();
        for (CountdownModel c : load()) {
            if (c.getId() >= id) {
                id = c.getId() + 1;
            }
        }
        return id;
    }

    private void write(List<CountdownModel> all) {
        JSONArray array = new JSONArray();
        try {
            for (CountdownModel c : all) {
                array.put(new JSONObject()
                        .put("id", c.getId())
                        .put("title", c.getTitle())
                        .put("target", c.getTarget().toString())
                        .put("created", c.getCreated().toString())
                        .put("timeSet", c.isTimeSet())
                        .put("color", c.getColor().key));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        prefs.edit().putString(COUNTDOWNS, array.toString()).apply();
    }
}
