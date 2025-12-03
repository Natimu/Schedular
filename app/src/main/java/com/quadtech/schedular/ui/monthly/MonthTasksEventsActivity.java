package com.quadtech.schedular.ui.monthly;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityMonthTasksEventsBinding;
import com.quadtech.schedular.ui.events.EventSummaryActivity;
import com.quadtech.schedular.util.time.RecurrenceUtils;

import org.threeten.bp.LocalDate;
import org.threeten.bp.YearMonth;
import org.threeten.bp.format.TextStyle;


import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;



public class MonthTasksEventsActivity extends AppCompatActivity {
    private ActivityMonthTasksEventsBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();

    private MonthEventsAdapter adapter;
    private YearMonth currentMonth;
    private Map<Integer, Category> categoryMap = new HashMap<>();


    private final ActivityResultLauncher<Intent> eventResultLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == Activity.RESULT_OK) {
                            loadEventsForMonth();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMonthTasksEventsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = AppDatabase.getDatabase(getApplicationContext());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.tasks_events_view);
        }

        currentMonth = YearMonth.now();

        setupHeader();
        setupRecycler();

        loadCategories();
        loadEventsForMonth();

    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategories();
        loadEventsForMonth();
    }

    private void setupHeader() {
        binding.monthHeader.monthPrev.setOnClickListener(v -> {
            currentMonth = currentMonth.minusMonths(1);
            updateMonthTitle();
            loadEventsForMonth();
        });

        binding.monthHeader.monthNext.setOnClickListener(v -> {
            currentMonth = currentMonth.plusMonths(1);
            updateMonthTitle();
            loadEventsForMonth();
        });

        updateMonthTitle();
    }

    private void updateMonthTitle() {
        String text = currentMonth.getMonth().getDisplayName(
                TextStyle.FULL,
                Locale.getDefault()
        ) + " " + currentMonth.getYear();

        binding.monthHeader.monthTitle.setText(text);
    }


    // ───────────────────────────────── RecyclerView + Adapter wiring ─────────────────────────────
    private void setupRecycler() {
        binding.monthEventsRecycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new MonthEventsAdapter(
                this,
                new ArrayList<>(), // start empty, we'll load data
                // click → open summary
                event -> {
                    Intent intent = new Intent(this, EventSummaryActivity.class);
                    intent.putExtra(EventSummaryActivity.EXTRA_EVENT_ID, event.id);
                    startActivity(intent);
                },
                // long click → delete
                event -> new AlertDialog.Builder(this)
                        .setTitle("Delete Event")
                        .setMessage("Are you sure you want to delete this event?")
                        .setPositiveButton(R.string.delete, (dialog, which) -> deleteEvent(event))
                        .setNegativeButton(android.R.string.no, null)
                        .show(),
                // checkbox → mark complete
                (event, isCompleted) -> {
                    event.isCompleted = isCompleted;
                    updateEvent(event);
                },
                // share button
                this::shareEvent,
                // category provider
                categoryId -> categoryMap.get(categoryId)
        );

        binding.monthEventsRecycler.setAdapter(adapter);
    }


    // ───────────────────────────────── Data loading ──────────────────────────────────────────────
    private void loadEventsForMonth() {
        executor.execute(() -> {
            LocalDate start = currentMonth.atDay(1);
            LocalDate end = currentMonth.atEndOfMonth();

            List<Event> allEvents = db.eventDao().getAllEvents();
            List<Event> monthEvents = new ArrayList<>();

            for (Event event : allEvents) {
                // uses your fixed occursInRange that handles recurrence + null startDate
                if (RecurrenceUtils.occursInRange(event, start, end)) {
                    monthEvents.add(event);
                }
            }

            runOnUiThread(() -> adapter.updateEvents(monthEvents));
        });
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

    // ───────────────────────────────── Actions: delete / update / share ─────────────────────────
    private void deleteEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().delete(event);
            runOnUiThread(() -> {
                loadEventsForMonth();
                setResult(Activity.RESULT_OK);
            });
        });
    }

    private void updateEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().update(event);
            runOnUiThread(this::loadEventsForMonth);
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


    // ───────────────────────────────── Navigation back arrow ─────────────────────────────────────
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }


}
