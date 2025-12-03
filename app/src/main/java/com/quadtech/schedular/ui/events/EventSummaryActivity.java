package com.quadtech.schedular.ui.events;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityEventSummaryBinding;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class EventSummaryActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "eventId";

    private ActivityEventSummaryBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private Event currentEvent;
    private Category currentCategory;
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("MM/dd/yyyy hh:mm a", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());

    private final ActivityResultLauncher<Intent> editResultLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == Activity.RESULT_OK) {
                loadEvent();
                setResult(Activity.RESULT_OK);
            }
        });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEventSummaryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.event_summary);
        }
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        binding.editButton.setOnClickListener(v -> openEdit());
        binding.deleteButton.setOnClickListener(v -> confirmDelete());

        loadEvent();
    }

    private void loadEvent() {
        int eventId = getIntent().getIntExtra(EXTRA_EVENT_ID, -1);
        if (eventId == -1) {
            Toast.makeText(this, "Event not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        executor.execute(() -> {
            Event event = db.eventDao().getEventById(eventId);
            Category category = null;
            if (event != null && event.categoryId != null) {
                category = db.categoryDao().getById(event.categoryId);
            }
            currentEvent = event;
            currentCategory = category;
            runOnUiThread(this::bindEvent);
        });
    }

    private void bindEvent() {
        if (currentEvent == null) {
            Toast.makeText(this, "Event not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        binding.titleText.setText(currentEvent.title);

        String typeLabel = "EVENT";
        int typeColor = ContextCompat.getColor(this, android.R.color.holo_blue_light);
        if ("TASK".equalsIgnoreCase(currentEvent.type)) {
            typeLabel = getString(R.string.task_label);
            typeColor = ContextCompat.getColor(this, android.R.color.darker_gray);
        } else if ("EVENT".equalsIgnoreCase(currentEvent.type)) {
            typeLabel = getString(R.string.event_label);
        }
        binding.typeBadge.setText(typeLabel);
        GradientDrawable typeBg = new GradientDrawable();
        typeBg.setCornerRadius(12f);
        typeBg.setColor(typeColor);
        binding.typeBadge.setBackground(typeBg);

        if (currentCategory != null) {
            binding.categoryChip.setVisibility(View.VISIBLE);
            binding.categoryChip.setText(currentCategory.name);
            try {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(android.graphics.Color.parseColor(currentCategory.colorHex));
                bg.setCornerRadius(12f);
                binding.categoryChip.setBackground(bg);
            } catch (IllegalArgumentException ex) {
                binding.categoryChip.setBackgroundColor(ContextCompat.getColor(this, android.R.color.darker_gray));
            }
        } else {
            binding.categoryChip.setVisibility(View.GONE);
        }

        String dateLine = currentEvent.startDate != null ? dateFormat.format(new Date(currentEvent.startDate)) : getString(R.string.no_date_time);
        String timeLine;
        if (currentEvent.startDate != null && (currentEvent.endDate == null || currentEvent.endDate.equals(currentEvent.startDate) || "TASK".equalsIgnoreCase(currentEvent.type))) {
            timeLine = timeFormat.format(new Date(currentEvent.startDate));
        } else if (currentEvent.startDate != null && currentEvent.endDate != null) {
            timeLine = timeFormat.format(new Date(currentEvent.startDate)) + " - " + timeFormat.format(new Date(currentEvent.endDate));
        } else {
            timeLine = getString(R.string.no_date_time);
        }
        binding.timeText.setText(dateLine + "\n" + timeLine);

        if (currentEvent.location != null && !currentEvent.location.isEmpty()) {
            binding.locationText.setVisibility(View.VISIBLE);
            binding.locationText.setText(getString(R.string.location_prefix, currentEvent.location));
        } else {
            binding.locationText.setVisibility(View.GONE);
        }

        if (currentEvent.notes != null && !currentEvent.notes.isEmpty()) {
            binding.notesText.setVisibility(View.VISIBLE);
            binding.notesText.setText(currentEvent.notes);
        } else {
            binding.notesText.setVisibility(View.GONE);
        }

        String priorityLabel = priorityLabel(currentEvent.priority);
        if (priorityLabel != null) {
            binding.priorityText.setVisibility(View.VISIBLE);
            binding.priorityText.setText("Priority: " + priorityLabel);
        } else {
            binding.priorityText.setVisibility(View.GONE);
        }

        String recurrenceLabel = recurrenceLabel(currentEvent.recurrence);
        if (recurrenceLabel != null) {
            binding.recurrenceText.setVisibility(View.VISIBLE);
            binding.recurrenceText.setText("Recurs: " + recurrenceLabel);
        } else {
            binding.recurrenceText.setVisibility(View.GONE);
        }
    }

    private void openEdit() {
        if (currentEvent == null) return;
        Intent intent = new Intent(this, AddEventActivity.class);
        intent.putExtra("eventId", currentEvent.id);
        editResultLauncher.launch(intent);
    }

    private void confirmDelete() {
        if (currentEvent == null) return;
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage("Delete this item?")
            .setPositiveButton(R.string.delete, (d, w) -> deleteEvent())
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    private void deleteEvent() {
        if (currentEvent == null) return;
        executor.execute(() -> {
            db.eventDao().delete(currentEvent);
            runOnUiThread(() -> {
                setResult(Activity.RESULT_OK);
                finish();
            });
        });
    }

    private void styleToolbar() {
        int textColor = ContextCompat.getColor(this, android.R.color.black);
        binding.toolbar.setTitleTextColor(textColor);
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

    private String priorityLabel(int priority) {
        switch (priority) {
            case 1: return "Low";
            case 2: return "Medium";
            case 3: return "High";
            default: return null;
        }
    }

    private String recurrenceLabel(String recurrence) {
        if (recurrence == null) return null;
        switch (recurrence.toUpperCase()) {
            case "DAILY": return "Daily";
            case "WEEKLY": return "Weekly";
            case "MONTHLY": return "Monthly";
            default: return null;
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
