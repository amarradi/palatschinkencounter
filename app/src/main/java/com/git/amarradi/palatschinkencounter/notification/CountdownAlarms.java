package com.git.amarradi.palatschinkencounter.notification;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.annotation.VisibleForTesting;
import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.activity.MainActivity;
import com.git.amarradi.palatschinkencounter.adapter.RecyclerViewCountdownAdapter;
import com.git.amarradi.palatschinkencounter.data.CountdownStore;
import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import java.time.ZoneId;

/** Schedules one alarm per countdown and shows a notification when its target is reached. */
public final class CountdownAlarms {

    public static final String CHANNEL_ID = "countdowns";
    static final String EXTRA_ID = "countdown_id";
    /**
     * The receiver's name up to 2.2, before it moved into this package. Alarms set back then
     * would go nowhere and are removed when the alarms are set again after the update.
     */
    @VisibleForTesting
    static final String LEGACY_RECEIVER = "com.git.amarradi.palatschinkencounter.CountdownNotifyReceiver";

    private CountdownAlarms() {
    }

    /** Sets the alarm for a countdown that is still ahead, and removes it for one that is over or counts up. */
    public static void schedule(Context context, CountdownModel countdown) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        PendingIntent intent = pendingIntent(context, countdown.getId());
        long at = countdown.getTarget().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        // A count-up has nothing to wait for.
        if (countdown.isCountUp() || at <= System.currentTimeMillis()) {
            alarms.cancel(intent);
            return;
        }
        // Exact when the user allows it, otherwise Android may deliver it late.
        if (exactAlarmsAllowed(context)) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent);
        }
    }

    public static void cancel(Context context, long id) {
        context.getSystemService(AlarmManager.class).cancel(pendingIntent(context, id));
    }

    /** After a reboot, an update or a time zone change the alarms have to be set again. */
    public static void rescheduleAll(Context context) {
        for (CountdownModel countdown : new CountdownStore(context).load()) {
            cancelLegacy(context, countdown.getId());
            schedule(context, countdown);
        }
    }

    private static void cancelLegacy(Context context, long id) {
        Intent legacy = new Intent().setClassName(context, LEGACY_RECEIVER);
        PendingIntent old = PendingIntent.getBroadcast(context, requestCode(id), legacy,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (old != null) {
            context.getSystemService(AlarmManager.class).cancel(old);
            old.cancel();
        }
    }

    private static PendingIntent pendingIntent(Context context, long id) {
        Intent intent = new Intent(context, CountdownNotifyReceiver.class).putExtra(EXTRA_ID, id);
        return PendingIntent.getBroadcast(context, requestCode(id), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @VisibleForTesting
    static int requestCode(long id) {
        return Long.hashCode(id);
    }

    /**
     * Exact alarms need "Alarms and reminders" from Android 12 on, which Android 13+ does not grant
     * by itself; without it Android may deliver a notification late, by up to an hour for a
     * distant target.
     */
    public static boolean exactAlarmsAllowed(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || context.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    /**
     * The settings page where the user allows exact alarms for this app. Only needed when
     * {@link #exactAlarmsAllowed} is false, which happens from Android 12 on only.
     */
    @SuppressLint("InlinedApi")
    public static Intent exactAlarmSettings(Context context) {
        return new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + context.getPackageName()));
    }

    /** Android 13+ needs the runtime permission; on every version the user can switch them off. */
    public static boolean notificationsAllowed(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Shows "<title> – the time has come"; tapping it opens the countdown list. */
    @SuppressLint("MissingPermission") // checked by notificationsAllowed()
    static void notifyReached(Context context, CountdownModel countdown) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (!notificationsAllowed(context)) {
            return;
        }
        manager.createNotificationChannel(new NotificationChannelCompat.Builder(
                CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.countdown_channel_name))
                .setDescription(context.getString(R.string.countdown_channel_description))
                .build());

        Intent open = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_SHOW_COUNTDOWNS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent content = PendingIntent.getActivity(context, requestCode(countdown.getId()), open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.outline_hourglass_24)
                .setContentTitle(countdown.getTitle())
                .setContentText(context.getString(R.string.countdown_notification_text,
                        RecyclerViewCountdownAdapter.formatTarget(countdown)))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(content)
                .setAutoCancel(true);
        if (countdown.getColor() != CountdownColor.DEFAULT) {
            builder.setColor(ContextCompat.getColor(context, countdown.getColor().color));
        }
        manager.notify(CHANNEL_ID, requestCode(countdown.getId()), builder.build());
    }
}
