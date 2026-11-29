package com.finora.financialmanagement.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.finora.financialmanagement.models.CategoryExpense;

import java.util.ArrayList;
import java.util.List;

public class DonutChartView extends View {

    private Paint paintArc;
    private Paint paintDivider;
    private Paint paintLabel;
    private Paint paintAmount;
    private RectF rectF;
    private List<CategoryExpense> dataList = new ArrayList<>();
    private double totalExpense = 0;

    private static final float MIN_SWEEP_DEGREES = 5f;

    public DonutChartView(Context context) {
        super(context);
        init();
    }

    public DonutChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public DonutChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paintArc = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintArc.setStyle(Paint.Style.STROKE);
        paintArc.setStrokeCap(Paint.Cap.BUTT);

        paintDivider = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintDivider.setColor(Color.WHITE);
        paintDivider.setStyle(Paint.Style.STROKE);
        float density = getResources().getDisplayMetrics().density;
        paintDivider.setStrokeWidth(2.5f * density);

        paintLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintLabel.setColor(Color.parseColor("#64748B"));
        paintLabel.setTextAlign(Paint.Align.CENTER);

        paintAmount = new Paint(Paint.ANTI_ALIAS_FLAG);
        paintAmount.setColor(Color.parseColor("#1E293B"));
        paintAmount.setTextAlign(Paint.Align.CENTER);
        paintAmount.setFakeBoldText(true);

