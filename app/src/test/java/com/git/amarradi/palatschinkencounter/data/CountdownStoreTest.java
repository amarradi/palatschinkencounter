package com.git.amarradi.palatschinkencounter.data;

import static android.content.Context.MODE_PRIVATE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class CountdownStoreTest {

    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        prefs = context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
    }

    @Test
    public void savedCountdowns_areInTheDatabase_andSurviveANewStore() {
        new CountdownStore(context).save(new CountdownModel(1, "Rente", LocalDateTime.of(2050, 1, 1, 0, 0),
                LocalDateTime.of(2020, 1, 1, 0, 0), false, CountdownColor.TEAL));
        assertTrue(context.getDatabasePath(AppDatabase.NAME).exists());
        assertFalse("Nothing goes to the shared preferences any more",
                prefs.contains(LegacyPreferences.COUNTDOWNS));

        CountdownModel c = new CountdownStore(context).load().get(0);
        assertEquals(1, c.getId());
        assertEquals("Rente", c.getTitle());
        assertEquals(LocalDateTime.of(2050, 1, 1, 0, 0), c.getTarget());
        assertEquals(LocalDateTime.of(2020, 1, 1, 0, 0), c.getCreated());
        assertFalse(c.isTimeSet());
        assertEquals(CountdownColor.TEAL, c.getColor());
    }

    @Test
    public void sortsByTarget_alsoWithSeconds() {
        CountdownStore store = new CountdownStore(context);
        store.save(new CountdownModel(1, "later", LocalDateTime.of(2030, 5, 1, 12, 0, 30)));
        store.save(new CountdownModel(2, "earlier", LocalDateTime.of(2030, 5, 1, 12, 0)));
        store.save(new CountdownModel(3, "first", LocalDateTime.of(2027, 1, 1, 0, 0)));
        List<CountdownModel> all = store.load();
        assertEquals("first", all.get(0).getTitle());
        assertEquals("earlier", all.get(1).getTitle());
        assertEquals("later", all.get(2).getTitle());
        assertEquals(LocalDateTime.of(2030, 5, 1, 12, 0, 30), all.get(2).getTarget());
    }

    @Test
    public void editing_keepsTheCardCollapsed_deletingRemovesIt() {
        CountdownStore store = new CountdownStore(context);
        store.save(new CountdownModel(1, "A", LocalDateTime.of(2050, 1, 1, 0, 0)));
        store.setCollapsed(1, true);
        store.save(new CountdownModel(1, "A renamed", LocalDateTime.of(2051, 1, 1, 0, 0)));
        assertEquals(Collections.singleton(1L), store.collapsed());
        assertEquals("A renamed", store.load().get(0).getTitle());

        store.delete(1);
        assertTrue(store.load().isEmpty());
        assertTrue(store.collapsed().isEmpty());
    }

    @Test
    public void newId_isAboveTheHighestSavedId() {
        CountdownStore store = new CountdownStore(context);
        long future = System.currentTimeMillis() + 1_000_000;
        store.save(new CountdownModel(future, "A", LocalDateTime.of(2050, 1, 1, 0, 0)));
        assertEquals(future + 1, store.newId());
    }

    @Test
    public void oldCountdownsFromThePreferences_areMovedIntoTheDatabase() {
        long id = LocalDateTime.of(2026, 11, 2, 10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        prefs.edit()
                .putString(LegacyPreferences.COUNTDOWNS, "["
                        + "{\"id\":" + id + ",\"title\":\"Ohne Erstellung\",\"target\":\"2050-01-01T00:00\"},"
                        + "{\"id\":2,\"title\":\"Voll\",\"target\":\"2051-06-01T08:30:15\","
                        + "\"created\":\"2026-01-01T00:00\",\"timeSet\":false,\"color\":\"pink\"},"
                        + "{\"id\":3,\"title\":\"Regenbogen\",\"target\":\"2052-01-01T00:00\",\"color\":\"rainbow\"},"
                        + "{\"id\":4,\"title\":\"Kaputt\",\"target\":\"kein Datum\"}]")
                .putStringSet(LegacyPreferences.COLLAPSED, new HashSet<>(Arrays.asList("2", "99")))
                .commit();

        CountdownStore store = new CountdownStore(context);
        List<CountdownModel> all = store.load();
        assertEquals("The unreadable one is skipped", 3, all.size());

        assertEquals("Ohne Erstellung", all.get(0).getTitle());
        assertEquals("Without a creation date, the id is the creation time",
                LocalDateTime.ofInstant(Instant.ofEpochMilli(id), ZoneId.systemDefault()), all.get(0).getCreated());
        assertTrue(all.get(0).isTimeSet());

        CountdownModel full = all.get(1);
        assertEquals(LocalDateTime.of(2051, 6, 1, 8, 30, 15), full.getTarget());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), full.getCreated());
        assertFalse(full.isTimeSet());
        assertEquals(CountdownColor.PINK, full.getColor());

        assertEquals("Unknown colors fall back to the default", CountdownColor.DEFAULT, all.get(2).getColor());
        assertEquals(Collections.singleton(2L), store.collapsed());

        assertFalse(prefs.contains(LegacyPreferences.COUNTDOWNS));
        assertFalse(prefs.contains(LegacyPreferences.COLLAPSED));
    }
}
