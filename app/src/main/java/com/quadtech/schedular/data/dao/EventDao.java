package com.quadtech.schedular.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import com.quadtech.schedular.data.entity.Event;

@Dao
public interface EventDao {
    @Query("SELECT * FROM events")
    List<Event> getAllEvents();

    @Query("SELECT * FROM events WHERE startDate IS NOT NULL AND COALESCE(endDate, startDate) >= :start AND startDate <= :end")
    List<Event> getEventsForDate(long start, long end);

    @Query("SELECT * FROM events WHERE id = :id")
    Event getEventById(int id);

    @Query("SELECT * FROM events WHERE startDate IS NULL ORDER BY priority DESC, id DESC")
    List<Event> getUnassignedEvents();

    @Query("SELECT * FROM events WHERE categoryId = :categoryId ORDER BY startDate LIMIT :limit")
    List<Event> getEventsForCategory(int categoryId, int limit);

    @Query("UPDATE events SET categoryId = NULL WHERE categoryId = :categoryId")
    void clearCategory(int categoryId);

    @Query("DELETE FROM events")
    void deleteAll();

    @Query("SELECT COUNT(*) FROM events")
    int getCount();

    @Insert
    long insert(Event event);

    @Update
    void update(Event event);

    @Delete
    void delete(Event event);
}
