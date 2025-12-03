package com.quadtech.schedular.ui.main.decorator;

import android.content.Context;
import android.graphics.drawable.Drawable;

import androidx.core.content.ContextCompat;

import com.quadtech.schedular.R;
import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.DayViewDecorator;
import com.prolificinteractive.materialcalendarview.DayViewFacade;

public class SelectionDecorator implements DayViewDecorator {
    private final Drawable selectionDrawable;

    public SelectionDecorator(Context context) {
        this.selectionDrawable = ContextCompat.getDrawable(context, R.drawable.calendar_selection_bg);
    }

    @Override
    public boolean shouldDecorate(CalendarDay day) {
        return true; // applies to all days; drawable only shows on selection
    }

    @Override
    public void decorate(DayViewFacade view) {
        if (selectionDrawable != null) {
            view.setSelectionDrawable(selectionDrawable);
        }
    }
}
