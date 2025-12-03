package com.quadtech.schedular.data.seed;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;

public final class DemoDataSeeder {
    private DemoDataSeeder() {}

    private static final String PREFS = "demo_seed_prefs";
    private static final String KEY_SEEDED = "seeded";
    private static final Executor SEED_EXECUTOR = Executors.newSingleThreadExecutor();

    public static void seedOnce(AppDatabase db, Runnable onDone, Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_SEEDED, false)) {
            if (onDone != null) onDone.run();
            return;
        }
        SEED_EXECUTOR.execute(() -> {
            db.eventDao().deleteAll();
            db.categoryDao().deleteAll();
            seedFresh(db);
            prefs.edit().putBoolean(KEY_SEEDED, true).apply();
            if (onDone != null) onDone.run();
        });
    }

    public static void seedFresh(AppDatabase db) {
        List<Category> categories = new ArrayList<>();
        Category work = makeCategory("Work", "#3F51B5", "Projects and meetings");
        Category personal = makeCategory("Personal", "#4CAF50", "Home, health, and social");
        Category errands = makeCategory("Errands", "#FF9800", "Shopping and tasks");
        categories.add(work);
        categories.add(personal);
        categories.add(errands);

        for (Category c : categories) {
            long id = db.categoryDao().insert(c);
            c.id = (int) id;
        }

        List<Event> events = new ArrayList<>();

        events.add(makeEvent("Weekly Team Sync", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 1, 9, 0),
            toMillis(2025, Calendar.DECEMBER, 1, 10, 0),
            work.id, "WEEKLY", null, 2));

        events.add(makeEvent("Client Presentation", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 5, 14, 0),
            toMillis(2025, Calendar.DECEMBER, 5, 15, 0),
            work.id, "NONE", null, 3));

        events.add(makeEvent("Yoga Class", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 3, 18, 30),
            toMillis(2025, Calendar.DECEMBER, 3, 19, 30),
            personal.id, "WEEKLY", null, 1));

        events.add(makeEvent("Dentist Appointment", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 7, 11, 0),
            toMillis(2025, Calendar.DECEMBER, 7, 11, 45),
            personal.id, "NONE", null, 2));

        events.add(makeEvent("Grocery Run", "TASK",
            toMillis(2025, Calendar.DECEMBER, 2, 17, 0),
            null,
            errands.id, "NONE", null, 1));

        events.add(makeEvent("Pay Bills", "TASK",
            toMillis(2025, Calendar.DECEMBER, 10, 9, 0),
            null,
            errands.id, "MONTHLY", null, 2));

        events.add(makeEvent("Holiday Party", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 22, 19, 0),
            toMillis(2025, Calendar.DECEMBER, 22, 22, 0),
            personal.id, "NONE", null, 2));

        events.add(makeEvent("New Year's Eve", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 31, 20, 0),
            toMillis(2026, Calendar.JANUARY, 1, 1, 0),
            personal.id, "NONE", null, 3));

        events.add(makeEvent("Quarterly Planning", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 12, 10, 0),
            toMillis(2025, Calendar.DECEMBER, 12, 12, 0),
            work.id, "NONE", null, 2));

        events.add(makeEvent("1:1 with Manager", "EVENT",
            toMillis(2025, Calendar.DECEMBER, 6, 15, 0),
            toMillis(2025, Calendar.DECEMBER, 6, 15, 30),
            work.id, "WEEKLY", null, 2));

        events.add(makeEvent("Run 5k", "TASK",
            toMillis(2025, Calendar.DECEMBER, 4, 7, 0),
            null,
            personal.id, "NONE", null, 1));

        // Unassigned tasks (no start date)
        Event unassigned1 = new Event();
        unassigned1.title = "Brainstorm side project ideas";
        unassigned1.type = "TASK";
        unassigned1.categoryId = null;
        unassigned1.priority = 1;
        unassigned1.recurrence = "NONE";
        events.add(unassigned1);

        Event unassigned2 = new Event();
        unassigned2.title = "Research vacation spots";
        unassigned2.type = "TASK";
        unassigned2.categoryId = personal.id;
        unassigned2.priority = 0;
        unassigned2.recurrence = "NONE";
        events.add(unassigned2);

        for (Event e : events) {
            db.eventDao().insert(e);
        }
    }

    private static Category makeCategory(String name, String colorHex, String description) {
        Category c = new Category();
        c.name = name;
        c.colorHex = colorHex;
        c.description = description;
        return c;
    }

    private static Event makeEvent(String title, String type, Long start, Long end, Integer categoryId, String recurrence, Long recurrenceEnd, int priority) {
        Event e = new Event();
        e.title = title;
        e.type = type;
        e.startDate = start;
        e.endDate = end != null ? end : start;
        e.categoryId = categoryId;
        e.recurrence = recurrence;
        e.recurrenceEndDate = recurrenceEnd;
        e.priority = priority;
        e.reminder = 0;
        e.isCompleted = false;
        return e;
    }

    private static long toMillis(int year, int month, int day, int hour, int minute) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month);
        cal.set(Calendar.DAY_OF_MONTH, day);
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}
