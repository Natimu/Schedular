package com.quadtech.schedular.ui.daily;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.core.content.ContextCompat;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityDailyViewBinding;
import com.quadtech.schedular.ui.events.AddEventActivity;
import com.quadtech.schedular.ui.events.EventSummaryActivity;
import com.quadtech.schedular.ui.weekly.WeeklyViewActivity;
import com.quadtech.schedular.ui.main.MainActivity;
import com.quadtech.schedular.ui.unassigned.UnassignedTasksActivity;
import com.quadtech.schedular.util.time.RecurrenceUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.threeten.bp.LocalDate;

public class DailyViewActivity extends AppCompatActivity {

    private ActivityDailyViewBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private HourlyEventAdapter adapter;
    private long selectedDate;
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
        binding = ActivityDailyViewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        selectedDate = getIntent().getLongExtra("selectedDate", -1);
        if (selectedDate == -1) {
            selectedDate = System.currentTimeMillis();
        }

        binding.fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEventActivity.class);
            intent.putExtra("selectedDate", selectedDate);
            eventResultLauncher.launch(intent);
        });

        binding.eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.fab.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.light_baby_blue));

        loadCategories();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategories();
        loadEventsForDate(selectedDate);
    }

    private void loadEventsForDate(long date) {
        executor.execute(() -> {
            List<Event> allEvents = db.eventDao().getAllEvents();
            List<Event> dailyEvents = new ArrayList<>();
            LocalDate target = org.threeten.bp.Instant.ofEpochMilli(date).atZone(org.threeten.bp.ZoneId.systemDefault()).toLocalDate();
            for (Event event : allEvents) {
                if (RecurrenceUtils.occursOn(event, target)) {
                    dailyEvents.add(event);
                }
            }

            runOnUiThread(() -> {
                adapter = new HourlyEventAdapter(this, dailyEvents,
                    event -> {
                        Intent intent = new Intent(DailyViewActivity.this, EventSummaryActivity.class);
                        intent.putExtra(EventSummaryActivity.EXTRA_EVENT_ID, event.id);
                        startActivity(intent);
                    },
                    event -> {
                        new AlertDialog.Builder(DailyViewActivity.this)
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
                binding.eventsRecyclerView.setAdapter(adapter);
                binding.eventsRecyclerView.scrollToPosition(8);
            });
        });
    }

    private void deleteEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().delete(event);
            runOnUiThread(() -> {
                loadEventsForDate(selectedDate);
                setResult(Activity.RESULT_OK); // Notify MainActivity that data has changed
                Toast.makeText(DailyViewActivity.this, "Event deleted", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void updateEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().update(event);
            loadEventsForDate(selectedDate); // Reload to reflect changes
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

    private void styleToolbar() {
        int accent = ContextCompat.getColor(this, R.color.light_baby_blue);
        int textColor = ContextCompat.getColor(this, android.R.color.black);
        binding.toolbar.setBackgroundColor(accent);
        binding.toolbar.setTitleTextColor(textColor);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Daily View");
        } else {
            binding.toolbar.setTitle("Daily View");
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
        menu.findItem(R.id.action_daily_view).setVisible(false);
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
        } else if (itemId == R.id.action_weekly_view) {
            startActivity(new Intent(this, WeeklyViewActivity.class));
            return true;
        } else if (itemId == R.id.action_unassigned) {
            startActivity(new Intent(this, UnassignedTasksActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
