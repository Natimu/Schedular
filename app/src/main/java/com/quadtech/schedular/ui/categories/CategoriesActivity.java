package com.quadtech.schedular.ui.categories;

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
import com.quadtech.schedular.ui.categories.CategoryAdapter.CategoryWithPreview;
import com.quadtech.schedular.databinding.ActivityCategoriesBinding;
import com.quadtech.schedular.ui.events.AddEventActivity;
import com.quadtech.schedular.ui.events.EventSummaryActivity;
import com.quadtech.schedular.ui.categories.AddCategoryActivity;
import com.quadtech.schedular.ui.categories.CategorySummaryActivity;
import com.quadtech.schedular.ui.main.MainActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class CategoriesActivity extends AppCompatActivity {

    private ActivityCategoriesBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private final List<CategoryWithPreview> categoryItems = new ArrayList<>();
    private CategoryAdapter adapter;

    private final ActivityResultLauncher<Intent> categoryResultLauncher = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == Activity.RESULT_OK) {
                loadCategories();
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCategoriesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.categories_title);
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        adapter = new CategoryAdapter(categoryItems, category -> {
            Intent intent = new Intent(this, CategorySummaryActivity.class);
            intent.putExtra(CategorySummaryActivity.EXTRA_CATEGORY_ID, category.id);
            categoryResultLauncher.launch(intent);
        });
        binding.categoriesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.categoriesRecyclerView.setAdapter(adapter);

        binding.addCategoryFab.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddCategoryActivity.class);
            categoryResultLauncher.launch(intent);
        });

        binding.bottomNavigation.setSelectedItemId(R.id.nav_view_categories);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_view_categories) {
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

        loadCategories();
    }

    private void loadCategories() {
        executor.execute(() -> {
            List<Category> categories = db.categoryDao().getAll();
            List<CategoryWithPreview> previews = new ArrayList<>();
            for (Category category : categories) {
                List<Event> previewEvents = db.eventDao().getEventsForCategory(category.id, 2);
                previews.add(new CategoryWithPreview(category, previewEvents));
            }
            runOnUiThread(() -> {
                categoryItems.clear();
                categoryItems.addAll(previews);
                adapter.notifyDataSetChanged();
                binding.emptyStateText.setVisibility(categoryItems.isEmpty() ? View.VISIBLE : View.GONE);
            });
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
