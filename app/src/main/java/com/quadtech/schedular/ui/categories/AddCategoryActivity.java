package com.quadtech.schedular.ui.categories;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.quadtech.schedular.data.db.AppDatabase;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.databinding.ActivityAddCategoryBinding;
import com.quadtech.schedular.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AddCategoryActivity extends AppCompatActivity {

    private ActivityAddCategoryBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private Category currentCategory;
    private List<String> filteredColorValues;

    private int categoryId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddCategoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.add_category);

        db = AppDatabase.getDatabase(getApplicationContext());

        categoryId = getIntent().getIntExtra("categoryId", -1);

        // Always load used colors first
        loadUsedColors();

        binding.saveCategoryButton.setOnClickListener(v -> saveCategory());
    }

    private void loadUsedColors() {
        executor.execute(() -> {
            List<Category> allCategories = db.categoryDao().getAll();
            Set<String> usedColors = new HashSet<>();

            for (Category c : allCategories) {
                usedColors.add(c.colorHex.toLowerCase());
            }

            // If editing → allow current category's color even if used
            if (categoryId != -1) {
                Category cat = db.categoryDao().getById(categoryId);
                currentCategory = cat;
                if (cat != null) {
                    usedColors.remove(cat.colorHex.toLowerCase());
                }
            }

            runOnUiThread(() -> {
                setupColorSpinner(usedColors);

                // If editing → fill fields and preselect color
                if (currentCategory != null) {
                    binding.nameEditText.setText(currentCategory.name);
                    binding.descriptionEditText.setText(currentCategory.description);
                    preselectColor(currentCategory.colorHex);
                }
            });
        });
    }


    private void setupColorSpinner(Set<String> usedColors) {
        String[] colorValues = getResources().getStringArray(R.array.category_color_values);
        String[] colorNames = getResources().getStringArray(R.array.category_color_names);

        List<String> names = new ArrayList<>();
        List<String> values = new ArrayList<>();

        for (int i = 0; i < colorValues.length; i++) {
            if (!usedColors.contains(colorValues[i].toLowerCase())) {
                names.add(colorNames[i]);
                values.add(colorValues[i]);
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                names
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.colorSpinner.setAdapter(adapter);

        filteredColorValues = values; // Store for saving
    }


    private void preselectColor(String colorHex) {
        for (int i = 0; i < filteredColorValues.size(); i++) {
            if (filteredColorValues.get(i).equalsIgnoreCase(colorHex)) {
                binding.colorSpinner.setSelection(i);
                break;
            }
        }
    }


    private void saveCategory() {
        String name = Objects.requireNonNull(binding.nameEditText.getText()).toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.title_required, Toast.LENGTH_SHORT).show();
            return;
        }

        int colorIndex = binding.colorSpinner.getSelectedItemPosition();
        String colorHex = filteredColorValues.get(colorIndex);

        executor.execute(() -> {
            if (currentCategory == null) {
                currentCategory = new Category();
            }
            currentCategory.name = name;
            currentCategory.description = Objects.requireNonNull(binding.descriptionEditText.getText()).toString();
            currentCategory.colorHex = colorHex;

            if (currentCategory.id == 0) {
                db.categoryDao().insert(currentCategory);
            } else {
                db.categoryDao().update(currentCategory);
            }

            runOnUiThread(() -> {
                Toast.makeText(this, R.string.category_saved, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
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
}
