package com.git.amarradi.palatschinkencounter.notification;

import static android.content.Context.MODE_PRIVATE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.activity.MainActivity;
import com.git.amarradi.palatschinkencounter.data.AppPreferences;
import com.git.amarradi.palatschinkencounter.data.CountdownStore;
import com.git.amarradi.palatschinkencounter.fragment.CountdownFragment;
import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.time.LocalDateTime;
import java.time.ZoneId;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class CountdownAlarmsTest {

    private Application app;
    private CountdownStore store;
    private ShadowAlarmManager alarms;
    private NotificationManager notifications;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        app.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit().clear().commit();
        store = new CountdownStore(app);
        alarms = shadowOf(app.getSystemService(AlarmManager.class));
        notifications = app.getSystemService(NotificationManager.class);
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
    }

    private static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private void fire(long id) {
        new CountdownNotifyReceiver().onReceive(app,
                new Intent(app, CountdownNotifyReceiver.class).putExtra(CountdownAlarms.EXTRA_ID, id));
    }

    @Test
    public void rescheduleAll_removesAlarmsOfTheReceiverBeforeItMovedPackage() {
        LocalDateTime target = LocalDateTime.now().plusDays(10).withNano(0);
        store.save(new CountdownModel(1, "Sommerurlaub", target));
        // An alarm as 2.2 set it, for the receiver under its old name.
        PendingIntent old = PendingIntent.getBroadcast(app, CountdownAlarms.requestCode(1),
                new Intent().setClassName(app, CountdownAlarms.LEGACY_RECEIVER).putExtra(CountdownAlarms.EXTRA_ID, 1L),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        app.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                millis(target), old);
        assertEquals(2, alarms.getScheduledAlarms().size());

        CountdownAlarms.rescheduleAll(app);

        assertEquals(1, alarms.getScheduledAlarms().size());
        assertEquals(CountdownNotifyReceiver.class.getName(), shadowOf(alarms.peekNextScheduledAlarm()
                .operation).getSavedIntent().getComponent().getClassName());
    }

    @Test
    public void save_schedulesAlarmAtTarget_deleteCancelsIt() {
        LocalDateTime target = LocalDateTime.now().plusDays(10).withNano(0);
        store.save(new CountdownModel(1, "Sommerurlaub", target));
        ShadowAlarmManager.ScheduledAlarm alarm = alarms.peekNextScheduledAlarm();
        assertNotNull(alarm);
        assertEquals(millis(target), alarm.getTriggerAtMs());

        store.delete(1);
        assertNull(alarms.peekNextScheduledAlarm());
    }

    @Test
    public void pastCountdown_getsNoAlarm() {
        store.save(new CountdownModel(1, "Hochzeit", LocalDateTime.of(2000, 6, 1, 14, 30)));
        assertNull(alarms.peekNextScheduledAlarm());
    }

    @Test
    public void alarm_showsNotificationWithTitleAndDate() {
        store.save(new CountdownModel(3, "Sommerurlaub", LocalDateTime.of(2020, 7, 15, 12, 0),
                LocalDateTime.of(2020, 1, 1, 0, 0), false, CountdownColor.TEAL));
        fire(3);
        assertEquals(1, shadowOf(notifications).size());
        Notification n = shadowOf(notifications).getAllNotifications().get(0);
        assertEquals(CountdownAlarms.CHANNEL_ID, n.getChannelId());
        assertEquals("Sommerurlaub", n.extras.getString(Notification.EXTRA_TITLE));
        assertEquals(app.getString(R.string.countdown_notification_text, "15.07.2020"),
                n.extras.getCharSequence(Notification.EXTRA_TEXT).toString());
        assertEquals(app.getColor(R.color.countdown_teal), n.color);
        assertNotNull(notifications.getNotificationChannel(CountdownAlarms.CHANNEL_ID));
    }

    @Test
    public void alarm_forDeletedOrMovedCountdown_showsNothing() {
        fire(99);
        LocalDateTime later = LocalDateTime.now().plusDays(1).withNano(0);
        store.save(new CountdownModel(4, "Verschoben", later));
        fire(4);
        assertEquals(0, shadowOf(notifications).size());
        assertEquals("A moved countdown keeps its alarm", millis(later),
                alarms.peekNextScheduledAlarm().getTriggerAtMs());
    }

    @Test
    public void withoutPermission_showsNothing() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
        store.save(new CountdownModel(5, "Ohne Erlaubnis", LocalDateTime.of(2020, 1, 1, 0, 0)));
        fire(5);
        assertEquals(0, shadowOf(notifications).size());
    }

    @Test
    public void reboot_reschedulesFutureCountdowns() {
        LocalDateTime target = LocalDateTime.now().plusDays(3).withNano(0);
        store.save(new CountdownModel(6, "Nach Neustart", target));
        store.save(new CountdownModel(7, "Vorbei", LocalDateTime.of(2000, 1, 1, 0, 0)));
        CountdownAlarms.cancel(app, 6); // a reboot clears all alarms
        assertNull(alarms.peekNextScheduledAlarm());

        new CountdownRescheduleReceiver().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED));
        assertEquals(1, alarms.getScheduledAlarms().size());
        assertEquals(millis(target), alarms.peekNextScheduledAlarm().getTriggerAtMs());
    }

    @Test
    public void clockChange_startsNothing() {
        // Android moves wall-clock alarms along by itself; a network time sync must not wake the app.
        LocalDateTime target = LocalDateTime.now().plusDays(3).withNano(0);
        store.save(new CountdownModel(8, "Uhr gestellt", target));
        CountdownAlarms.cancel(app, 8);

        new CountdownRescheduleReceiver().onReceive(app, new Intent(Intent.ACTION_TIME_CHANGED));
        assertNull(alarms.peekNextScheduledAlarm());
    }

    @Test
    public void appStart_asksForNotificationPermission() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals(Manifest.permission.POST_NOTIFICATIONS,
                    shadowOf(a).getLastRequestedPermission().requestedPermissions[0]));
        }
    }

    @Test
    public void appStart_withPermission_asksNothing() {
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertNull(shadowOf(a).getLastRequestedPermission()));
        }
    }

    @Test
    public void countdownList_showsHintUntilNotificationsAreAllowed() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
        app.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit()
                .putString(MainActivity.MAIN_MODE, MainActivity.MODE_COUNTDOWN).commit();
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals(android.view.View.VISIBLE,
                    a.findViewById(R.id.notification_hint).getVisibility()));
            shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
            s.moveToState(androidx.lifecycle.Lifecycle.State.STARTED);
            s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
            s.onActivity(a -> assertEquals("Hidden again after coming back with the permission",
                    android.view.View.GONE, a.findViewById(R.id.notification_hint).getVisibility()));

            shadowOf(notifications).setNotificationsEnabled(false);
            s.moveToState(androidx.lifecycle.Lifecycle.State.STARTED);
            s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
            s.onActivity(a -> assertEquals("Switched off in the settings",
                    android.view.View.VISIBLE, a.findViewById(R.id.notification_hint).getVisibility()));
        }
    }

    @Test
    public void withoutExactAlarms_hintLeadsToTheSetting_whileACountdownIsAhead() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false);
        app.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit()
                .putString(MainActivity.MAIN_MODE, MainActivity.MODE_COUNTDOWN).commit();
        store.save(new CountdownModel(1, "Vorbei", LocalDateTime.of(2000, 1, 1, 0, 0)));
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals("Nothing ahead, no alarm, no hint",
                    android.view.View.GONE, a.findViewById(R.id.notification_hint).getVisibility()));
        }

        store.save(new CountdownModel(2, "Urlaub", LocalDateTime.now().plusDays(3).withNano(0)));
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertEquals(android.view.View.VISIBLE, a.findViewById(R.id.notification_hint).getVisibility());
                assertEquals(a.getString(R.string.countdown_exact_alarms_off),
                        ((android.widget.TextView) a.findViewById(R.id.notification_hint_text)).getText().toString());
                a.findViewById(R.id.notification_allow).performClick();
                Intent settings = shadowOf(a).getNextStartedActivity();
                assertEquals(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, settings.getAction());
                assertEquals("package:" + a.getPackageName(), settings.getDataString());
            });

            ShadowAlarmManager.setCanScheduleExactAlarms(true);
            s.moveToState(androidx.lifecycle.Lifecycle.State.STARTED);
            s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
            s.onActivity(a -> assertEquals("Hidden again once exact alarms are allowed",
                    android.view.View.GONE, a.findViewById(R.id.notification_hint).getVisibility()));
        }
    }

    @Test
    public void withoutNotifications_thatHintComesFirst() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false);
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
        app.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit()
                .putString(MainActivity.MAIN_MODE, MainActivity.MODE_COUNTDOWN).commit();
        store.save(new CountdownModel(2, "Urlaub", LocalDateTime.now().plusDays(3).withNano(0)));
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals(a.getString(R.string.countdown_notifications_off),
                    ((android.widget.TextView) a.findViewById(R.id.notification_hint_text)).getText().toString()));
        }
    }

    @Test
    public void allowingExactAlarms_setsTheAlarmsAgain() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false);
        assertFalse(CountdownAlarms.exactAlarmsAllowed(app));
        LocalDateTime target = LocalDateTime.now().plusDays(3).withNano(0);
        store.save(new CountdownModel(6, "Urlaub", target));
        CountdownAlarms.cancel(app, 6);

        ShadowAlarmManager.setCanScheduleExactAlarms(true);
        assertTrue(CountdownAlarms.exactAlarmsAllowed(app));
        new CountdownRescheduleReceiver().onReceive(app,
                new Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED));
        assertEquals(1, alarms.getScheduledAlarms().size());
        assertEquals(millis(target), alarms.peekNextScheduledAlarm().getTriggerAtMs());
    }

    @Test
    public void appStart_setsAlarmsAgain_thatAndroidDeletedWhenExactAlarmsWereTakenAway() {
        LocalDateTime target = LocalDateTime.now().plusDays(3).withNano(0);
        store.save(new CountdownModel(6, "Urlaub", target));
        CountdownAlarms.cancel(app, 6);
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            assertEquals(millis(target), alarms.peekNextScheduledAlarm().getTriggerAtMs());
        }
    }

    @Test
    public void notificationIntent_opensCountdowns() {
        app.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit()
                .putString(MainActivity.MAIN_MODE, MainActivity.MODE_PANCAKES).commit();
        Intent open = new Intent(app, MainActivity.class).putExtra(MainActivity.EXTRA_SHOW_COUNTDOWNS, true);
        try (androidx.test.core.app.ActivityScenario<MainActivity> s =
                     androidx.test.core.app.ActivityScenario.launch(open)) {
            s.onActivity(a -> {
                assertEquals(android.view.View.GONE, a.findViewById(R.id.pancake_view).getVisibility());
                assertFalse(a.getSupportFragmentManager().findFragmentByTag(CountdownFragment.TAG).isHidden());
            });
        }
        assertTrue(MainActivity.MODE_COUNTDOWN.equals(app.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE)
                .getString(MainActivity.MAIN_MODE, null)));
    }
}
