package com.dayspend.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.dayspend.app.R;

import java.util.ArrayList;
import java.util.List;

public class CategoryPieChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final List<Slice> slices = new ArrayList<>();
    private String emptyMessage = "";
    private double totalAmount;

    public CategoryPieChartView(Context context) {
        super(context);
    }

    public CategoryPieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public CategoryPieChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setData(List<Slice> values, String emptyMessage) {
        slices.clear();
        slices.addAll(values);
        totalAmount = 0d;
        for (Slice slice : slices) {
            totalAmount += slice.amount;
        }
        this.emptyMessage = emptyMessage;
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (slices.isEmpty()) {
            paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
            paint.setTextSize(sp14());
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(emptyMessage, getWidth() / 2f, getHeight() / 2f, paint);
            return;
        }

        float diameter = Math.min(getWidth() - dp(32), getHeight() - dp(20));
        float left = (getWidth() - diameter) / 2f;
        float top = (getHeight() - diameter) / 2f;
        bounds.set(left, top, left + diameter, top + diameter);
        if (totalAmount <= 0d) {
            paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
            paint.setTextSize(sp14());
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(emptyMessage, getWidth() / 2f, getHeight() / 2f, paint);
            return;
        }

        float startAngle = -90f;
        paint.setStyle(Paint.Style.FILL);
        for (Slice slice : slices) {
            float sweepAngle = (float) (slice.amount / totalAmount * 360d);
            paint.setColor(slice.color);
            canvas.drawArc(bounds, startAngle, sweepAngle, true, paint);
            startAngle += sweepAngle;
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp14() {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f,
                getResources().getDisplayMetrics());
    }

    public static final class Slice {
        public final String label;
        public final long amount;
        public final int color;

        public Slice(String label, long amount, int color) {
            this.label = label;
            this.amount = amount;
            this.color = color;
        }
    }
}
