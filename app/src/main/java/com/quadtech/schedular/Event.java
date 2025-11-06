package com.quadtech.schedular;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "events")
public class Event {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public long startDate;
    public long endDate;
    public String location;
    public String notes;
    public boolean isCompleted;
    public int reminder;
}