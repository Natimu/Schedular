package com.quadtech.schedular.ui.monthly;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.databinding.ItemEventBinding;
import com.quadtech.schedular.ui.events.EventAdapter;

import java.util.ArrayList;
import java.util.List;


public class MonthEventsAdapter extends RecyclerView.Adapter<MonthEventsAdapter.EventWrapperViewHolder> {

    private final Context context;
    private final EventAdapter.OnItemClickListener clickListener;
    private final EventAdapter.OnItemLongClickListener longClickListener;
    private final EventAdapter.OnTaskStatusChangeListener taskStatusChangeListener;
    private final EventAdapter.OnShareButtonClickListener shareButtonClickListener;
    private final EventAdapter.CategoryProvider categoryProvider;

    private List<Event> events = new ArrayList<>();

    public MonthEventsAdapter(
            Context context,
            List<Event> initialEvents,
            EventAdapter.OnItemClickListener clickListener,
            EventAdapter.OnItemLongClickListener longClickListener,
            EventAdapter.OnTaskStatusChangeListener taskStatusChangeListener,
            EventAdapter.OnShareButtonClickListener shareButtonClickListener,
            EventAdapter.CategoryProvider categoryProvider
    ) {
        this.context = context;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        this.taskStatusChangeListener = taskStatusChangeListener;
        this.shareButtonClickListener = shareButtonClickListener;
        this.categoryProvider = categoryProvider;

        if (initialEvents != null) {
            this.events = new ArrayList<>(initialEvents);
        }
    }


    public void updateEvents(List<Event> newEvents) {
        if (newEvents == null) {
            this.events = new ArrayList<>();
        } else {
            this.events = new ArrayList<>(newEvents);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventWrapperViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEventBinding binding = ItemEventBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new EventWrapperViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull EventWrapperViewHolder holder, int position) {
        Event event = events.get(position);
        holder.bind(
                event,
                clickListener,
                longClickListener,
                taskStatusChangeListener,
                shareButtonClickListener,
                categoryProvider
        );
    }

    @Override
    public int getItemCount() {
        return events.size();
    }


    static class EventWrapperViewHolder extends RecyclerView.ViewHolder {

        private final ItemEventBinding binding;

        public EventWrapperViewHolder(@NonNull ItemEventBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(
                Event event,
                EventAdapter.OnItemClickListener clickListener,
                EventAdapter.OnItemLongClickListener longClickListener,
                EventAdapter.OnTaskStatusChangeListener taskStatusChangeListener,
                EventAdapter.OnShareButtonClickListener shareButtonClickListener,
                EventAdapter.CategoryProvider categoryProvider
        ) {

            new EventAdapter.EventViewHolder(binding).bind(
                    event,
                    clickListener,
                    longClickListener,
                    taskStatusChangeListener,
                    shareButtonClickListener,
                    categoryProvider
            );
        }
    }
}
