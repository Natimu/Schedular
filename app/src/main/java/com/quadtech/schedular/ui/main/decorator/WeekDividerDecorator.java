package com.quadtech.schedular.ui.main.decorator;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

import androidx.core.content.ContextCompat;

import com.quadtech.schedular.R;
import com.prolificinteractive.materialcalendarview.CalendarDay;
import com.prolificinteractive.materialcalendarview.DayViewDecorator;
import com.prolificinteractive.materialcalendarview.DayViewFacade;

import android.text.style.LineBackgroundSpan;

public class WeekDividerDecorator implements DayViewDecorator {
    private final int lineColor;
    private final float strokeWidthPx;

    public WeekDividerDecorator(Context context) {
        lineColor = ContextCompat.getColor(context, R.color.line_gray);
        strokeWidthPx = context.getResources().getDisplayMetrics().density; // ~1dp
    }

    @Override
    public boolean shouldDecorate(CalendarDay day) {
        return true; // apply to every day cell
    }

    @Override
    public void decorate(DayViewFacade view) {
        view.addSpan(new WeekLineSpan(lineColor, strokeWidthPx));
    }

    private static class WeekLineSpan implements LineBackgroundSpan {
        private final int color;
        private final float strokeWidth;

        WeekLineSpan(int color, float strokeWidth) {
            this.color = color;
            this.strokeWidth = strokeWidth;
        }

        @Override
        public void drawBackground(Canvas canvas, Paint paint, int left, int right, int top, int baseline, int bottom, CharSequence charSequence, int start, int end, int lnum) {
            int oldColor = paint.getColor();
            float oldStroke = paint.getStrokeWidth();
            Paint.Cap oldCap = paint.getStrokeCap();
            paint.setColor(color);
            paint.setStrokeWidth(strokeWidth);
            paint.setStrokeCap(Paint.Cap.SQUARE);
            // Use clip bounds but overdraw to bridge any spacing between cells.
            int widthStart = canvas.getClipBounds().left;
            int widthEnd = canvas.getClipBounds().right;
            float y = canvas.getClipBounds().top + strokeWidth / 2f; // line at top edge of tile
            float overdraw = strokeWidth * 8; // extend past edges to cover gaps
            canvas.drawLine(widthStart - overdraw, y, widthEnd + overdraw, y, paint);
            paint.setColor(oldColor);
            paint.setStrokeWidth(oldStroke);
            paint.setStrokeCap(oldCap);
        }
    }
}
