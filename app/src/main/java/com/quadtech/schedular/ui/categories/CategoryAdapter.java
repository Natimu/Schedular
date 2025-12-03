package com.quadtech.schedular.ui.categories;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ItemCategoryBinding;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category);
    }

    private final List<CategoryWithPreview> categories;
    private final OnCategoryClickListener listener;

    public CategoryAdapter(List<CategoryWithPreview> categories, OnCategoryClickListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new CategoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        holder.bind(categories.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryBinding binding;

        CategoryViewHolder(ItemCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(CategoryWithPreview categoryWithPreview, OnCategoryClickListener listener) {
            Category category = categoryWithPreview.category;
            binding.categoryName.setText(category.name);

            if (category.description != null && !category.description.isEmpty()) {
                binding.categoryDescription.setText(category.description);
                binding.categoryDescription.setVisibility(android.view.View.VISIBLE);
            } else {
                binding.categoryDescription.setVisibility(android.view.View.GONE);
            }

            String previewText = "";
            if (!categoryWithPreview.previewEvents.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < categoryWithPreview.previewEvents.size(); i++) {
                    sb.append(categoryWithPreview.previewEvents.get(i).title);
                    if (i < categoryWithPreview.previewEvents.size() - 1) {
                        sb.append(" • ");
                    }
                }
                previewText = sb.toString();
            }
            binding.categoryEventsPreview.setText(previewText);

            try {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(android.graphics.Color.parseColor(category.colorHex));
                bg.setCornerRadius(8f);
                binding.colorIndicator.setBackground(bg);
            } catch (IllegalArgumentException ignored) {
                // leave default
            }

            binding.getRoot().setOnClickListener(v -> listener.onCategoryClick(category));
        }
    }

    public static class CategoryWithPreview {
        public final Category category;
        public final List<Event> previewEvents;

        public CategoryWithPreview(Category category, List<Event> previewEvents) {
            this.category = category;
            this.previewEvents = previewEvents;
        }
    }
}
