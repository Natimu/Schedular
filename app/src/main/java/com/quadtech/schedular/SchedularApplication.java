package com.quadtech.schedular;

import android.app.Application;

import com.jakewharton.threetenabp.AndroidThreeTen;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class SchedularApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AndroidThreeTen.init(this);
        DemoDataSeeder.seedOnce(AppDatabase.getDatabase(getApplicationContext()), null, getApplicationContext());
    }
}