        rectF = new RectF();
    }

    public void setData(List<CategoryExpense> data) {
        this.dataList = data != null ? data : new ArrayList<CategoryExpense>();
        invalidate();
    }

    public void setTotalExpense(double total) {
        this.totalExpense = Math.max(0, total);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) return;

        float size = Math.min(width, height);
        float cx = width / 2f;
        float cy = height / 2f;

        // Proportional ring stroke thickness (13% of size)
        float strokeWidth = size * 0.13f;
        paintArc.setStrokeWidth(strokeWidth);

        // Keep stroke safely inside bounds with a 4px safety buffer
        float padding = strokeWidth / 2f + 4f;
        rectF.set(cx - size / 2f + padding, cy - size / 2f + padding,
                  cx + size / 2f - padding, cy + size / 2f - padding);

        float outerRadius = size / 2f - 4f;
        float innerRadius = outerRadius - strokeWidth;

        // Filter items with positive amount
        List<CategoryExpense> validList = new ArrayList<>();
        double sumAmount = 0;
        if (dataList != null) {
            for (CategoryExpense item : dataList) {
                if (item != null && item.getAmount() > 0) {
                    validList.add(item);
                    sumAmount += item.getAmount();
                }
            }
        }

        // Handle empty state: sum is 0 or totalExpense is 0
        if (validList.isEmpty() || (totalExpense <= 0 && sumAmount <= 0)) {
            paintArc.setColor(Color.parseColor("#E2E8F0"));
            canvas.drawArc(rectF, 0f, 360f, false, paintArc);
            drawCenterText(canvas, cx, cy, innerRadius, 0);
            return;
        }

        double displayTotal = totalExpense > 0 ? totalExpense : sumAmount;

        // Single segment case: full 360 ring without dividers
        if (validList.size() == 1) {
            CategoryExpense singleItem = validList.get(0);
            int color = parseColorSafe(singleItem.getColor(), "#2563EB");
            paintArc.setColor(color);
            canvas.drawArc(rectF, -90f, 360f, false, paintArc);
            drawCenterText(canvas, cx, cy, innerRadius, displayTotal);
            return;
        }

        // Multiple segments: calculate proportional angles with minimum angle guard
        int count = validList.size();
        float[] sweeps = new float[count];
        float allocatedSweep = 0;
        int smallSegmentsCount = 0;

        for (int i = 0; i < count; i++) {
            float rawSweep = (float) ((validList.get(i).getAmount() / sumAmount) * 360.0);
            if (rawSweep < MIN_SWEEP_DEGREES) {
                sweeps[i] = MIN_SWEEP_DEGREES;
                allocatedSweep += MIN_SWEEP_DEGREES;
                smallSegmentsCount++;
            } else {
                sweeps[i] = rawSweep;
            }
        }

        // Scale larger segments so total sweep is exactly 360 degrees
        if (smallSegmentsCount > 0 && smallSegmentsCount < count) {
            double remainingAmount = 0;
            for (int i = 0; i < count; i++) {
                if (sweeps[i] > MIN_SWEEP_DEGREES) {
                    remainingAmount += validList.get(i).getAmount();
                }
            }
            float remainingDegrees = 360f - allocatedSweep;
            if (remainingAmount > 0 && remainingDegrees > 0) {
                for (int i = 0; i < count; i++) {
                    if (sweeps[i] > MIN_SWEEP_DEGREES) {
                        sweeps[i] = (float) ((validList.get(i).getAmount() / remainingAmount) * remainingDegrees);
                    }
                }
            }
        }

        // Draw segments
        float startAngle = -90f;
        float[] boundaryAngles = new float[count];

        for (int i = 0; i < count; i++) {
            CategoryExpense item = validList.get(i);
            int color = parseColorSafe(item.getColor(), "#64748B");
            paintArc.setColor(color);

            float sweep = sweeps[i];
            canvas.drawArc(rectF, startAngle, sweep, false, paintArc);

            startAngle += sweep;
            boundaryAngles[i] = startAngle;
        }

        // Draw clean divider lines between segments
        for (int i = 0; i < count; i++) {
            float angle = boundaryAngles[i];
            double rad = Math.toRadians(angle);
            float cos = (float) Math.cos(rad);
            float sin = (float) Math.sin(rad);

            float startX = cx + (innerRadius - 1f) * cos;
            float startY = cy + (innerRadius - 1f) * sin;
            float endX = cx + (outerRadius + 1f) * cos;
            float endY = cy + (outerRadius + 1f) * sin;

            canvas.drawLine(startX, startY, endX, endY, paintDivider);
        }

        drawCenterText(canvas, cx, cy, innerRadius, displayTotal);
    }

    private void drawCenterText(Canvas canvas, float cx, float cy, float innerRadius, double amount) {
        float density = getResources().getDisplayMetrics().density;

        // Label: "Total Keluar"
        float labelSize = Math.max(10f * density, innerRadius * 0.22f);
        paintLabel.setTextSize(labelSize);

        // Amount: formatted Rupiah string
        String amountText = CurrencyUtils.formatRupiah(amount);
        float amountSize = Math.max(12f * density, innerRadius * 0.28f);
        paintAmount.setTextSize(amountSize);

        // Auto-scale amount text size to comfortably fit inside the donut hole
        float maxTextWidth = innerRadius * 1.65f;
        float textWidth = paintAmount.measureText(amountText);
        if (textWidth > maxTextWidth && textWidth > 0) {
            amountSize = amountSize * (maxTextWidth / textWidth);
            paintAmount.setTextSize(amountSize);
        }

        // Perfect vertical centering using Paint.FontMetrics
        Paint.FontMetrics labelFm = paintLabel.getFontMetrics();
        Paint.FontMetrics amountFm = paintAmount.getFontMetrics();

        float labelHeight = labelFm.descent - labelFm.ascent;
        float amountHeight = amountFm.descent - amountFm.ascent;
        float gap = 3f * density;

        float totalTextHeight = labelHeight + gap + amountHeight;
        float topY = cy - totalTextHeight / 2f;

        float labelBaseline = topY - labelFm.ascent;
        float amountBaseline = labelBaseline + labelFm.descent + gap - amountFm.ascent;

        canvas.drawText("Total Keluar", cx, labelBaseline, paintLabel);
        canvas.drawText(amountText, cx, amountBaseline, paintAmount);
    }

    private int parseColorSafe(String colorHex, String fallbackHex) {
        if (colorHex != null && !colorHex.trim().isEmpty()) {
            try {
                return Color.parseColor(colorHex.trim());
            } catch (Exception ignored) {}
        }
        return Color.parseColor(fallbackHex);
    }
}
