package com.quadtech.schedular.util.time;

import com.quadtech.schedular.data.entity.Event;

import org.threeten.bp.Instant;
import org.threeten.bp.LocalDate;
import org.threeten.bp.ZoneId;
import org.threeten.bp.temporal.ChronoUnit;

public final class RecurrenceUtils {
    private RecurrenceUtils() {}

    public static boolean occursOn(Event event, LocalDate date) {
        if (event == null || event.startDate == null) return false;
        LocalDate start = Instant.ofEpochMilli(event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate baseEnd = Instant.ofEpochMilli(event.endDate != null ? event.endDate : event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
        int durationDays = (int) ChronoUnit.DAYS.between(start, baseEnd);
        LocalDate recurrenceEnd = event.recurrenceEndDate != null
            ? Instant.ofEpochMilli(event.recurrenceEndDate).atZone(ZoneId.systemDefault()).toLocalDate()
            : start.plusYears(1);

        String rule = event.recurrence != null ? event.recurrence.toUpperCase() : "NONE";
        switch (rule) {
            case "DAILY":
                return occursWithOffset(start, durationDays, recurrenceEnd, date, 1);
            case "WEEKLY":
                return occursWithOffset(start, durationDays, recurrenceEnd, date, 7);
            case "MONTHLY":
                if (date.isBefore(start) || date.isAfter(recurrenceEnd)) return false;
                if (start.getDayOfMonth() != date.getDayOfMonth()) return false;
                LocalDate monthlyEnd = date.plusDays(durationDays);
                return !date.isBefore(start) && !monthlyEnd.isAfter(recurrenceEnd);
            default:
                return date.isEqual(start) || (date.isAfter(start) && date.isBefore(baseEnd.plusDays(1)));
        }
    }

    private static boolean occursWithOffset(LocalDate start, int durationDays, LocalDate recurrenceEnd, LocalDate date, int intervalDays) {
        if (date.isBefore(start) || date.isAfter(recurrenceEnd)) return false;
        long daysBetween = ChronoUnit.DAYS.between(start, date);
        if (daysBetween % intervalDays != 0) return false;
        LocalDate endForOccurrence = date.plusDays(durationDays);
        return !endForOccurrence.isAfter(recurrenceEnd);
    }

    // RecurrenceUtils.java
    public static boolean occursInRange(Event e, LocalDate start, LocalDate end) {
        // Just iterate day by day and reuse the safe occursOn()
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (occursOn(e, d)) {
                return true;
            }
        }
        return false;
    }

}
