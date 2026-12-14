package com.git.amarradi.palatschinkencounter.data;

import android.content.Context;
import android.util.Log;

import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;
import com.git.amarradi.palatschinkencounter.notification.CountdownAlarms;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Keeps the countdowns in the Room database ({@link AppDatabase}) and their alarms in sync. */
public final class CountdownStore {

    /** Fixed width with seconds, so that the stored text sorts by time. */
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss");

    private final CountdownDao dao;
    private final Context context;

    public CountdownStore(Context context) {
        this.context = context.getApplicationContext();
        dao = AppDatabase.get(context).countdowns();
    }

    /** All countdowns, sorted by target date (earliest first). */
    public List<CountdownModel> load() {
        List<CountdownModel> result = new ArrayList<>();
        for (CountdownEntity e : dao.all()) {
            try {
                result.add(new CountdownModel(e.id, e.title, LocalDateTime.parse(e.target),
                        LocalDateTime.parse(e.created), e.timeSet, CountdownColor.of(e.color), e.countUp));
            } catch (DateTimeParseException ex) {
                Log.w("CountdownStore", "Skipping countdown with invalid date", ex);
            }
        }
        return result;
    }

    /** Adds the countdown, or replaces the one with the same id; a collapsed card stays collapsed. */
    public void save(CountdownModel countdown) {
        CountdownEntity e = new CountdownEntity();
        e.id = countdown.getId();
        e.title = countdown.getTitle();
        e.target = DATE_TIME.format(countdown.getTarget());
        e.created = DATE_TIME.format(countdown.getCreated());
        e.timeSet = countdown.isTimeSet();
        e.color = countdown.getColor().key;
        e.countUp = countdown.isCountUp();
        dao.save(e);
        CountdownAlarms.schedule(context, countdown);
    }

    public void delete(long id) {
        dao.delete(id);
        CountdownAlarms.cancel(context, id);
    }

    /** Ids of the countdowns whose card is collapsed to two lines. */
    public Set<Long> collapsed() {
        return new HashSet<>(dao.collapsed());
    }

    public void setCollapsed(long id, boolean collapsed) {
        dao.setCollapsed(id, collapsed);
    }

    public long newId() {
        long id = System.currentTimeMillis();
        Long max = dao.maxId();
        if (max != null && max >= id) {
            id = max + 1;
        }
        return id;
    }
}
