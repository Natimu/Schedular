package com.quadtech.schedular.ui.unassigned;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quadtech.schedular.data.entity.Category;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ItemUnassignedEventBinding;
import com.quadtech.schedular.databinding.ItemUnassignedHeaderBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class UnassignedAdapter extends RecyclerView.Adapter<UnassignedAdapter.UnassignedViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    public interface OnItemClickListener {
        void onItemClick(Event event);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Event event);
    }

    private final List<DisplayItem> items = new ArrayList<>();
    private Map<Integer, Category> categoryMap;
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;

    public UnassignedAdapter(List<Event> events, Map<Integer, Category> categoryMap, OnItemClickListener clickListener, OnItemLongClickListener longClickListener) {
        this.categoryMap = categoryMap;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        setData(events, categoryMap);
    }

    public void setData(List<Event> events, Map<Integer, Category> categoryMap) {
        this.categoryMap = categoryMap;
        items.clear();
        addSection(events, 3, "High Priority");
        addSection(events, 2, "Medium Priority");
        addSection(events, 1, "Low Priority");
        addSection(events, 0, "No Priority");
        notifyDataSetChanged();
    }

    private void addSection(List<Event> events, int priority, String title) {
        List<Event> filtered = new ArrayList<>();
        for (Event e : events) {
            if (e.priority == priority) {
                filtered.add(e);
            }
        }
        if (filtered.isEmpty()) return;
        items.add(DisplayItem.header(title));
        for (Event e : filtered) {
            items.add(DisplayItem.event(e));
        }
    }

    @NonNull
    @Override
    public UnassignedViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            ItemUnassignedHeaderBinding hb = ItemUnassignedHeaderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new UnassignedViewHolder(hb);
        } else {
            ItemUnassignedEventBinding binding = ItemUnassignedEventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new UnassignedViewHolder(binding);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull UnassignedViewHolder holder, int position) {
        holder.bind(items.get(position), categoryMap, clickListener, longClickListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class UnassignedViewHolder extends RecyclerView.ViewHolder {
        private final ItemUnassignedEventBinding eventBinding;
        private final ItemUnassignedHeaderBinding headerBinding;

        UnassignedViewHolder(ItemUnassignedEventBinding binding) {
            super(binding.getRoot());
            this.eventBinding = binding;
            this.headerBinding = null;
        }

        UnassignedViewHolder(ItemUnassignedHeaderBinding binding) {
            super(binding.getRoot());
            this.headerBinding = binding;
            this.eventBinding = null;
        }

        void bind(DisplayItem item, Map<Integer, Category> categoryMap, OnItemClickListener clickListener, OnItemLongClickListener longClickListener) {
            if (item.isHeader) {
                headerBinding.title.setText(item.headerTitle);
            } else {
                Event event = item.event;
                eventBinding.titleText.setText(event.title);
                String priorityLabel = priorityLabel(event.priority);
                eventBinding.priorityText.setText(priorityLabel);
                eventBinding.priorityText.setVisibility(priorityLabel.isEmpty() ? View.GONE : View.VISIBLE);
                if (event.notes != null && !event.notes.isEmpty()) {
                    eventBinding.notesText.setVisibility(View.VISIBLE);
                    eventBinding.notesText.setText(event.notes);
                } else {
                    eventBinding.notesText.setVisibility(View.GONE);
                }

                if (event.categoryId != null && categoryMap != null && categoryMap.containsKey(event.categoryId)) {
                    Category c = categoryMap.get(event.categoryId);
                    eventBinding.priorityText.append(" • " + c.name);
                }

                itemView.setOnClickListener(v -> clickListener.onItemClick(event));
                itemView.setOnLongClickListener(v -> {
                    longClickListener.onItemLongClick(event);
                    return true;
                });
            }
        }

        private String priorityLabel(int priority) {
            switch (priority) {
                case 1: return "Low";
                case 2: return "Medium";
                case 3: return "High";
                default: return "No priority";
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).isHeader ? TYPE_HEADER : TYPE_ITEM;
    }

    private static class DisplayItem {
        final boolean isHeader;
        final String headerTitle;
        final Event event;

        private DisplayItem(boolean isHeader, String headerTitle, Event event) {
            this.isHeader = isHeader;
            this.headerTitle = headerTitle;
            this.event = event;
        }

        static DisplayItem header(String title) {
            return new DisplayItem(true, title, null);
        }

        static DisplayItem event(Event e) {
            return new DisplayItem(false, null, e);
        }
    }
}
