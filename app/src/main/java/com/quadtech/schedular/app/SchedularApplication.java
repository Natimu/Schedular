package com.quadtech.schedular.app;

import android.app.Application;

import com.jakewharton.threetenabp.AndroidThreeTen;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.seed.DemoDataSeeder;

public class SchedularApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AndroidThreeTen.init(this);
        DemoDataSeeder.seedOnce(AppDatabase.getDatabase(getApplicationContext()), null, getApplicationContext());
    }
}
