package com.quadtech.schedular.data.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "events")
public class Event {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String title;
    public Long startDate;
    public Long endDate;
    public String location;
    public String notes;
    public boolean isCompleted;
    public int reminder;
    public String type; // EVENT or TASK
    public Integer categoryId;
    public String recurrence; // NONE, DAILY, WEEKLY, MONTHLY
    public Long recurrenceEndDate; // optional end date for recurrence
    public int priority; // 0 none, 1 low, 2 medium, 3 high
}
