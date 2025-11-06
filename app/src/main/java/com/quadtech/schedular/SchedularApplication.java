package com.quadtech.schedular;

import android.app.Application;

import com.jakewharton.threetenabp.AndroidThreeTen;

public class SchedularApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AndroidThreeTen.init(this);
    }
}