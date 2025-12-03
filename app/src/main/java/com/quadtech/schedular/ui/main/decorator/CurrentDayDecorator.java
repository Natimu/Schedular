package com.quadtech.schedular.ui.main.decorator;

import android.content.Context;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;

import com.quadtech.schedular.R;
import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.DayViewDecorator;
import com.prolificinteractive.materialcalendarview.DayViewFacade;

public class CurrentDayDecorator implements DayViewDecorator {

    private final CalendarDay currentDay;
    private final Drawable drawable;

    public CurrentDayDecorator(Context context) {
        currentDay = CalendarDay.today();
        drawable = ContextCompat.getDrawable(context, R.drawable.ic_current_day_marker);
    }

    @Override
    public boolean shouldDecorate(CalendarDay day) {
        return day.equals(currentDay);
    }

    @Override
    public void decorate(DayViewFacade view) {
        view.setBackgroundDrawable(drawable);
    }
}
