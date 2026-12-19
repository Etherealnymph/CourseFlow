package com.etherealnymph.courseflow;

import android.app.Application;

public class App extends Application {
    private boolean exact;

    @Override
    public void onCreate() {
        super.onCreate();
        restoreReminders();
    }

    void restoreReminders() {
        exact = AlarmScheduler.canScheduleExact(this);
        AlarmScheduler.rescheduleAll(this);
        ClockAlarmScheduler.scheduleAll(this);
    }

    void onReturnToApp() {
        // Edits are scheduled individually. Rebuild only after a permission change.
        if (AlarmScheduler.canScheduleExact(this) != exact) restoreReminders();
    }
}
