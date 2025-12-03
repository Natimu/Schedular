package com.quadtech.schedular.ui.events;

import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quadtech.schedular.R;
import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ItemEventBinding;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    private final List<Event> events;
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;
    private final OnTaskStatusChangeListener taskStatusChangeListener;
    private final OnShareButtonClickListener shareButtonClickListener;
    private final CategoryProvider categoryProvider;

    public interface OnItemClickListener {
        void onItemClick(Event event);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Event event);
    }

    public interface OnTaskStatusChangeListener {
        void onTaskStatusChanged(Event event, boolean isCompleted);
    }

    public interface OnShareButtonClickListener {
        void onShareButtonClick(Event event);
    }

    public interface CategoryProvider {
        Category getCategory(Integer id);
    }

    public EventAdapter(List<Event> events, OnItemClickListener clickListener, OnItemLongClickListener longClickListener, OnTaskStatusChangeListener taskStatusChangeListener, OnShareButtonClickListener shareButtonClickListener) {
        this(events, clickListener, longClickListener, taskStatusChangeListener, shareButtonClickListener, null);
    }

    public EventAdapter(List<Event> events, OnItemClickListener clickListener, OnItemLongClickListener longClickListener, OnTaskStatusChangeListener taskStatusChangeListener, OnShareButtonClickListener shareButtonClickListener, CategoryProvider categoryProvider) {
        this.events = events;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        this.taskStatusChangeListener = taskStatusChangeListener;
        this.shareButtonClickListener = shareButtonClickListener;
        this.categoryProvider = categoryProvider;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEventBinding binding = ItemEventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new EventViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        holder.bind(events.get(position), clickListener, longClickListener, taskStatusChangeListener, shareButtonClickListener, categoryProvider);
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    public static class EventViewHolder extends RecyclerView.ViewHolder {
        private final ItemEventBinding binding;
        private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        public EventViewHolder(ItemEventBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(final Event event, final OnItemClickListener clickListener, final OnItemLongClickListener longClickListener, final OnTaskStatusChangeListener taskStatusChangeListener, final OnShareButtonClickListener shareButtonClickListener) {
            bind(event, clickListener, longClickListener, taskStatusChangeListener, shareButtonClickListener, null);
        }

        public void bind(final Event event, final OnItemClickListener clickListener, final OnItemLongClickListener longClickListener, final OnTaskStatusChangeListener taskStatusChangeListener, final OnShareButtonClickListener shareButtonClickListener, final CategoryProvider categoryProvider) {
            binding.titleTextView.setText(event.title);
            binding.titleTextView.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.black));
            String typeLabel = "EVENT";
            if ("TASK".equalsIgnoreCase(event.type)) {
                typeLabel = binding.getRoot().getContext().getString(R.string.task_label);
            } else if ("EVENT".equalsIgnoreCase(event.type)) {
                typeLabel = binding.getRoot().getContext().getString(R.string.event_label);
            }
            binding.typeBadge.setText(typeLabel);
            GradientDrawable typeBg = new GradientDrawable();
            typeBg.setCornerRadius(12f);
            if ("TASK".equalsIgnoreCase(event.type)) {
                typeBg.setColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.darker_gray));
            } else {
                typeBg.setColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.holo_blue_light));
            }
            binding.typeBadge.setBackground(typeBg);

            String timeText;
            if (event.startDate == null) {
                timeText = binding.getRoot().getContext().getString(R.string.no_date_time);
            } else if (event.endDate == null || event.endDate.equals(event.startDate) || "TASK".equalsIgnoreCase(event.type)) {
                timeText = timeFormat.format(event.startDate);
            } else {
                timeText = timeFormat.format(event.startDate) + " - " + timeFormat.format(event.endDate);
            }
            binding.timeTextView.setText(timeText);
            binding.timeTextView.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.black));

            binding.completedCheckBox.setChecked(event.isCompleted);
            binding.titleTextView.setPaintFlags(event.isCompleted ? binding.titleTextView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG : binding.titleTextView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));

            if (!TextUtils.isEmpty(event.location)) {
                binding.locationTextView.setText(event.location);
                binding.locationTextView.setVisibility(View.VISIBLE);
                binding.locationTextView.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.black));
            } else {
                binding.locationTextView.setVisibility(View.GONE);
            }

            if (!TextUtils.isEmpty(event.notes)) {
                binding.notesTextView.setText(event.notes);
                binding.notesTextView.setVisibility(View.VISIBLE);
                binding.notesTextView.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.black));
            } else {
                binding.notesTextView.setVisibility(View.GONE);
            }

            if (categoryProvider != null && event.categoryId != null) {
                Category category = categoryProvider.getCategory(event.categoryId);
                if (category != null) {
                    binding.categoryChip.setText(category.name);
                    try {
                        GradientDrawable bg = new GradientDrawable();
                        bg.setColor(android.graphics.Color.parseColor(category.colorHex));
                        bg.setCornerRadius(12f);
                        binding.categoryChip.setBackground(bg);
                    } catch (IllegalArgumentException ignored) {
                        binding.categoryChip.setBackgroundColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.darker_gray));
                    }
                    binding.categoryChip.setVisibility(View.VISIBLE);
                } else {
                    binding.categoryChip.setText("");
                    binding.categoryChip.setBackgroundColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.transparent));
                    binding.categoryChip.setVisibility(View.GONE);
                }
            } else {
                binding.categoryChip.setText("");
                binding.categoryChip.setBackgroundColor(ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.transparent));
                binding.categoryChip.setVisibility(View.GONE);
            }

            setPriorityChip(event.priority);

            itemView.setOnClickListener(v -> clickListener.onItemClick(event));
            itemView.setOnLongClickListener(v -> {
                longClickListener.onItemLongClick(event);
                return true;
            });
            binding.completedCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (taskStatusChangeListener != null) {
                    taskStatusChangeListener.onTaskStatusChanged(event, isChecked);
                }
            });
            if (shareButtonClickListener != null) {
                binding.shareButton.setVisibility(View.VISIBLE);
                binding.shareButton.setOnClickListener(v -> shareButtonClickListener.onShareButtonClick(event));
            } else {
                binding.shareButton.setVisibility(View.GONE);
            }
        }

        private void setPriorityChip(int priority) {
            String label;
            int color;
            switch (priority) {
                case 1:
                    label = "Low";
                    color = ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.holo_blue_light);
                    break;
                case 2:
                    label = "Medium";
                    color = ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.holo_orange_light);
                    break;
                case 3:
                    label = "High";
                    color = ContextCompat.getColor(binding.getRoot().getContext(), android.R.color.holo_red_light);
                    break;
                default:
                    binding.priorityChip.setVisibility(View.GONE);
                    return;
            }
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(color);
            bg.setCornerRadius(12f);
            binding.priorityChip.setBackground(bg);
            binding.priorityChip.setText(label);
            binding.priorityChip.setVisibility(View.VISIBLE);
        }
    }
}
