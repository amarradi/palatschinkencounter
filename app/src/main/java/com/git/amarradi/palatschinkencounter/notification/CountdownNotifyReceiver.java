package com.git.amarradi.palatschinkencounter.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.git.amarradi.palatschinkencounter.data.CountdownStore;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;

import java.time.LocalDateTime;

/** Fired by the countdown's alarm; shows the notification unless the countdown was deleted or moved. */
public class CountdownNotifyReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        long id = intent.getLongExtra(CountdownAlarms.EXTRA_ID, -1);
        for (CountdownModel countdown : new CountdownStore(context).load()) {
            if (countdown.getId() != id) {
                continue;
            }
            if (countdown.getTarget().isAfter(LocalDateTime.now())) {
                CountdownAlarms.schedule(context, countdown); // moved to a later date meanwhile
            } else {
                CountdownAlarms.notifyReached(context, countdown);
            }
            return;
        }
    }
}
