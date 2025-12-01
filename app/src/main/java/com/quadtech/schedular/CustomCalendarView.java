package com.quadtech.schedular;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.ViewGroup;

import org.threeten.bp.LocalDate;
import org.threeten.bp.DayOfWeek;
import org.threeten.bp.format.DateTimeFormatter;
import org.threeten.bp.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;

public class CustomCalendarView extends LinearLayout {

    public enum Mode { MONTH, WEEK }

    public interface OnDateSelectedListener {
        void onDateSelected(LocalDate date);
    }

    public interface OnDateLongClickListener {
        void onDateLongClick(LocalDate date);
    }

    public interface OnWeekTabClickListener {
        void onWeekTabClick(LocalDate weekStart);
    }

    private Mode mode = Mode.MONTH;
    private LocalDate anchorDate = LocalDate.now();
    private LocalDate selectedDate = LocalDate.now();
    private final Map<LocalDate, Integer> eventColors = new HashMap<>();

    private TextView monthTitle;
    private ImageButton prevButton;
    private ImageButton nextButton;
    private RecyclerView recyclerView;
    private CalendarAdapter adapter;

    private OnDateSelectedListener onDateSelectedListener;
    private OnDateLongClickListener onDateLongClickListener;
    private OnWeekTabClickListener onWeekTabClickListener;

    private final DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy");

    public CustomCalendarView(Context context) {
        super(context);
        init(context);
    }

