package com.example.expensesplitter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.HashMap;
import java.util.Map;

public class PieChartView extends View {

    private Map<String, Float> data = new HashMap<>();
    private Map<String, Integer> colors = new HashMap<>(); 
    private float total = 0f;

    private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private RectF rectF = new RectF();

    public PieChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStyle(Paint.Style.FILL);
    }

    public void setData(Map<String, Float> data, Map<String, Integer> colors) {
        this.data = data;
        this.colors = colors;
        this.total = 0f;
        for (float val : data.values()) {
            this.total += val;
        }
        invalidate(); // redrawing
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (total == 0) return;

        float width = getWidth();
        float height = getHeight();
        float radius = Math.min(width, height) / 2f * 0.95f;

        float cx = width / 2f;
        float cy = height / 2f;

        rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);

        float startAngle = -90f; // Start at top
        for (Map.Entry<String, Float> entry : data.entrySet()) {
            float sweepAngle = (entry.getValue() / total) * 360f;
            paint.setColor(colors.getOrDefault(entry.getKey(), Color.GRAY));
            canvas.drawArc(rectF, startAngle, sweepAngle, true, paint);
            startAngle += sweepAngle;
        }
    }
}
