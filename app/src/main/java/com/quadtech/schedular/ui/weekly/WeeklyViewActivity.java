package com.quadtech.schedular.ui.weekly;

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

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityWeeklyViewBinding;
import com.quadtech.schedular.ui.categories.CategoriesActivity;
import com.quadtech.schedular.ui.events.AddEventActivity;
import com.quadtech.schedular.ui.events.EventAdapter;
import com.quadtech.schedular.ui.events.EventSummaryActivity;
import com.quadtech.schedular.ui.unassigned.UnassignedTasksActivity;
import com.quadtech.schedular.ui.main.CustomCalendarView;
import com.quadtech.schedular.ui.daily.DailyViewActivity;
import com.quadtech.schedular.ui.main.MainActivity;
import com.quadtech.schedular.util.time.RecurrenceUtils;

import org.threeten.bp.ZoneId;
import org.threeten.bp.LocalDate;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class WeeklyViewActivity extends AppCompatActivity {

    private ActivityWeeklyViewBinding binding;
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
                loadEventsForDate(selectedDate);
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWeeklyViewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        binding.weekCalendarView.setMode(CustomCalendarView.Mode.WEEK);
        selectedDate = LocalDate.now();
        binding.weekCalendarView.setSelectedDate(selectedDate);
        loadEventsForDate(selectedDate);
        loadCategories();
        loadEvents();

        binding.weekCalendarView.setOnDateSelectedListener(date -> {
            selectedDate = date;
            loadEventsForDate(date);
        });
        binding.weekCalendarView.setOnDateLongClickListener(this::openDaily);
        binding.weekCalendarView.setOnWeekTabClickListener(weekStart -> {
            selectedDate = weekStart;
            loadEventsForDate(weekStart);
        });

        binding.fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEventActivity.class);
            if (selectedDate != null) {
                intent.putExtra("selectedDate", selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            }
            eventResultLauncher.launch(intent);
        });

        adapter = new EventAdapter(eventList,
            event -> {
                Intent intent = new Intent(WeeklyViewActivity.this, EventSummaryActivity.class);
                intent.putExtra(EventSummaryActivity.EXTRA_EVENT_ID, event.id);
                startActivity(intent);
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
            this::shareEvent,
            categoryId -> categoryMap.get(categoryId)
        );

        binding.eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.eventsRecyclerView.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategories();
        loadEvents();
        loadEventsForDate(selectedDate);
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
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void loadEvents() {
        executor.execute(() -> {
            List<Event> events = db.eventDao().getAllEvents();
            Map<LocalDate, List<Integer>> dates = new HashMap<>();

            for (Event event : events) {
                addOccurrencesForEvent(dates, event);
            }

            runOnUiThread(() -> binding.weekCalendarView.setEventDates(dates));
        });
    }

    private void deleteEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().delete(event);
            runOnUiThread(() -> {
                loadEvents();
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

    private void openDaily(LocalDate date) {
        Intent intent = new Intent(this, DailyViewActivity.class);
        intent.putExtra("selectedDate", date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        startActivity(intent);
    }

    private void styleToolbar() {
        int accent = ContextCompat.getColor(this, R.color.light_baby_blue);
        int textColor = Color.BLACK;
        binding.toolbar.setBackgroundColor(accent);
        binding.toolbar.setTitleTextColor(textColor);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.weekly_view);
        } else {
            binding.toolbar.setTitle(getString(R.string.weekly_view));
        }
        Drawable overflow = binding.toolbar.getOverflowIcon();
        if (overflow != null) {
            overflow = overflow.mutate();
            overflow.setTint(textColor);
            binding.toolbar.setOverflowIcon(overflow);
        }
        Drawable nav = binding.toolbar.getNavigationIcon();
        if (nav != null) {
            nav = nav.mutate();
            nav.setTint(textColor);
            binding.toolbar.setNavigationIcon(nav);
        }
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
        LocalDate startDate = org.threeten.bp.Instant.ofEpochMilli(event.startDate).atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate limit = startDate.plusYears(1);
        LocalDate recurrenceEnd = event.recurrenceEndDate != null
            ? org.threeten.bp.Instant.ofEpochMilli(event.recurrenceEndDate).atZone(ZoneId.systemDefault()).toLocalDate()
            : limit;
        LocalDate end = recurrenceEnd.isBefore(limit) ? recurrenceEnd : limit;
        for (LocalDate d = startDate; !d.isAfter(end); d = d.plusDays(1)) {
            if (RecurrenceUtils.occursOn(event, d)) {
                List<Integer> colors = dates.computeIfAbsent(d, key -> new ArrayList<>());
                colors.add(colorInt);
            }
        }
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
                loadEvents();
            });
        });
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
            if (selectedDate != null) {
                intent.putExtra("selectedDate", selectedDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
            }
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_unassigned) {
            startActivity(new Intent(this, UnassignedTasksActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
