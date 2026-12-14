package com.git.amarradi.palatschinkencounter.fragment;

import static android.content.Context.MODE_PRIVATE;
import static android.os.Looper.getMainLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.activity.MainActivity;
import com.git.amarradi.palatschinkencounter.adapter.RecyclerViewCountdownAdapter;
import com.git.amarradi.palatschinkencounter.data.AppPreferences;
import com.git.amarradi.palatschinkencounter.data.CountdownStore;
import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class CountdownFragmentTest {

    private Context context;
    private CountdownStore store;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit().clear().commit();
        store = new CountdownStore(context);
        context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit()
                .putString(MainActivity.MAIN_MODE, MainActivity.MODE_COUNTDOWN).commit();
        // "Now" is fixed to 29.11.2026 00:00:00 so the numbers are predictable.
        CountdownFragment.clock = Clock.fixed(
                LocalDateTime.of(2026, 11, 29, 0, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }

    @After
    public void tearDown() {
        CountdownFragment.clock = Clock.systemDefaultZone();
        CountdownFragment.shareExecutor = java.util.concurrent.Executors.newSingleThreadExecutor();
    }

    private static void setNow(LocalDateTime now) {
        CountdownFragment.clock = Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    }

    private static String unit(View card, int unitId, int textId) {
        return ((TextView) card.findViewById(unitId).findViewById(textId)).getText().toString();
    }

    private static CountdownFragment fragment(MainActivity a) {
        return (CountdownFragment) a.getSupportFragmentManager().findFragmentByTag(CountdownFragment.TAG);
    }

    private static View firstCard(MainActivity a) {
        RecyclerView rv = a.findViewById(R.id.rv_countdowns);
        rv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
        rv.layout(0, 0, 1080, 1920);
        return rv.getChildAt(0);
    }

    @Test
    public void noCountdowns_showsEmptyState() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals(View.VISIBLE, a.findViewById(R.id.countdown_empty).getVisibility()));
        }
    }

    @Test
    public void savedCountdown_showsTitleAndAllUnits() {
        store.save(new CountdownModel(1, "Retirement", LocalDateTime.of(2028, 1, 1, 23, 59, 59)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertEquals(View.GONE, a.findViewById(R.id.countdown_empty).getVisibility());
                View card = firstCard(a);
                assertEquals("Retirement", ((TextView) card.findViewById(R.id.countdown_title)).getText().toString());
                assertEquals(a.getString(R.string.countdown_until, "01.01.2028, 23:59:59"),
                        ((TextView) card.findViewById(R.id.countdown_subtitle)).getText().toString());
                assertEquals("1", unit(card, R.id.unit_years, R.id.unit_value));
                assertEquals("year", unit(card, R.id.unit_years, R.id.unit_label));
                assertEquals("1", unit(card, R.id.unit_months, R.id.unit_value));
                assertEquals("0", unit(card, R.id.unit_weeks, R.id.unit_value));
                assertEquals("weeks", unit(card, R.id.unit_weeks, R.id.unit_label));
                assertEquals("3", unit(card, R.id.unit_days, R.id.unit_value));
                assertEquals("23", unit(card, R.id.unit_hours, R.id.unit_value));
                assertEquals("59", unit(card, R.id.unit_minutes, R.id.unit_value));
                assertEquals("59", unit(card, R.id.unit_seconds, R.id.unit_value));
            });
        }
    }

    @Test
    public void card_collapsesToTitleDateAndCompactCountdown_andStaysCollapsed() {
        store.save(new CountdownModel(1, "Retirement", LocalDateTime.of(2028, 1, 1, 23, 59, 59)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View card = firstCard(a);
                assertEquals(View.VISIBLE, card.findViewById(R.id.countdown_details).getVisibility());
                assertEquals("Retirement", ((TextView) card.findViewById(R.id.countdown_title)).getText().toString());

                card.findViewById(R.id.countdown_expand).performClick();
                assertEquals(View.GONE, card.findViewById(R.id.countdown_details).getVisibility());
                assertEquals("The progress bar stays when collapsed", View.VISIBLE,
                        card.findViewById(R.id.countdown_progress).getVisibility());
                assertEquals("Only the bar, not the progress in words", View.GONE,
                        card.findViewById(R.id.countdown_status).getVisibility());
                // The target date follows the title, kept in one piece by non-breaking spaces.
                assertEquals("Retirement\u200201.01.2028,\u00A023:59:59",
                        ((TextView) card.findViewById(R.id.countdown_title)).getText().toString());
                assertEquals("1 year 1 month 3 days 23:59:59",
                        ((TextView) card.findViewById(R.id.countdown_subtitle)).getText().toString());
                assertEquals(a.getString(R.string.countdown_expand),
                        card.findViewById(R.id.countdown_expand).getContentDescription());
            });
            s.recreate();
            s.onActivity(a -> {
                View card = firstCard(a);
                assertEquals("Collapsed state survives a restart", View.GONE,
                        card.findViewById(R.id.countdown_details).getVisibility());

                card.findViewById(R.id.countdown_expand).performClick();
                assertEquals(View.VISIBLE, card.findViewById(R.id.countdown_details).getVisibility());
                assertEquals(View.VISIBLE, card.findViewById(R.id.countdown_status).getVisibility());
                assertEquals(a.getString(R.string.countdown_until, "01.01.2028, 23:59:59"),
                        ((TextView) card.findViewById(R.id.countdown_subtitle)).getText().toString());
                assertEquals("Expanded, the title stands alone", "Retirement",
                        ((TextView) card.findViewById(R.id.countdown_title)).getText().toString());
                assertTrue(store.collapsed().isEmpty());
            });
        }
    }

    @Test
    public void collapsedCard_leavesOutZeroUnits_andCountsWeeksAsDays() {
        // From 29.11.2026 00:00: 1 year 0 months 17 days; 0 years 0 months 4 days; only hours left.
        store.save(new CountdownModel(1, "Next year", LocalDateTime.of(2027, 12, 16, 8, 5, 3)));
        store.save(new CountdownModel(2, "Birthday", LocalDateTime.of(2026, 12, 3, 18, 30)));
        store.save(new CountdownModel(3, "Tonight", LocalDateTime.of(2026, 11, 29, 20, 0)));
        store.setCollapsed(1, true);
        store.setCollapsed(2, true);
        store.setCollapsed(3, true);
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                firstCard(a);
                RecyclerView rv = a.findViewById(R.id.rv_countdowns);
                assertEquals("20:00:00", compact(rv.getChildAt(0)));
                assertEquals("4 days 18:30:00", compact(rv.getChildAt(1)));
                assertEquals("1 year 17 days 08:05:03", compact(rv.getChildAt(2)));
            });
        }
    }

    private static String compact(View card) {
        return ((TextView) card.findViewById(R.id.countdown_subtitle)).getText().toString();
    }

    @Test
    public void shareButton_sharesAPictureOfTheCountdown() {
        CountdownFragment.shareExecutor = Runnable::run;
        store.save(new CountdownModel(1, "Urlaub", LocalDateTime.of(2027, 7, 14, 12, 0)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                firstCard(a).findViewById(R.id.countdown_share).performClick();
                shadowOf(getMainLooper()).idle();

                Intent chooser = shadowOf(a).getNextStartedActivity();
                assertEquals(Intent.ACTION_CHOOSER, chooser.getAction());
                Intent send = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
                assertEquals(Intent.ACTION_SEND, send.getAction());
                assertEquals("image/png", send.getType());
                assertEquals(a.getString(R.string.countdown_share_text, "Urlaub",
                                a.getString(R.string.countdown_until, "14.07.2027, 12:00")),
                        send.getStringExtra(Intent.EXTRA_TEXT));
                Uri picture = send.getParcelableExtra(Intent.EXTRA_STREAM);
                assertEquals("content", picture.getScheme());
                assertTrue((send.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
                File file = new File(a.getCacheDir(), CountdownFragment.SHARE_FILE);
                assertTrue(file.length() > 0);
            });
        }
    }

    @Test
    public void shareImage_hidesTheButtons_andKeepsTheCollapsedLook() {
        CountdownModel item = new CountdownModel(1, "Urlaub", LocalDateTime.of(2027, 7, 14, 12, 0));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                Bitmap expanded = RecyclerViewCountdownAdapter.renderShareImage(a, item,
                        CountdownFragment.now(), false, 800);
                Bitmap collapsed = RecyclerViewCountdownAdapter.renderShareImage(a, item,
                        CountdownFragment.now(), true, 800);
                assertEquals(800, expanded.getWidth());
                assertTrue("Collapsed is two lines, so much lower", collapsed.getHeight() < expanded.getHeight() / 2);
            });
        }
    }

    @Test
    public void longTitles_wrapInsteadOfBeingCut_alsoWhenCollapsed() {
        String title = "Hochzeitstag mit einem sehr, sehr langen Titel, der nicht in eine Zeile passt";
        store.save(new CountdownModel(1, title, LocalDateTime.of(2027, 5, 20, 0, 0)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View card = firstCard(a);
                TextView titleView = card.findViewById(R.id.countdown_title);
                assertNull(titleView.getEllipsize());
                assertEquals(Integer.MAX_VALUE, titleView.getMaxLines());

                card.findViewById(R.id.countdown_expand).performClick();
                card = firstCard(a);
                titleView = card.findViewById(R.id.countdown_title);
                assertNull(titleView.getEllipsize());
                assertEquals(Integer.MAX_VALUE, titleView.getMaxLines());
                assertTrue("The full title, then the date", titleView.getText().toString().startsWith(title));
            });
        }
    }

    @Test
    public void leadingZeroUnits_areHidden() {
        // 0 years, 0 months, 0 weeks, 4 days, 18:30:00 – a zero after the first unit stays.
        store.save(new CountdownModel(1, "Birthday", LocalDateTime.of(2026, 12, 3, 18, 30)));
        store.save(new CountdownModel(2, "Tonight", LocalDateTime.of(2026, 11, 29, 20, 0)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                firstCard(a);
                RecyclerView rv = a.findViewById(R.id.rv_countdowns);
                View birthday = rv.getChildAt(1); // sorted by target: "Tonight" comes first
                assertEquals(View.GONE, birthday.findViewById(R.id.unit_years).getVisibility());
                assertEquals(View.GONE, birthday.findViewById(R.id.unit_months).getVisibility());
                assertEquals(View.GONE, birthday.findViewById(R.id.unit_weeks).getVisibility());
                assertEquals(View.VISIBLE, birthday.findViewById(R.id.unit_days).getVisibility());
                assertEquals("4", unit(birthday, R.id.unit_days, R.id.unit_value));

                View tonight = rv.getChildAt(0);
                assertEquals("Only the clock is left", View.GONE,
                        tonight.findViewById(R.id.countdown_date_units).getVisibility());
                assertEquals("20", unit(tonight, R.id.unit_hours, R.id.unit_value));
            });
        }
    }

    @Test
    public void countdown_updatesLiveEverySecond() {
        store.save(new CountdownModel(1, "Retirement", LocalDateTime.of(2050, 1, 1, 0, 0)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View card = firstCard(a);
                assertEquals("00", unit(card, R.id.unit_seconds, R.id.unit_value));
                CountdownFragment.clock = Clock.offset(CountdownFragment.clock, java.time.Duration.ofSeconds(1));
                shadowOf(getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
                assertEquals("59", unit(firstCard(a), R.id.unit_seconds, R.id.unit_value));
            });
        }
    }

    @Test
    public void pastTarget_showsSince() {
        store.save(new CountdownModel(1, "Wedding", LocalDateTime.of(2000, 6, 1, 14, 30)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals(a.getString(R.string.countdown_since, "01.06.2000, 14:30"),
                    ((TextView) firstCard(a).findViewById(R.id.countdown_subtitle)).getText().toString()));
        }
    }

    @Test
    public void editor_validatesAndSaves() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                TextInputEditText title = dialog.findViewById(R.id.et_title);
                TextInputEditText date = dialog.findViewById(R.id.et_date);
                TextInputLayout tilDate = dialog.findViewById(R.id.til_date);

                title.setText("Renteneintritt");
                date.setText("31.02.2050");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertTrue("Invalid date keeps the dialog open", dialog.isShowing());
                assertEquals(a.getString(R.string.countdown_date_invalid), String.valueOf(tilDate.getError()));
                assertTrue(store.load().isEmpty());

                date.setText("1.1.2050");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertFalse(dialog.isShowing());
                List<CountdownModel> saved = store.load();
                assertEquals(1, saved.size());
                assertEquals("Renteneintritt", saved.get(0).getTitle());
                assertEquals("Without a time the countdown runs until noon",
                        LocalDateTime.of(2050, 1, 1, 12, 0), saved.get(0).getTarget());
                assertFalse(saved.get(0).isTimeSet());
                assertEquals(View.GONE, a.findViewById(R.id.countdown_empty).getVisibility());
                assertEquals(a.getString(R.string.countdown_until, "01.01.2050"),
                        ((TextView) firstCard(a).findViewById(R.id.countdown_subtitle)).getText().toString());
            });
        }
    }

    @Test
    public void timePicker_opensOnClockDial_atEnteredTime() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog editor = fragment(a).showEditor(null);
                TextInputEditText time = editor.findViewById(R.id.et_time);
                time.setText("8:30:15");

                MaterialTimePicker picker = fragment(a).pickTime(time);
                shadowOf(getMainLooper()).idle();
                assertEquals(MaterialTimePicker.INPUT_MODE_CLOCK, picker.getInputMode());
                assertEquals(8, picker.getHour());
                assertEquals(30, picker.getMinute());
            });
        }
    }

    @Test
    public void editor_timeIsOptionalWithCheckbox() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                CheckBox cb = dialog.findViewById(R.id.cb_time);
                View tilTime = dialog.findViewById(R.id.til_time);
                assertFalse("New countdowns start without a time", cb.isChecked());
                assertEquals(View.GONE, tilTime.getVisibility());

                cb.setChecked(true);
                assertEquals(View.VISIBLE, tilTime.getVisibility());
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Zug");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2050");
                ((TextInputEditText) dialog.findViewById(R.id.et_time)).setText("8:30");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                CountdownModel saved = store.load().get(0);
                assertEquals(LocalDateTime.of(2050, 1, 1, 8, 30), saved.getTarget());
                assertTrue(saved.isTimeSet());

                AlertDialog edit = fragment(a).showEditor(saved);
                CheckBox editCb = edit.findViewById(R.id.cb_time);
                assertTrue(editCb.isChecked());
                editCb.setChecked(false);
                edit.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Unchecking drops the time",
                        LocalDateTime.of(2050, 1, 1, 12, 0), store.load().get(0).getTarget());
                assertFalse(store.load().get(0).isTimeSet());
            });
        }
    }

    @Test
    public void editor_startIsOptional_defaultsToTodayAtNoon() {
        setNow(LocalDateTime.of(2026, 11, 29, 15, 30));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                CheckBox cb = dialog.findViewById(R.id.cb_start);
                assertFalse("New countdowns start without a start", cb.isChecked());
                assertEquals(View.GONE, dialog.findViewById(R.id.start_fields).getVisibility());
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Zug");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2050");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Without a start: today at noon",
                        LocalDateTime.of(2026, 11, 29, 12, 0), store.load().get(0).getCreated());
            });
        }
    }

    @Test
    public void editor_defaultStart_beforeNoon_isNow() {
        setNow(LocalDateTime.of(2026, 11, 29, 9, 45));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Zug");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2050");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Noon is still to come: the start is now",
                        LocalDateTime.of(2026, 11, 29, 9, 45), store.load().get(0).getCreated());
            });
        }
    }

    @Test
    public void editor_startMustNotBeInTheFuture() {
        setNow(LocalDateTime.of(2026, 11, 29, 9, 45));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                ((CheckBox) dialog.findViewById(R.id.cb_start)).setChecked(true);
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Zug");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2050");
                TextInputLayout tilStartDate = dialog.findViewById(R.id.til_start_date);
                TextInputLayout tilStartTime = dialog.findViewById(R.id.til_start_time);
                String error = a.getString(R.string.countdown_start_in_future);

                ((TextInputEditText) dialog.findViewById(R.id.et_start_date)).setText("30.11.2026");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals(error, tilStartDate.getError().toString());

                ((TextInputEditText) dialog.findViewById(R.id.et_start_date)).setText("");
                ((TextInputEditText) dialog.findViewById(R.id.et_start_time)).setText("9:46");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals(error, tilStartTime.getError().toString());
                assertTrue(dialog.isShowing());
                assertTrue(store.load().isEmpty());

                ((TextInputEditText) dialog.findViewById(R.id.et_start_time)).setText("9:45");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Exactly now is allowed",
                        LocalDateTime.of(2026, 11, 29, 9, 45), store.load().get(0).getCreated());
            });
        }
    }

    @Test
    public void editor_startDateAndTime_eachOptional() {
        setNow(LocalDateTime.of(2026, 11, 29, 15, 30));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                CheckBox cb = dialog.findViewById(R.id.cb_start);
                cb.setChecked(true);
                assertEquals(View.VISIBLE, dialog.findViewById(R.id.start_fields).getVisibility());
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Rente");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2050");
                ((TextInputEditText) dialog.findViewById(R.id.et_start_date)).setText("1.9.2000");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                CountdownModel saved = store.load().get(0);
                assertEquals("Start date without time: noon",
                        LocalDateTime.of(2000, 9, 1, 12, 0), saved.getCreated());

                AlertDialog edit = fragment(a).showEditor(saved);
                assertTrue("A countdown being edited shows its start", ((CheckBox) edit.findViewById(R.id.cb_start)).isChecked());
                assertEquals("01.09.2000",
                        ((TextInputEditText) edit.findViewById(R.id.et_start_date)).getText().toString());
                ((TextInputEditText) edit.findViewById(R.id.et_start_date)).setText("");
                ((TextInputEditText) edit.findViewById(R.id.et_start_time)).setText("7:15");
                edit.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Start time without date: today",
                        LocalDateTime.of(2026, 11, 29, 7, 15), store.load().get(0).getCreated());
            });
        }
    }

    @Test
    public void editor_startMustBeBeforeTarget() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                ((CheckBox) dialog.findViewById(R.id.cb_start)).setChecked(true);
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Zurück");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2020");
                ((TextInputEditText) dialog.findViewById(R.id.et_start_date)).setText("1.1.2021");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertTrue(dialog.isShowing());
                assertEquals(a.getString(R.string.countdown_start_after_target),
                        ((TextInputLayout) dialog.findViewById(R.id.til_start_date)).getError().toString());
                assertTrue(store.load().isEmpty());
            });
        }
    }

    @Test
    public void editor_editsAndDeletes() {
        CountdownModel original = new CountdownModel(7, "Urlaub", LocalDateTime.of(2027, 7, 1, 8, 0));
        store.save(original);
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(original);
                assertEquals("01.07.2027", ((TextInputEditText) dialog.findViewById(R.id.et_date)).getText().toString());
                assertEquals("Seconds only when set", "08:00",
                        ((TextInputEditText) dialog.findViewById(R.id.et_time)).getText().toString());
                ((TextInputEditText) dialog.findViewById(R.id.et_time)).setText("9:15");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals(LocalDateTime.of(2027, 7, 1, 9, 15), store.load().get(0).getTarget());
                assertEquals(1, store.load().size());

                // Delete asks first: cancelling keeps the countdown.
                fragment(a).showEditor(store.load().get(0)).getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                shadowOf(getMainLooper()).idle();
                AlertDialog confirm = (AlertDialog) ShadowDialog.getLatestDialog();
                assertTrue(confirm.isShowing());
                confirm.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                shadowOf(getMainLooper()).idle();
                assertEquals("Cancel keeps it", 1, store.load().size());

                fragment(a).showEditor(store.load().get(0)).getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                shadowOf(getMainLooper()).idle();
                ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                shadowOf(getMainLooper()).idle();
                assertTrue(store.load().isEmpty());
                assertEquals(View.VISIBLE, a.findViewById(R.id.countdown_empty).getVisibility());
            });
        }
    }

    @Test
    public void editor_savesChosenColor_andCardUsesIt() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                LinearLayout swatches = dialog.findViewById(R.id.color_swatches);
                assertEquals(CountdownColor.values().length, swatches.getChildCount());
                assertTrue("Default is preselected", swatches.findViewWithTag(CountdownColor.DEFAULT).isSelected());

                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Sommerurlaub");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("15.7.2027");
                swatches.findViewWithTag(CountdownColor.TEAL).performClick();
                assertTrue(swatches.findViewWithTag(CountdownColor.TEAL).isSelected());
                assertFalse(swatches.findViewWithTag(CountdownColor.DEFAULT).isSelected());
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();

                assertEquals(CountdownColor.TEAL, store.load().get(0).getColor());
                View card = firstCard(a);
                assertEquals(a.getColor(R.color.countdown_teal), ((ImageView) card.findViewById(R.id.countdown_icon))
                        .getImageTintList().getDefaultColor());
                assertEquals(a.getColor(R.color.countdown_teal), ((LinearProgressIndicator) card
                        .findViewById(R.id.countdown_progress)).getIndicatorColor()[0]);

                AlertDialog edit = fragment(a).showEditor(store.load().get(0));
                LinearLayout editSwatches = edit.findViewById(R.id.color_swatches);
                assertTrue("Editing shows the saved color", editSwatches.findViewWithTag(CountdownColor.TEAL).isSelected());
                editSwatches.findViewWithTag(CountdownColor.DEFAULT).performClick();
                edit.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals(CountdownColor.DEFAULT, store.load().get(0).getColor());
            });
        }
    }

    @Test
    public void dateError_disappearsOnceTheDateIsEdited() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null);
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Urlaub");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                TextInputLayout tilDate = dialog.findViewById(R.id.til_date);
                assertEquals(a.getString(R.string.countdown_date_invalid), String.valueOf(tilDate.getError()));

                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("5.12.2026");
                assertNull("No stale error after a valid date was typed", tilDate.getError());
                assertTrue(dialog.isShowing());
            });
        }
    }

    @Test
    public void countUp_countsTheTimeSinceItsStart_withoutProgress() {
        store.save(new CountdownModel(1, "Nichtraucher", LocalDateTime.of(2025, 11, 27, 22, 0),
                LocalDateTime.of(2025, 11, 27, 22, 0), true, CountdownColor.DEFAULT, true));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View card = firstCard(a);
                assertEquals(a.getString(R.string.countdown_since, "27.11.2025, 22:00"),
                        ((TextView) card.findViewById(R.id.countdown_subtitle)).getText().toString());
                assertEquals("1", unit(card, R.id.unit_years, R.id.unit_value));
                assertEquals("1", unit(card, R.id.unit_days, R.id.unit_value));
                assertEquals("02", unit(card, R.id.unit_hours, R.id.unit_value));
                assertEquals(View.GONE, card.findViewById(R.id.countdown_progress).getVisibility());
                assertEquals(View.GONE, card.findViewById(R.id.countdown_status).getVisibility());
            });
        }
    }

    @Test
    public void editor_countUp_startsNowByDefault() {
        setNow(LocalDateTime.of(2026, 12, 14, 10, 35, 20));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null, true);
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Palatschinken-Pause");
                assertEquals("The kind was chosen at the button",
                        View.GONE, dialog.findViewById(R.id.mode_toggle).getVisibility());
                assertEquals(a.getString(R.string.count_up_new),
                        ((TextView) dialog.findViewById(androidx.appcompat.R.id.alertTitle)).getText().toString());
                assertEquals("14.12.2026",
                        String.valueOf(((TextInputEditText) dialog.findViewById(R.id.et_date)).getText()));
                assertEquals(View.GONE, dialog.findViewById(R.id.cb_start).getVisibility());
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertFalse(dialog.isShowing());
                CountdownModel saved = store.load().get(0);
                assertTrue(saved.isCountUp());
                assertTrue(saved.isTimeSet());
                assertEquals(LocalDateTime.of(2026, 12, 14, 10, 35), saved.getTarget());
            });
        }
    }

    @Test
    public void fab_opensAMenuWithBothKinds_andEachOpensItsEditor() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View menu = a.findViewById(R.id.fab_menu);
                assertEquals(View.GONE, menu.getVisibility());
                a.findViewById(R.id.fab_add_countdown).performClick();
                assertTrue(fragment(a).isFabMenuOpen());
                assertEquals(View.VISIBLE, menu.getVisibility());
                assertEquals(View.VISIBLE, a.findViewById(R.id.fab_scrim).getVisibility());

                a.findViewById(R.id.fab_add_count_up).performClick();
                assertFalse("Choosing closes the menu", fragment(a).isFabMenuOpen());
                AlertDialog editor = (AlertDialog) ShadowDialog.getLatestDialog();
                assertEquals(View.GONE, editor.findViewById(R.id.cb_start).getVisibility());
                ((TextInputEditText) editor.findViewById(R.id.et_title)).setText("Seit jetzt");
                editor.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertTrue(store.load().get(0).isCountUp());

                a.findViewById(R.id.fab_add_countdown).performClick();
                a.findViewById(R.id.fab_add_count_down).performClick();
                editor = (AlertDialog) ShadowDialog.getLatestDialog();
                assertEquals(View.VISIBLE, editor.findViewById(R.id.cb_start).getVisibility());
            });
        }
    }

    @Test
    public void fabMenu_closesOnScrimTapAndOnBack() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                a.findViewById(R.id.fab_add_countdown).performClick();
                a.findViewById(R.id.fab_scrim).performClick();
                assertFalse(fragment(a).isFabMenuOpen());

                a.findViewById(R.id.fab_add_countdown).performClick();
                a.getOnBackPressedDispatcher().onBackPressed();
                assertFalse(fragment(a).isFabMenuOpen());
                assertFalse("Back only closed the menu", a.isFinishing());
            });
        }
    }

    @Test
    public void editor_countUp_mustNotStartInTheFuture() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(null, true);
                ((TextInputEditText) dialog.findViewById(R.id.et_title)).setText("Später");
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.1.2050");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertTrue(dialog.isShowing());
                assertEquals(a.getString(R.string.countdown_start_in_future),
                        String.valueOf(((TextInputLayout) dialog.findViewById(R.id.til_date)).getError()));
                assertTrue(store.load().isEmpty());
            });
        }
    }

    @Test
    public void editor_editsACountUp_andCanTurnItIntoACountdown() {
        store.save(new CountdownModel(1, "Hochzeit", LocalDateTime.of(2000, 6, 1, 14, 30),
                LocalDateTime.of(2000, 6, 1, 14, 30), true, CountdownColor.DEFAULT, true));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(store.load().get(0));
                assertEquals(View.GONE, dialog.findViewById(R.id.cb_start).getVisibility());
                dialog.findViewById(R.id.mode_countdown).performClick();
                assertEquals(View.VISIBLE, dialog.findViewById(R.id.cb_start).getVisibility());
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.6.2030");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertFalse(dialog.isShowing());
                assertFalse(store.load().get(0).isCountUp());
            });
        }
    }

    @Test
    public void store_keepsSortedByDate() {
        store.save(new CountdownModel(1, "B", LocalDateTime.of(2050, 1, 1, 0, 0)));
        store.save(new CountdownModel(2, "A", LocalDateTime.of(2027, 1, 1, 0, 0)));
        List<CountdownModel> all = store.load();
        assertEquals("A", all.get(0).getTitle());
        assertEquals("B", all.get(1).getTitle());
    }

    @Test
    public void status_showsProgressSinceCreation() {
        store.save(new CountdownModel(1, "Urlaub", LocalDateTime.of(2026, 12, 2, 0, 0),
                LocalDateTime.of(2026, 11, 28, 0, 0)));
        store.save(new CountdownModel(2, "Wedding", LocalDateTime.of(2000, 6, 1, 14, 30)));
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                RecyclerView rv = a.findViewById(R.id.rv_countdowns);
                firstCard(a);
                View past = rv.getChildAt(0);
                View running = rv.getChildAt(1);
                assertEquals(a.getString(R.string.countdown_reached),
                        ((TextView) past.findViewById(R.id.countdown_status)).getText().toString());
                assertEquals(1000, ((com.google.android.material.progressindicator.LinearProgressIndicator)
                        past.findViewById(R.id.countdown_progress)).getProgress());

                assertEquals(a.getString(R.string.countdown_progress, "25.0", "28.11.2026"),
                        ((TextView) running.findViewById(R.id.countdown_status)).getText().toString());
                assertEquals(250, ((com.google.android.material.progressindicator.LinearProgressIndicator)
                        running.findViewById(R.id.countdown_progress)).getProgress());
            });
        }
    }

    @Test
    public void store_keepsCreationDate_andEditKeepsIt() {
        LocalDateTime created = LocalDateTime.of(2026, 1, 15, 10, 0);
        store.save(new CountdownModel(5, "Rente", LocalDateTime.of(2050, 1, 1, 0, 0), created));
        assertEquals(created, store.load().get(0).getCreated());
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                AlertDialog dialog = fragment(a).showEditor(store.load().get(0));
                ((TextInputEditText) dialog.findViewById(R.id.et_date)).setText("1.6.2050");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
        }
        assertEquals(LocalDateTime.of(2050, 6, 1, 0, 0), store.load().get(0).getTarget());
        assertEquals("Editing must not restart the progress", created, store.load().get(0).getCreated());
    }

    @Test
    public void infoButton_onlyOverCountdowns_explainsThem() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                MaterialToolbar toolbar = a.findViewById(R.id.toolbar);
                assertNotNull(toolbar.getMenu().findItem(R.id.action_countdown_info));
                assertTrue(a.onOptionsItemSelected(toolbar.getMenu().findItem(R.id.action_countdown_info)));
                AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
                assertTrue(dialog.isShowing());
                assertEquals(a.getString(R.string.countdowns_about).trim(),
                        ((TextView) dialog.findViewById(android.R.id.message)).getText().toString().trim());

                select(a, R.id.nav_pancakes);
                assertEquals("No info button over the pancakes", 0, toolbar.getMenu().size());
            });
        }
    }

    @Test
    public void navigationDrawer_switchesAndIsRemembered() {
        context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit()
                .putString(MainActivity.MAIN_MODE, MainActivity.MODE_PANCAKES).commit();
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertEquals(View.VISIBLE, a.findViewById(R.id.pancake_view).getVisibility());
                assertNull("Countdowns are created only when needed", fragment(a));
                assertEquals(a.getString(R.string.app_name), toolbarTitle(a));
                assertEquals(R.id.nav_pancakes, navigation(a).getCheckedItem().getItemId());

                select(a, R.id.nav_countdowns);
                assertEquals("Countdown", toolbarTitle(a));
                assertEquals(R.id.nav_countdowns, navigation(a).getCheckedItem().getItemId());
                assertEquals(View.GONE, a.findViewById(R.id.pancake_view).getVisibility());
                assertEquals(View.GONE, a.findViewById(R.id.floatingActionButton).getVisibility());
                assertNotNull(fragment(a));
                assertFalse(fragment(a).isHidden());
            });
            s.recreate();
            s.onActivity(a -> {
                assertEquals("Mode survives a restart", View.GONE, a.findViewById(R.id.pancake_view).getVisibility());
                assertFalse(fragment(a).isHidden());
                assertEquals("Countdown", toolbarTitle(a));
                assertEquals(R.id.nav_countdowns, navigation(a).getCheckedItem().getItemId());

                select(a, R.id.nav_pancakes);
                assertEquals(View.VISIBLE, a.findViewById(R.id.pancake_view).getVisibility());
                assertEquals(View.VISIBLE, a.findViewById(R.id.floatingActionButton).getVisibility());
                assertTrue(fragment(a).isHidden());
                assertEquals(a.getString(R.string.app_name), toolbarTitle(a));
            });
        }
        assertEquals(MainActivity.MODE_PANCAKES, context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE)
                .getString(MainActivity.MAIN_MODE, null));
    }

    private static String toolbarTitle(MainActivity a) {
        return String.valueOf(((MaterialToolbar) a.findViewById(R.id.toolbar)).getTitle());
    }

    private static NavigationView navigation(MainActivity a) {
        return a.findViewById(R.id.nav_view);
    }

    /** Picks an entry in the navigation drawer, like a tap on it. */
    private static void select(MainActivity a, int itemId) {
        DrawerLayout drawer = a.findViewById(R.id.drawer_layout);
        drawer.openDrawer(GravityCompat.START, false);
        navigation(a).getMenu().performIdentifierAction(itemId, 0);
        shadowOf(getMainLooper()).idleFor(Duration.ofSeconds(1)); // let the close animation finish
    }
}
