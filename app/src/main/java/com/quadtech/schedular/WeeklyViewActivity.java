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
import com.quadtech.schedular.databinding.ActivityWeeklyViewBinding;

import org.threeten.bp.LocalDate;
import org.threeten.bp.ZoneId;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class WeeklyViewActivity extends AppCompatActivity {

    private ActivityWeeklyViewBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private EventAdapter adapter;
    private final List<Event> eventList = new ArrayList<>();

    private final ActivityResultLauncher<Intent> eventResultLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == Activity.RESULT_OK) {
                loadEventsForDate(binding.weekCalendarView.getSelectedDate());
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWeeklyViewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        db = AppDatabase.getDatabase(getApplicationContext());

        binding.weekCalendarView.addDecorator(new SelectionDecorator(this));
        binding.weekCalendarView.addDecorator(new CurrentDayDecorator(this));
        binding.weekCalendarView.setSelectedDate(CalendarDay.today());
        loadEventsForDate(CalendarDay.today());

        binding.weekCalendarView.setOnDateChangedListener((widget, date, selected) -> loadEventsForDate(date));
        binding.weekCalendarView.setOnDateLongClickListener((widget, date) -> openDaily(date));

        binding.fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEventActivity.class);
            CalendarDay selected = binding.weekCalendarView.getSelectedDate();
            if (selected != null) {
                intent.putExtra("selectedDate", selected.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            }
            eventResultLauncher.launch(intent);
        });

        adapter = new EventAdapter(eventList,
            event -> {
                Intent intent = new Intent(WeeklyViewActivity.this, AddEventActivity.class);
                intent.putExtra("eventId", event.id);
                eventResultLauncher.launch(intent);
            },
            event -> {
                new AlertDialog.Builder(WeeklyViewActivity.this)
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
    }

    private void loadEventsForDate(CalendarDay date) {
        if (date == null) return;
        executor.execute(() -> {
            Calendar calStart = Calendar.getInstance();
            calStart.setTime(new Date(date.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()));
            calStart.set(Calendar.HOUR_OF_DAY, 0);
            calStart.set(Calendar.MINUTE, 0);
            calStart.set(Calendar.SECOND, 0);

            Calendar calEnd = Calendar.getInstance();
            calEnd.setTime(new Date(date.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()));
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
                loadEventsForDate(binding.weekCalendarView.getSelectedDate());
                Toast.makeText(WeeklyViewActivity.this, "Event deleted", Toast.LENGTH_SHORT).show();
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
        String startText = event.startDate != null ? dateTimeFormat.format(event.startDate) : getString(R.string.no_date_time);
        String endText = event.endDate != null ? dateTimeFormat.format(event.endDate) : getString(R.string.no_date_time);
        String label = "TASK".equalsIgnoreCase(event.type) ? getString(R.string.task_label) : getString(R.string.event_label);
        String shareText = label + ": " + event.title + "\n" +
                         "Start: " + startText + "\n" +
                         "End: " + endText;
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, "Share Event"));
    }

    private void openDaily(CalendarDay date) {
        Intent intent = new Intent(this, DailyViewActivity.class);
        intent.putExtra("selectedDate", date.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        startActivity(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        menu.findItem(R.id.action_weekly_view).setVisible(false);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == android.R.id.home) {
            finish();
            return true;
        } else if (itemId == R.id.action_monthly_view) {
            startActivity(new Intent(this, MainActivity.class));
            return true;
        } else if (itemId == R.id.action_daily_view) {
            Intent intent = new Intent(this, DailyViewActivity.class);
            CalendarDay selected = binding.weekCalendarView.getSelectedDate();
            if (selected != null) {
                intent.putExtra("selectedDate", selected.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            }
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
