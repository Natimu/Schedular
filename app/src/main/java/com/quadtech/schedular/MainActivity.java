package com.quadtech.schedular;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.quadtech.schedular.databinding.ActivityMainBinding;

import org.threeten.bp.Instant;
import org.threeten.bp.LocalDate;
import org.threeten.bp.ZoneId;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private EventAdapter adapter;
    private final List<Event> eventList = new ArrayList<>();
    private CalendarDay selectedDate;

    private final ActivityResultLauncher<Intent> eventResultLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == Activity.RESULT_OK) {
                loadEvents();
                loadEventsForDate(selectedDate);
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);

        db = AppDatabase.getDatabase(getApplicationContext());

        binding.calendarView.addDecorator(new CurrentDayDecorator(this));
        binding.calendarView.setSelectedDate(CalendarDay.today());
        selectedDate = CalendarDay.today();
        loadEventsForDate(selectedDate);

        binding.fab.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, AddEventActivity.class);
            intent.putExtra("selectedDate", selectedDate.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            eventResultLauncher.launch(intent);
        });

        binding.calendarView.setOnDateChangedListener((widget, date, selected) -> {
            selectedDate = date;
            loadEventsForDate(selectedDate);
        });

        adapter = new EventAdapter(eventList,
            event -> {
                Intent intent = new Intent(MainActivity.this, AddEventActivity.class);
                intent.putExtra("eventId", event.id);
                eventResultLauncher.launch(intent);
            },
            event -> {
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Delete Event")
                    .setMessage("Are you sure you want to delete this event?")
                    .setPositiveButton("Delete", (dialog, which) -> deleteEvent(event))
                    .setNegativeButton(android.R.string.no, null)
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .show();
            },
            (event, isCompleted) -> {
                event.isCompleted = isCompleted;
                updateEvent(event);
            },
            this::shareEvent
        );

        binding.eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.eventsRecyclerView.setAdapter(adapter);

        loadEvents();
    }

    private void loadEvents() {
        executor.execute(() -> {
            List<Event> events = db.eventDao().getAllEvents();
            HashSet<CalendarDay> dates = new HashSet<>();

            for (Event event : events) {
                LocalDate startDate = Instant.ofEpochMilli(event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate endDate = Instant.ofEpochMilli(event.endDate).atZone(ZoneId.systemDefault()).toLocalDate();
                for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
                    dates.add(CalendarDay.from(date));
                }
            }

            runOnUiThread(() -> {
                binding.calendarView.removeDecorators();
                binding.calendarView.addDecorator(new CurrentDayDecorator(this));
                binding.calendarView.addDecorator(new EventDecorator(this, dates));
            });
        });
    }

    private void loadEventsForDate(CalendarDay date) {
        if (date == null) return;
        executor.execute(() -> {
            Calendar calStart = Calendar.getInstance();
            calStart.setTimeInMillis(date.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            calStart.set(Calendar.HOUR_OF_DAY, 0);
            calStart.set(Calendar.MINUTE, 0);
            calStart.set(Calendar.SECOND, 0);

            Calendar calEnd = Calendar.getInstance();
            calEnd.setTimeInMillis(date.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            calEnd.set(Calendar.HOUR_OF_DAY, 23);
            calEnd.set(Calendar.MINUTE, 59);
            calEnd.set(Calendar.SECOND, 59);

            List<Event> dailyEvents = db.eventDao().getEventsForDate(calStart.getTimeInMillis(), calEnd.getTimeInMillis());

            runOnUiThread(() -> {
                eventList.clear();
                eventList.addAll(dailyEvents);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void deleteEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().delete(event);
            runOnUiThread(() -> {
                loadEvents();
                loadEventsForDate(selectedDate);
                Toast.makeText(MainActivity.this, "Event deleted", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void updateEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().update(event);
        });
    }

    private void shareEvent(Event event) {
        SimpleDateFormat dateTimeFormat = new SimpleDateFormat("MM/dd/yyyy hh:mm a", Locale.getDefault());
        String shareText = "Event: " + event.title + "\n" +
                         "Start: " + dateTimeFormat.format(event.startDate) + "\n" +
                         "End: " + dateTimeFormat.format(event.endDate);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, "Share Event"));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        menu.findItem(R.id.action_monthly_view).setVisible(false);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_weekly_view) {
            startActivity(new Intent(this, WeeklyViewActivity.class));
            return true;
        } else if (itemId == R.id.action_daily_view) {
            Intent intent = new Intent(this, DailyViewActivity.class);
            intent.putExtra("selectedDate", selectedDate.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            eventResultLauncher.launch(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}