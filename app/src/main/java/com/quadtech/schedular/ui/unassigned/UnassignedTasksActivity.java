package com.quadtech.schedular.ui.unassigned;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ActivityUnassignedTasksBinding;
import com.quadtech.schedular.ui.events.AddEventActivity;
import com.quadtech.schedular.ui.events.EventSummaryActivity;
import com.quadtech.schedular.ui.categories.CategoriesActivity;
import com.quadtech.schedular.ui.main.MainActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class UnassignedTasksActivity extends AppCompatActivity {

    private ActivityUnassignedTasksBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private final List<Event> unassignedEvents = new ArrayList<>();
    private UnassignedAdapter adapter;
    private Map<Integer, Category> categoryMap = new HashMap<>();

    private final ActivityResultLauncher<Intent> resultLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == Activity.RESULT_OK) {
                loadUnassigned();
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUnassignedTasksBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.unassigned_title);
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        adapter = new UnassignedAdapter(unassignedEvents, categoryMap,
            event -> {
                Intent intent = new Intent(this, EventSummaryActivity.class);
                intent.putExtra(EventSummaryActivity.EXTRA_EVENT_ID, event.id);
                resultLauncher.launch(intent);
            },
            event -> {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.delete)
                    .setMessage("Delete this item?")
                    .setPositiveButton(R.string.delete, (dialog, which) -> deleteEvent(event))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            });

        binding.unassignedRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.unassignedRecyclerView.setAdapter(adapter);

        binding.bottomNavigation.setSelectedItemId(R.id.nav_view_monthly);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_view_categories) {
                startActivity(new Intent(this, CategoriesActivity.class));
                return true;
            } else if (id == R.id.nav_view_monthly) {
                startActivity(new Intent(this, MainActivity.class));
                return true;
            } else if (id == R.id.nav_create_item) {
                Intent intent = new Intent(this, AddEventActivity.class);
                startActivity(intent);
                return true;
            }
            return false;
        });

        loadUnassigned();
    }

    private void loadUnassigned() {
        executor.execute(() -> {
            List<Event> events = db.eventDao().getUnassignedEvents();
            List<Category> categories = db.categoryDao().getAll();
            Map<Integer, Category> lookup = new HashMap<>();
            for (Category category : categories) {
                lookup.put(category.id, category);
            }
            runOnUiThread(() -> {
                categoryMap = lookup;
                unassignedEvents.clear();
                // sort by priority desc then id desc (query already orders)
                events.sort((a, b) -> {
                    int p = Integer.compare(b.priority, a.priority);
                    if (p != 0) return p;
                    return Integer.compare(b.id, a.id);
                });
                unassignedEvents.addAll(events);
                adapter.setData(unassignedEvents, categoryMap);
                binding.unassignedEmptyState.setVisibility(unassignedEvents.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void updateEvent(Event event, boolean isCompleted) {
        executor.execute(() -> {
            event.isCompleted = isCompleted;
            db.eventDao().update(event);
        });
    }

    private void deleteEvent(Event event) {
        executor.execute(() -> {
            db.eventDao().delete(event);
            runOnUiThread(this::loadUnassigned);
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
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
}