    public CustomCalendarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CustomCalendarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setOrientation(VERTICAL);
        LayoutInflater.from(context).inflate(R.layout.view_custom_calendar, this, true);
        monthTitle = findViewById(R.id.monthTitle);
        prevButton = findViewById(R.id.prevButton);
        nextButton = findViewById(R.id.nextButton);
        recyclerView = findViewById(R.id.calendarRecycler);
        recyclerView.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(context));
        adapter = new CalendarAdapter();
        recyclerView.setAdapter(adapter);

        prevButton.setOnClickListener(v -> {
            if (mode == Mode.MONTH) {
                anchorDate = anchorDate.minusMonths(1);
            } else {
                anchorDate = anchorDate.minusWeeks(1);
            }
            refresh();
        });

        nextButton.setOnClickListener(v -> {
            if (mode == Mode.MONTH) {
                anchorDate = anchorDate.plusMonths(1);
            } else {
                anchorDate = anchorDate.plusWeeks(1);
            }
            refresh();
        });

        refresh();
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        refresh();
    }

    public void setSelectedDate(LocalDate date) {
        if (date == null) return;
        this.selectedDate = date;
        if (mode == Mode.MONTH) {
            anchorDate = LocalDate.of(date.getYear(), date.getMonth(), 1);
        } else {
            anchorDate = date;
        }
        refresh();
    }

    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    public void setEventDates(Map<LocalDate, Integer> datesWithColors) {
        eventColors.clear();
        if (datesWithColors != null) {
            eventColors.putAll(datesWithColors);
        }
        refresh();
    }

    public void setOnDateSelectedListener(OnDateSelectedListener listener) {
        this.onDateSelectedListener = listener;
    }

    public void setOnDateLongClickListener(OnDateLongClickListener listener) {
        this.onDateLongClickListener = listener;
    }

    public void setOnWeekTabClickListener(OnWeekTabClickListener listener) {
        this.onWeekTabClickListener = listener;
    }

    private void refresh() {
        List<WeekRow> weeks = buildWeeks();
        monthTitle.setText(mode == Mode.MONTH ? anchorDate.format(monthFormatter) : weekTitle());
        adapter.setWeeks(weeks);
    }

    private String weekTitle() {
        LocalDate start = anchorDate.with(org.threeten.bp.DayOfWeek.SUNDAY);
        LocalDate end = start.plusDays(6);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d");
        return fmt.format(start) + " - " + fmt.format(end);
    }

    private List<WeekRow> buildWeeks() {
        List<WeekRow> weeks = new ArrayList<>();
        if (mode == Mode.MONTH) {
            LocalDate firstOfMonth = anchorDate.withDayOfMonth(1);
            LocalDate start = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
            LocalDate end = firstOfMonth.with(TemporalAdjusters.lastDayOfMonth())
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));
            for (LocalDate weekStart = start; !weekStart.isAfter(end); weekStart = weekStart.plusWeeks(1)) {
                weeks.add(makeWeekRow(weekStart, firstOfMonth.getMonth().getValue()));
            }
        } else {
            LocalDate weekStart = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
            weeks.add(makeWeekRow(weekStart, weekStart.getMonth().getValue()));
        }
        return weeks;
    }

    private WeekRow makeWeekRow(LocalDate weekStart, int inMonthValue) {
        List<DayCell> days = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            days.add(makeCell(date, date.getMonthValue() == inMonthValue));
        }
        return new WeekRow(weekStart, days);
    }

    private DayCell makeCell(LocalDate date, boolean inMonth) {
        boolean isToday = LocalDate.now().equals(date);
        boolean isSelected = selectedDate != null && selectedDate.equals(date);
        Integer color = eventColors.get(date);
        return new DayCell(date, inMonth, isToday, isSelected, color);
    }

    private class CalendarAdapter extends RecyclerView.Adapter<WeekViewHolder> {
        private final List<WeekRow> weeks = new ArrayList<>();

        @Override
        public WeekViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_week_row, parent, false);
            return new WeekViewHolder(view);
        }

        @Override
        public void onBindViewHolder(WeekViewHolder holder, int position) {
            holder.bind(weeks.get(position));
        }

        @Override
        public int getItemCount() {
            return weeks.size();
        }

        void setWeeks(List<WeekRow> newWeeks) {
            weeks.clear();
            weeks.addAll(newWeeks);
            notifyDataSetChanged();
        }
    }

    private class WeekViewHolder extends RecyclerView.ViewHolder {
        private final View weekTab;
        private final LinearLayout dayContainer;

        WeekViewHolder(View itemView) {
            super(itemView);
            weekTab = itemView.findViewById(R.id.weekTab);
            dayContainer = itemView.findViewById(R.id.dayContainer);
        }

        void bind(WeekRow week) {
            weekTab.setVisibility(mode == Mode.MONTH ? View.VISIBLE : View.GONE);
            weekTab.setOnClickListener(v -> {
                if (onWeekTabClickListener != null) {
                    onWeekTabClickListener.onWeekTabClick(week.weekStart);
                }
            });

            dayContainer.removeAllViews();
            for (DayCell cell : week.days) {
                View dayView = LayoutInflater.from(getContext()).inflate(R.layout.item_calendar_day, dayContainer, false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f);
                dayView.setLayoutParams(lp);

                TextView dayText = dayView.findViewById(R.id.dayText);
                View eventBar = dayView.findViewById(R.id.eventBar);

                dayText.setText(String.valueOf(cell.date.getDayOfMonth()));
                dayText.setAlpha(cell.inMonth ? 1f : 0.4f);

                if (cell.eventColor != null) {
                    eventBar.setVisibility(View.VISIBLE);
                    eventBar.setBackgroundColor(cell.eventColor);
                } else {
                    eventBar.setVisibility(View.GONE);
                }

                if (cell.isSelected) {
                    dayView.setBackgroundResource(R.drawable.calendar_selection_bg);
                } else if (cell.isToday) {
                    dayView.setBackgroundResource(R.drawable.ic_current_day_marker);
                } else {
                    dayView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                }

                dayView.setOnClickListener(v -> {
                    selectedDate = cell.date;
                    if (onDateSelectedListener != null) {
                        onDateSelectedListener.onDateSelected(cell.date);
                    }
                    refresh();
                });
                dayView.setOnLongClickListener(v -> {
                    if (onDateLongClickListener != null) {
                        onDateLongClickListener.onDateLongClick(cell.date);
                        return true;
                    }
                    return false;
                });

                dayContainer.addView(dayView);
            }
        }
    }

    private static class DayCell {
        final LocalDate date;
        final boolean inMonth;
        final boolean isToday;
        final boolean isSelected;
        final Integer eventColor;

        DayCell(LocalDate date, boolean inMonth, boolean isToday, boolean isSelected, Integer eventColor) {
            this.date = date;
            this.inMonth = inMonth;
            this.isToday = isToday;
            this.isSelected = isSelected;
            this.eventColor = eventColor;
        }
    }

    private static class WeekRow {
        final LocalDate weekStart;
        final List<DayCell> days;

        WeekRow(LocalDate weekStart, List<DayCell> days) {
            this.weekStart = weekStart;
            this.days = days;
        }
    }
}
