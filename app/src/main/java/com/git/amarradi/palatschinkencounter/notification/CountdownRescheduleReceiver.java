package com.git.amarradi.palatschinkencounter.notification;

import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Alarms are lost on reboot and an update, and a target in local time moves with the time zone,
 * so they are set again on these system events. So are they when the user allows exact alarms:
 * the ones set before may come late. A changed clock needs nothing: Android moves
 * wall-clock alarms along by itself. Listening for it would start the app every time the phone
 * syncs its time with the network.
 */
public class CountdownRescheduleReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action)) {
            CountdownAlarms.rescheduleAll(context);
        }
    }
}
