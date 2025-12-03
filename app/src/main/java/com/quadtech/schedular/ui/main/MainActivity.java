package com.quadtech.schedular.ui.main;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.core.content.ContextCompat;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.R;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityMainBinding;
import com.quadtech.schedular.ui.categories.CategoriesActivity;
import com.quadtech.schedular.ui.events.AddEventActivity;
import com.quadtech.schedular.ui.events.EventAdapter;
import com.quadtech.schedular.ui.events.EventSummaryActivity;
import com.quadtech.schedular.ui.monthly.MonthTasksEventsActivity;
import com.quadtech.schedular.ui.unassigned.UnassignedTasksActivity;
import com.quadtech.schedular.ui.weekly.WeeklyViewActivity;
import com.quadtech.schedular.ui.daily.DailyViewActivity;
import com.quadtech.schedular.util.time.RecurrenceUtils;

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
                loadEventsForDate(getDisplayDate());
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        binding.calendarView.setMode(CustomCalendarView.Mode.MONTH);
        binding.calendarView.setAnchorDate(LocalDate.now());
        binding.calendarView.clearSelection();
        selectedDate = null;
        loadEventsForDate(LocalDate.now());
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
                Intent intent = new Intent(MainActivity.this, EventSummaryActivity.class);
                intent.putExtra(EventSummaryActivity.EXTRA_EVENT_ID, event.id);
                startActivity(intent);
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
        loadEventsForDate(getDisplayDate());
    }

    private void loadEvents() {
        executor.execute(() -> {
            List<Event> events = db.eventDao().getAllEvents();
            Map<LocalDate, List<Integer>> dates = new HashMap<>();

            for (Event event : events) {
                addOccurrencesForEvent(dates, event);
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

    private void addOccurrencesForEvent(Map<LocalDate, List<Integer>> dates, Event event) {
        if (event.startDate == null) return;
        Integer colorInt = resolveCategoryColor(event.categoryId);
        LocalDate startDate = Instant.ofEpochMilli(event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate limit = startDate.plusYears(1);
        LocalDate recurrenceEnd = event.recurrenceEndDate != null
            ? Instant.ofEpochMilli(event.recurrenceEndDate).atZone(ZoneId.systemDefault()).toLocalDate()
            : limit;
        LocalDate end = recurrenceEnd.isBefore(limit) ? recurrenceEnd : limit;
        for (LocalDate d = startDate; !d.isAfter(end); d = d.plusDays(1)) {
            if (RecurrenceUtils.occursOn(event, d)) {
                List<Integer> colors = dates.computeIfAbsent(d, key -> new ArrayList<>());
                colors.add(colorInt);
            }
        }
    }

    private void loadEventsForDate(LocalDate date) {
        if (date == null) return;
        executor.execute(() -> {
            List<Event> allEvents = db.eventDao().getAllEvents();
            List<Event> dailyEvents = new ArrayList<>();
            for (Event event : allEvents) {
                if (RecurrenceUtils.occursOn(event, date)) {
                    dailyEvents.add(event);
                }
            }

            runOnUiThread(() -> {
                eventList.clear();
                eventList.addAll(dailyEvents);
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            });
        });
    }

    private LocalDate getDisplayDate() {
        return selectedDate != null ? selectedDate : LocalDate.now();
    }

    private void styleToolbar() {
        int accent = ContextCompat.getColor(this, R.color.light_baby_blue);
        int textColor = Color.BLACK;
        binding.toolbar.setBackgroundColor(accent);
        binding.toolbar.setTitleTextColor(textColor);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.monthly_view);
        } else {
            binding.toolbar.setTitle(getString(R.string.monthly_view));
        }
        Drawable overflow = binding.toolbar.getOverflowIcon();
        if (overflow != null) {
            overflow = overflow.mutate();
            overflow.setTint(textColor);
            binding.toolbar.setOverflowIcon(overflow);
        }
    }

    private void deleteEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().delete(event);
            runOnUiThread(() -> {
                loadEvents();
                loadEventsForDate(getDisplayDate());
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
                // Reload events so calendar bars pick up the latest category colors on launch
                loadEvents();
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
            LocalDate dateForIntent = getDisplayDate();
            intent.putExtra("selectedDate", dateForIntent.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            eventResultLauncher.launch(intent);
            return true;
        } else if (itemId == R.id.action_unassigned) {
            startActivity(new Intent(this, UnassignedTasksActivity.class));
            return true;
        } else if (itemId == R.id.action_task_event_view){
            startActivity(new Intent(this, MonthTasksEventsActivity.class));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private boolean handleNavigationAction(int itemId) {
        if (itemId == R.id.nav_create_item) {
            openAddEventScreen("EVENT");
            return true;
        } else if (itemId == R.id.nav_view_categories) {
            startActivity(new Intent(this, CategoriesActivity.class));
            return true;
        } else if (itemId == R.id.nav_view_monthly) {
            // already here
            return true;
        }
        return false;
    }

    private void openAddEventScreen(String type) {
        Intent intent = new Intent(MainActivity.this, AddEventActivity.class);
        LocalDate dateForIntent = getDisplayDate();
        if (dateForIntent != null) {
            intent.putExtra("selectedDate", dateForIntent.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        }
        intent.putExtra("prefillType", type);
        eventResultLauncher.launch(intent);
    }

    private void openDailyView(LocalDate day) {
        Intent intent = new Intent(this, DailyViewActivity.class);
        intent.putExtra("selectedDate", day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        startActivity(intent);
    }
}
