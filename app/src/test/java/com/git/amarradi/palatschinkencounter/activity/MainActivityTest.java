package com.git.amarradi.palatschinkencounter.activity;

import static android.content.Context.MODE_PRIVATE;
import static android.os.Looper.getMainLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.data.AppPreferences;
import com.git.amarradi.palatschinkencounter.data.LegacyPreferences;
import com.git.amarradi.palatschinkencounter.data.PancakeCounter;
import com.git.amarradi.palatschinkencounter.data.PancakeCounterStore;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class MainActivityTest {

    private SharedPreferences prefs;
    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        prefs = context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
        prefs.edit().clear().commit();
    }

    private static String text(MainActivity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    private PancakeCounter counter() {
        return new PancakeCounterStore(context).load();
    }

    private static String today() {
        return new SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN).format(new Date());
    }

    @Test
    public void freshInstall_showsZeroAndNoDate() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertEquals("0", text(a, R.id.tv_counterstate));
                assertEquals("Without any count, no last-count date should be shown",
                        "", text(a, R.id.tv_saveDate));
            });
        }
    }

    @Test
    public void tapOnPancake_incrementsAndPersists() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                a.findViewById(R.id.counter_text_button).performClick();
                a.findViewById(R.id.counter_text_button).performClick();
                assertEquals("2", text(a, R.id.tv_counterstate));
                assertEquals(context.getString(R.string.last_count_date, today()),
                        text(a, R.id.tv_saveDate));
            });
        }
        PancakeCounter saved = counter();
        assertEquals(2, saved.count);
        assertEquals(today(), saved.lastCountDate);
        assertFalse("Nothing goes to the shared preferences any more",
                prefs.contains(LegacyPreferences.COUNTER));
    }

    @Test
    public void storedCounter_isRestoredOnStart() {
        new PancakeCounterStore(context).save(42, "01.01.2025");
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertEquals("42", text(a, R.id.tv_counterstate));
                assertEquals(context.getString(R.string.last_count_date, "01.01.2025"),
                        text(a, R.id.tv_saveDate));
            });
        }
    }

    @Test
    public void counterOfAnOlderVersion_isMovedFromThePreferencesIntoTheDatabase() {
        prefs.edit().putInt(LegacyPreferences.COUNTER, 42).putString(LegacyPreferences.SAVE_DATE, "01.01.2025")
                .commit();
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertEquals("42", text(a, R.id.tv_counterstate));
                assertEquals(context.getString(R.string.last_count_date, "01.01.2025"),
                        text(a, R.id.tv_saveDate));
            });
        }
        assertEquals(42, counter().count);
        assertFalse(prefs.contains(LegacyPreferences.COUNTER));
        assertFalse(prefs.contains(LegacyPreferences.SAVE_DATE));
    }

    @Test
    public void counter_survivesRecreate() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> a.findViewById(R.id.counter_text_button).performClick());
            s.recreate();
            s.onActivity(a -> assertEquals("1", text(a, R.id.tv_counterstate)));
        }
    }

    @Test
    public void reset_setsCounterToZeroAndClearsDate() {
        new PancakeCounterStore(context).save(5, "01.01.2025");
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                a.onYesClicked();
                assertEquals("0", text(a, R.id.tv_counterstate));
                assertEquals("After a reset no last-count date should be shown",
                        "", text(a, R.id.tv_saveDate));
            });
        }
        assertEquals(0, counter().count);
        assertEquals("", counter().lastCountDate);
    }

    @Test
    public void undoAfterReset_restoresAndPersistsCounter() {
        new PancakeCounterStore(context).save(5, "01.01.2025");
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                a.onYesClicked();
                shadowOf(getMainLooper()).idle();
                View undo = a.getWindow().getDecorView()
                        .findViewById(com.google.android.material.R.id.snackbar_action);
                assertNotNull("Undo action of the snackbar not found", undo);
                undo.performClick();
                assertEquals("5", text(a, R.id.tv_counterstate));
            });
        }
        assertEquals("Undo must also be saved, otherwise the counter is 0 after restart",
                5, counter().count);
        assertEquals("01.01.2025", counter().lastCountDate);
    }
}
