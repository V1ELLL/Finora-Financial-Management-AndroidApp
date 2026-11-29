package com.finora.financialmanagement.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class BarChartView extends View {

    private Paint paintBar;
    private Paint paintText;
    private Paint paintGrid;
    private RectF rectBar;
    private List<Double> values = new ArrayList<>();
    private List<String> labels = new ArrayList<>();

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paintBar = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintBar.setColor(Color.parseColor("#2563EB"));
        paintBar.setStyle(Paint.Style.FILL);

        paintText = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintText.setColor(Color.parseColor("#64748B"));
        paintText.setTextAlign(Paint.Align.CENTER);

        paintGrid = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintGrid.setColor(Color.parseColor("#F1F5F9"));
        paintGrid.setStrokeWidth(2f);

        rectBar = new RectF();
    }

    public void setData(List<Double> values, List<String> labels) {
        this.values = values != null ? values : new ArrayList<Double>();
        this.labels = labels != null ? labels : new ArrayList<String>();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0 || values.isEmpty()) return;

        double maxVal = 1;
        for (Double d : values) {
            if (d > maxVal) maxVal = d;
        }

        float density = getResources().getDisplayMetrics().density;
        float bottomPadding = 28f * density;
        float topPadding = 16f * density;
        float chartHeight = height - bottomPadding - topPadding;
        float count = values.size();
        float barWidth = Math.min(32f * density, (width / count) * 0.45f);
        float spacing = width / count;

        paintText.setTextSize(11f * density);

        for (int i = 0; i < count; i++) {
            float centerX = i * spacing + spacing / 2f;
            float left = centerX - barWidth / 2f;
            float right = centerX + barWidth / 2f;

            double val = values.get(i);
            float barH = (float) ((val / maxVal) * chartHeight);
            if (barH < 6f && val > 0) barH = 6f; // Minimum visible height

            float bottom = height - bottomPadding;
            float top = bottom - barH;

            rectBar.set(left, top, right, bottom);
            canvas.drawRoundRect(rectBar, 8f, 8f, paintBar);

            if (i < labels.size()) {
                canvas.drawText(labels.get(i), centerX, height - 6f, paintText);
            }
        }
    }
}
