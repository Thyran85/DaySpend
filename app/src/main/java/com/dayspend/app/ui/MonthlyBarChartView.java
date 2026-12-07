package com.dayspend.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.dayspend.app.R;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MonthlyBarChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<MonthData> months = new ArrayList<>();
    private String incomeLabel = "";
    private String expensesLabel = "";
    private String emptyMessage = "";

    public MonthlyBarChartView(Context context) {
        super(context);
    }

    public MonthlyBarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public MonthlyBarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setData(List<MonthData> values, String incomeLabel, String expensesLabel,
                        String emptyMessage) {
        months.clear();
        months.addAll(values);
        this.incomeLabel = incomeLabel;
        this.expensesLabel = expensesLabel;
        this.emptyMessage = emptyMessage;
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int minimumWidth = dp(300);
        int desiredWidth = Math.max(minimumWidth, months.size() * dp(72) + dp(48));
        int width = resolveSize(desiredWidth, widthMeasureSpec);
        int height = resolveSize(dp(236), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (months.isEmpty()) {
            paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
            paint.setTextSize(sp(14));
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(emptyMessage, getWidth() / 2f, getHeight() / 2f, paint);
            return;
        }

        int incomeColor = ContextCompat.getColor(getContext(), R.color.income_green);
        int expensesColor = ContextCompat.getColor(getContext(), R.color.expense_red);
        float legendY = dp(15);
        drawLegendItem(canvas, dp(8), legendY, incomeColor, incomeLabel);
        float secondLegendX = dp(130);
        drawLegendItem(canvas, secondLegendX, legendY, expensesColor, expensesLabel);

        long maximum = 1L;
        for (MonthData month : months) {
            maximum = Math.max(maximum, Math.max(month.income, month.expenses));
        }

        float left = dp(52);
        float right = getWidth() - dp(12);
        float top = dp(34);
        float bottom = getHeight() - dp(34);
        float chartHeight = bottom - top;
        paint.setStrokeWidth(dp(1));
        paint.setTextSize(sp(10));
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        for (int tick = 0; tick <= 4; tick++) {
            float y = bottom - chartHeight * tick / 4f;
            paint.setColor(ContextCompat.getColor(getContext(), R.color.divider));
            canvas.drawLine(left, y, right, y, paint);
            paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
            canvas.drawText(formatAxisValue(maximum * tick / 4L), left - dp(6), y + dp(4), paint);
        }

        float groupWidth = (right - left) / months.size();
        float barWidth = Math.min(dp(20), groupWidth * 0.30f);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(sp(11));
        for (int index = 0; index < months.size(); index++) {
            MonthData month = months.get(index);
            float centerX = left + groupWidth * (index + 0.5f);
            float incomeHeight = chartHeight * month.income / (float) maximum;
            float expensesHeight = chartHeight * month.expenses / (float) maximum;

            paint.setColor(incomeColor);
            canvas.drawRect(centerX - barWidth - dp(2), bottom - incomeHeight,
                    centerX - dp(2), bottom, paint);
            paint.setColor(expensesColor);
            canvas.drawRect(centerX + dp(2), bottom - expensesHeight,
                    centerX + barWidth + dp(2), bottom, paint);

            paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
            canvas.drawText(month.label, centerX, getHeight() - dp(10), paint);
        }
    }

    private void drawLegendItem(Canvas canvas, float x, float y, int color, String label) {
        paint.setColor(color);
        canvas.drawRect(x, y - dp(7), x + dp(10), y + dp(3), paint);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTextSize(sp(11));
        paint.setColor(ContextCompat.getColor(getContext(), R.color.text_primary));
        canvas.drawText(label, x + dp(15), y + dp(2), paint);
    }

    private String formatAxisValue(long value) {
        if (value >= 1_000_000_000L) {
            return String.format(Locale.getDefault(), "%.1fB", value / 1_000_000_000d);
        }
        if (value >= 1_000_000L) {
            return String.format(Locale.getDefault(), "%.1fM", value / 1_000_000d);
        }
        if (value >= 10_000L) {
            return String.format(Locale.getDefault(), "%.0fk", value / 1_000d);
        }
        return NumberFormat.getIntegerInstance(Locale.getDefault()).format(value);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                getResources().getDisplayMetrics());
    }

    public static final class MonthData {
        public final String label;
        public final long income;
        public final long expenses;

        public MonthData(String label, long income, long expenses) {
            this.label = label;
            this.income = income;
            this.expenses = expenses;
        }
    }
}
