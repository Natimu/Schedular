package com.quadtech.schedular;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface EventDao {
    @Query("SELECT * FROM events")
    List<Event> getAllEvents();

    @Query("SELECT * FROM events WHERE startDate <= :end AND endDate >= :start")
    List<Event> getEventsForDate(long start, long end);

    @Query("SELECT * FROM events WHERE id = :id")
    Event getEventById(int id);

    @Insert
    long insert(Event event);

    @Update
    void update(Event event);

    @Delete
    void delete(Event event);
}