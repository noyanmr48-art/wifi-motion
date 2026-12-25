package com.wifimotion;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import java.util.ArrayDeque;

public class GraphView extends View {
    private final ArrayDeque<Integer> values = new ArrayDeque<>();
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint();

    public GraphView(Context c) {
        super(c);
        line.setColor(Color.GREEN);
        line.setStrokeWidth(5);
        grid.setColor(Color.DKGRAY);
        grid.setTextSize(28);
    }

    public void add(int rssi) {
        values.addLast(rssi);
        if (values.size() > 120) values.removeFirst();
        invalidate();
    }

    public void clear() { values.clear(); invalidate(); }

    private float y(int v) { return getHeight() * (-20 - Math.max(-100, Math.min(-20, v))) / 80f; }

    @Override
    protected void onDraw(Canvas canvas) {
        for (int v = -30; v >= -90; v -= 20) {
            canvas.drawLine(0, y(v), getWidth(), y(v), grid);
            canvas.drawText(v + " dBm", 4, y(v) - 6, grid);
        }
        float step = getWidth() / 119f, x = 0;
        Integer prev = null;
        for (int v : values) {
            if (prev != null) canvas.drawLine(x - step, y(prev), x, y(v), line);
            prev = v;
            x += step;
        }
    }
}
