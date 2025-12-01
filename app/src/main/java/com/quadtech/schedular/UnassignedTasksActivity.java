package com.quadtech.schedular;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import com.quadtech.schedular.databinding.ActivityUnassignedTasksBinding;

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
    private EventAdapter adapter;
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

        db = AppDatabase.getDatabase(getApplicationContext());

        adapter = new EventAdapter(unassignedEvents,
            event -> {
                Intent intent = new Intent(this, AddEventActivity.class);
                intent.putExtra("eventId", event.id);
                resultLauncher.launch(intent);
            },
            event -> {},
            (event, isCompleted) -> updateEvent(event, isCompleted),
            null,
            categoryId -> categoryMap.get(categoryId));

        binding.unassignedRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.unassignedRecyclerView.setAdapter(adapter);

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
                unassignedEvents.addAll(events);
                adapter.notifyDataSetChanged();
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

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
