package com.quadtech.schedular.ui.daily;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quadtech.schedular.databinding.ItemEventBinding;
import com.quadtech.schedular.databinding.ItemHourBinding;
import com.quadtech.schedular.R;
import com.quadtech.schedular.data.entity.Event;
import com.quadtech.schedular.ui.events.EventAdapter;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HourlyEventAdapter extends RecyclerView.Adapter<HourlyEventAdapter.HourViewHolder> {

    private final Context context;
    private final List<Event>[] eventsByHour = new List[24];
    private final EventAdapter.OnItemClickListener clickListener;
    private final EventAdapter.OnItemLongClickListener longClickListener;
    private final EventAdapter.OnTaskStatusChangeListener taskStatusChangeListener;
    private final EventAdapter.OnShareButtonClickListener shareButtonClickListener;
    private final EventAdapter.CategoryProvider categoryProvider;

    public HourlyEventAdapter(Context context, List<Event> events, EventAdapter.OnItemClickListener clickListener, EventAdapter.OnItemLongClickListener longClickListener, EventAdapter.OnTaskStatusChangeListener taskStatusChangeListener, EventAdapter.OnShareButtonClickListener shareButtonClickListener, EventAdapter.CategoryProvider categoryProvider) {
        this.context = context;
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        this.taskStatusChangeListener = taskStatusChangeListener;
        this.shareButtonClickListener = shareButtonClickListener;
        this.categoryProvider = categoryProvider;
        for (int i = 0; i < 24; i++) {
            eventsByHour[i] = new java.util.ArrayList<>();
        }
        for (Event event : events) {
            if (event.startDate == null) continue;
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(event.startDate);
            int startHour = cal.get(Calendar.HOUR_OF_DAY);
            if (startHour >= 0 && startHour < 24) {
                eventsByHour[startHour].add(event);
            }
        }
    }

    @NonNull
    @Override
    public HourViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHourBinding binding = ItemHourBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new HourViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HourViewHolder holder, int hour) {
        holder.bind(hour, eventsByHour[hour]);
    }

    @Override
    public int getItemCount() {
        return 24;
    }

    class HourViewHolder extends RecyclerView.ViewHolder {
        private final ItemHourBinding binding;

        public HourViewHolder(ItemHourBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(int hour, List<Event> eventsInHour) {
            SimpleDateFormat hourFormat = new SimpleDateFormat("h a", Locale.getDefault());
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, 0);
            binding.hourTextView.setText(hourFormat.format(cal.getTime()));
            if (eventsInHour != null && !eventsInHour.isEmpty()) {
                binding.hourTextView.setTextColor(context.getResources().getColor(android.R.color.black));
            } else {
                binding.hourTextView.setTextColor(context.getResources().getColor(R.color.light_gray));
            }

            binding.eventsContainer.removeAllViews();
            for (Event event : eventsInHour) {
                ItemEventBinding eventBinding = ItemEventBinding.inflate(LayoutInflater.from(context));
                new EventAdapter.EventViewHolder(eventBinding).bind(event, clickListener, longClickListener, taskStatusChangeListener, shareButtonClickListener, categoryProvider);
                binding.eventsContainer.addView(eventBinding.getRoot());
            }
        }
    }
}
