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

import com.quadtech.schedular.databinding.ActivityMainBinding;

import org.threeten.bp.Instant;
import org.threeten.bp.LocalDate;
import org.threeten.bp.ZoneId;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private EventAdapter adapter;
    private final List<Event> eventList = new ArrayList<>();
    private LocalDate selectedDate;
    private Map<Integer, Category> categoryMap = new HashMap<>();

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

        binding.calendarView.setMode(CustomCalendarView.Mode.MONTH);
        binding.calendarView.setSelectedDate(LocalDate.now());
        selectedDate = LocalDate.now();
        loadEventsForDate(selectedDate);
        loadCategories();

        binding.bottomNavigation.setOnItemSelectedListener(item -> handleNavigationAction(item.getItemId()));
        binding.bottomNavigation.setOnItemReselectedListener(item -> {
            handleNavigationAction(item.getItemId());
        });

        binding.calendarView.setOnDateSelectedListener(date -> {
            selectedDate = date;
            loadEventsForDate(selectedDate);
        });
        binding.calendarView.setOnDateLongClickListener(this::openDailyView);
        binding.calendarView.setOnWeekTabClickListener(weekStart -> {
            Intent intent = new Intent(this, WeeklyViewActivity.class);
            intent.putExtra("selectedDate", weekStart.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            startActivity(intent);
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
            this::shareEvent,
            categoryId -> categoryMap.get(categoryId)
        );

        binding.eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.eventsRecyclerView.setAdapter(adapter);

        loadEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategories();
        loadEvents();
        loadEventsForDate(selectedDate);
    }

    private void loadEvents() {
        executor.execute(() -> {
            List<Event> events = db.eventDao().getAllEvents();
            Map<LocalDate, Integer> dates = new HashMap<>();

            for (Event event : events) {
                if (event.startDate == null) continue;
                LocalDate startDate = Instant.ofEpochMilli(event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate endDate = Instant.ofEpochMilli(event.endDate != null ? event.endDate : event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
                Integer colorInt = resolveCategoryColor(event.categoryId);
                for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
                    dates.put(date, colorInt);
                }
            }

            runOnUiThread(() -> binding.calendarView.setEventDates(dates));
        });
    }

    private Integer resolveCategoryColor(Integer categoryId) {
        if (categoryId == null) return null;
        Category category = categoryMap.get(categoryId);
        if (category == null || category.colorHex == null) return null;
        try {
            return android.graphics.Color.parseColor(category.colorHex);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private void loadEventsForDate(LocalDate date) {
        if (date == null) return;
        executor.execute(() -> {
            Calendar calStart = Calendar.getInstance();
            calStart.setTimeInMillis(date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            calStart.set(Calendar.HOUR_OF_DAY, 0);
            calStart.set(Calendar.MINUTE, 0);
            calStart.set(Calendar.SECOND, 0);

            Calendar calEnd = Calendar.getInstance();
            calEnd.setTimeInMillis(date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            calEnd.set(Calendar.HOUR_OF_DAY, 23);
            calEnd.set(Calendar.MINUTE, 59);
            calEnd.set(Calendar.SECOND, 59);

            List<Event> dailyEvents = db.eventDao().getEventsForDate(calStart.getTimeInMillis(), calEnd.getTimeInMillis());

            runOnUiThread(() -> {
                eventList.clear();
                eventList.addAll(dailyEvents);
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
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

    private void loadCategories() {
        executor.execute(() -> {
            List<Category> categories = db.categoryDao().getAll();
            Map<Integer, Category> map = new HashMap<>();
            for (Category category : categories) {
                map.put(category.id, category);
            }
            runOnUiThread(() -> {
                categoryMap = map;
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            });
        });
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
            intent.putExtra("selectedDate", selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            eventResultLauncher.launch(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private boolean handleNavigationAction(int itemId) {
        if (itemId == R.id.nav_create_item) {
            showCreateTypeDialog();
            return true;
        } else if (itemId == R.id.nav_view_categories) {
            startActivity(new Intent(this, CategoriesActivity.class));
            return true;
        } else if (itemId == R.id.nav_view_unassigned) {
            startActivity(new Intent(this, UnassignedTasksActivity.class));
            return true;
        }
        return false;
    }

    private void showCreateTypeDialog() {
        String[] options = {getString(R.string.event_label), getString(R.string.task_label)};
        new AlertDialog.Builder(this)
            .setTitle(R.string.create_item)
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    openAddEventScreen("EVENT");
                } else {
                    openAddEventScreen("TASK");
                }
            })
            .show();
    }

    private void openAddEventScreen(String type) {
        Intent intent = new Intent(MainActivity.this, AddEventActivity.class);
        intent.putExtra("selectedDate", selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        intent.putExtra("prefillType", type);
        eventResultLauncher.launch(intent);
    }

    private void openDailyView(LocalDate day) {
        Intent intent = new Intent(this, DailyViewActivity.class);
        intent.putExtra("selectedDate", day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        startActivity(intent);
    }
}
