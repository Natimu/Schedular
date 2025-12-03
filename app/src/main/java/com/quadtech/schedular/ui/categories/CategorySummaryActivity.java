package com.quadtech.schedular.ui.categories;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.databinding.ActivityCategorySummaryBinding;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class CategorySummaryActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY_ID = "categoryId";

    private ActivityCategorySummaryBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private Category currentCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCategorySummaryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.category_summary);
        }
        styleToolbar();

        db = AppDatabase.getDatabase(getApplicationContext());

        binding.editButton.setOnClickListener(v -> openEdit());
        binding.deleteButton.setOnClickListener(v -> confirmDelete());

        loadCategory();
    }

    private void loadCategory() {
        int categoryId = getIntent().getIntExtra(EXTRA_CATEGORY_ID, -1);
        if (categoryId == -1) {
            Toast.makeText(this, "Category not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        executor.execute(() -> {
            currentCategory = db.categoryDao().getById(categoryId);
            runOnUiThread(this::bindCategory);
        });
    }

    private void bindCategory() {
        if (currentCategory == null) {
            Toast.makeText(this, "Category not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        binding.nameText.setText(currentCategory.name);
        binding.descriptionText.setText(currentCategory.description != null && !currentCategory.description.isEmpty() ? currentCategory.description : getString(R.string.no_description));
        try {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(android.graphics.Color.parseColor(currentCategory.colorHex));
            bg.setCornerRadius(50f);
            binding.colorSwatch.setBackground(bg);
        } catch (IllegalArgumentException ex) {
            binding.colorSwatch.setBackgroundColor(ContextCompat.getColor(this, R.color.light_gray));
        }
    }

    private void openEdit() {
        if (currentCategory == null) return;
        Intent intent = new Intent(this, AddCategoryActivity.class);
        intent.putExtra("categoryId", currentCategory.id);
        startActivity(intent);
    }

    private void confirmDelete() {
        if (currentCategory == null) return;
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage("Delete this category? Its events will become uncategorized.")
            .setPositiveButton(R.string.delete, (d, w) -> deleteCategory())
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    private void deleteCategory() {
        if (currentCategory == null) return;
        executor.execute(() -> {
            db.eventDao().clearCategory(currentCategory.id);
            db.categoryDao().delete(currentCategory);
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

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
