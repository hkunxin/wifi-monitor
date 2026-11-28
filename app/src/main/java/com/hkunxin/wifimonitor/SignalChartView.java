package com.hkunxin.wifimonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class SignalChartView extends View {
    private List<WifiSample> samples = new ArrayList<>();
    private Paint gridPaint, linePaint, labelPaint, markPaint;
    private Path linePath = new Path();
    private static final int MIN_RSSI = -95;
    private static final int MAX_RSSI = -25;

    public SignalChartView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.parseColor("#333333"));
        gridPaint.setStrokeWidth(1);
        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.parseColor("#4CAF50"));
        linePaint.setStrokeWidth(4);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#AAAAAA"));
        labelPaint.setTextSize(26);
        markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        markPaint.setColor(Color.parseColor("#FF9800"));
        markPaint.setStrokeWidth(2);
    }

    public void setSamples(List<WifiSample> s) { this.samples = s; invalidate(); }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;

        int top = 40, bottom = h - 40, left = 70, right = w - 20;
        int chartH = bottom - top;
        int chartW = right - left;

        for (int rssi = MAX_RSSI; rssi >= MIN_RSSI; rssi -= 10) {
            float y = top + (MAX_RSSI - rssi) * chartH / (float)(MAX_RSSI - MIN_RSSI);
            canvas.drawLine(left, y, right, y, gridPaint);
            canvas.drawText(rssi + " dBm", 4, y + 9, labelPaint);
        }

        if (samples == null || samples.size() < 2) {
            canvas.drawText("采样中...", left + 20, top + 40, labelPaint);
            return;
        }

        int n = samples.size();
        float dx = chartW / (float)(n - 1);

        linePath.reset();
        for (int i = 0; i < n; i++) {
            WifiSample s = samples.get(i);
            float x = left + i * dx;
            float y = top + (MAX_RSSI - s.rssi) * chartH / (float)(MAX_RSSI - MIN_RSSI);
            if (y < top) y = top;
            if (y > bottom) y = bottom;
            if (i == 0) linePath.moveTo(x, y); else linePath.lineTo(x, y);
        }
        canvas.drawPath(linePath, linePaint);

        String prev = null;
        for (int i = 0; i < n; i++) {
            WifiSample s = samples.get(i);
            if (prev != null && s.bssid != null && !s.bssid.equalsIgnoreCase(prev)) {
                float x = left + i * dx;
                canvas.drawLine(x, top, x, bottom, markPaint);
            }
            prev = s.bssid;
        }
    }
}
