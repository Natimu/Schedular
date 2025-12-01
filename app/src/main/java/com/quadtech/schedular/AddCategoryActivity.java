package com.quadtech.schedular;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.quadtech.schedular.databinding.ActivityAddCategoryBinding;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AddCategoryActivity extends AppCompatActivity {

    private ActivityAddCategoryBinding binding;
    private AppDatabase db;
    private final Executor executor = Executors.newSingleThreadExecutor();
    private Category currentCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddCategoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(R.string.add_category);

        db = AppDatabase.getDatabase(getApplicationContext());

        ArrayAdapter<CharSequence> colorAdapter = ArrayAdapter.createFromResource(this,
            R.array.category_color_names, android.R.layout.simple_spinner_item);
        colorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.colorSpinner.setAdapter(colorAdapter);

        int categoryId = getIntent().getIntExtra("categoryId", -1);
        if (categoryId != -1) {
            loadCategory(categoryId);
        }

        binding.saveCategoryButton.setOnClickListener(v -> saveCategory());
    }

    private void loadCategory(int id) {
        executor.execute(() -> {
            currentCategory = db.categoryDao().getById(id);
            runOnUiThread(() -> {
                if (currentCategory != null) {
                    binding.nameEditText.setText(currentCategory.name);
                    binding.descriptionEditText.setText(currentCategory.description);
                    selectColor(currentCategory.colorHex);
                }
            });
        });
    }

    private void selectColor(String colorHex) {
        String[] colorValues = getResources().getStringArray(R.array.category_color_values);
        for (int i = 0; i < colorValues.length; i++) {
            if (colorValues[i].equalsIgnoreCase(colorHex)) {
                binding.colorSpinner.setSelection(i);
                break;
            }
        }
    }

    private void saveCategory() {
        String name = binding.nameEditText.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, getString(R.string.title_required), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] colorValues = getResources().getStringArray(R.array.category_color_values);
        int colorIndex = binding.colorSpinner.getSelectedItemPosition();
        String colorHex = colorValues[Math.max(0, colorIndex)];

        executor.execute(() -> {
            if (currentCategory == null) {
                currentCategory = new Category();
            }
            currentCategory.name = name;
            currentCategory.description = binding.descriptionEditText.getText().toString();
            currentCategory.colorHex = colorHex;

            if (currentCategory.id == 0) {
                db.categoryDao().insert(currentCategory);
            } else {
                db.categoryDao().update(currentCategory);
            }

            runOnUiThread(() -> {
                Toast.makeText(AddCategoryActivity.this, getString(R.string.category_saved), Toast.LENGTH_SHORT).show();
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
