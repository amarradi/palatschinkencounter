package com.git.amarradi.palatschinkencounter.data;

import static android.content.Context.MODE_PRIVATE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.activity.MainActivity;
import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

import java.io.File;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * An update from 2.2.x: the countdowns are in the plain SQLite database (version 1), the counter
 * in the shared preferences. Nothing may be lost when Room takes over.
 */
@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class AppDatabaseMigrationTest {

    private Context context;
    private SharedPreferences prefs;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        prefs = context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
    }

    /** Creates the database exactly as CountdownDatabase of version 2.2.2 did. */
    private SQLiteDatabase createVersion1() {
        File file = context.getDatabasePath(AppDatabase.NAME);
        file.getParentFile().mkdirs();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(file, null);
        db.execSQL("CREATE TABLE countdowns (id INTEGER PRIMARY KEY, title TEXT NOT NULL, "
                + "target TEXT NOT NULL, created TEXT NOT NULL, time_set INTEGER NOT NULL DEFAULT 1, "
                + "color TEXT NOT NULL DEFAULT '', collapsed INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE INDEX countdowns_target ON countdowns (target)");
        db.setVersion(1);
        return db;
    }

    @Test
    public void countdownsAndCounterOfVersion2_2_surviveTheMigration() {
        try (SQLiteDatabase db = createVersion1()) {
            db.execSQL("INSERT INTO countdowns VALUES (1, 'Rente', '2050-01-01T00:00:00', "
                    + "'2020-01-01T12:00:00', 0, 'teal', 1)");
            db.execSQL("INSERT INTO countdowns (id, title, target, created) VALUES "
                    + "(1764670000000, 'Urlaub', '2027-07-01T08:30:15', '2026-12-01T12:00:00')");
        }
        prefs.edit().putInt(LegacyPreferences.COUNTER, 123).putString(LegacyPreferences.SAVE_DATE, "24.12.2025")
                .putString(MainActivity.DESIGN_MODE, "darkmode").commit();

        CountdownStore store = new CountdownStore(context);
        List<CountdownModel> all = store.load();
        assertEquals(2, all.size());

        CountdownModel holiday = all.get(0);
        assertEquals(1764670000000L, holiday.getId());
        assertEquals("Urlaub", holiday.getTitle());
        assertEquals(LocalDateTime.of(2027, 7, 1, 8, 30, 15), holiday.getTarget());
        assertEquals(LocalDateTime.of(2026, 12, 1, 12, 0), holiday.getCreated());
        assertTrue(holiday.isTimeSet());
        assertEquals(CountdownColor.DEFAULT, holiday.getColor());

        CountdownModel pension = all.get(1);
        assertEquals(1, pension.getId());
        assertEquals("Rente", pension.getTitle());
        assertEquals(LocalDateTime.of(2020, 1, 1, 12, 0), pension.getCreated());
        assertFalse(pension.isTimeSet());
        assertEquals(CountdownColor.TEAL, pension.getColor());
        assertEquals(Collections.singleton(1L), store.collapsed());

        PancakeCounter counter = AppDatabase.get(context).pancakeCounter().get();
        assertEquals(123, counter.count);
        assertEquals("24.12.2025", counter.lastCountDate);

        assertFalse(prefs.contains(LegacyPreferences.COUNTER));
        assertFalse(prefs.contains(LegacyPreferences.SAVE_DATE));
        assertEquals("Settings stay in the preferences", "darkmode",
                prefs.getString(MainActivity.DESIGN_MODE, null));

        assertEquals(3, version());
        assertFalse("Existing countdowns keep counting down", holiday.isCountUp() || pension.isCountUp());
        // The migrated table behaves like a new one: editing keeps the card collapsed.
        store.save(new CountdownModel(1, "Pension", pension.getTarget(), pension.getCreated(), false,
                CountdownColor.TEAL));
        assertEquals("Pension", store.load().get(1).getTitle());
        assertEquals(Collections.singleton(1L), store.collapsed());
    }

    @Test
    public void version1WithoutACounter_startsAtZero() {
        createVersion1().close();
        PancakeCounter counter = AppDatabase.get(context).pancakeCounter().get();
        assertEquals(0, counter.count);
        assertEquals("", counter.lastCountDate);
        assertTrue(new CountdownStore(context).load().isEmpty());
    }

    @Test
    public void versionOlderThan2_2_movesCountdownsAndCounterTogether() {
        prefs.edit()
                .putString(LegacyPreferences.COUNTDOWNS,
                        "[{\"id\":5,\"title\":\"Hochzeit\",\"target\":\"2030-06-06T14:00\"}]")
                .putInt(LegacyPreferences.COUNTER, 7)
                .putString(LegacyPreferences.SAVE_DATE, "02.02.2024")
                .commit();
        assertEquals("Hochzeit", new CountdownStore(context).load().get(0).getTitle());
        assertEquals(7, AppDatabase.get(context).pancakeCounter().get().count);
        assertFalse(prefs.contains(LegacyPreferences.COUNTDOWNS));
        assertFalse(prefs.contains(LegacyPreferences.COUNTER));
    }

    private int version() {
        try (Cursor c = AppDatabase.get(context).getOpenHelper().getReadableDatabase()
                .query("PRAGMA user_version")) {
            c.moveToFirst();
            return c.getInt(0);
        }
    }
}
