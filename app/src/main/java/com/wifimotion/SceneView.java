package com.wifimotion;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/** Decorative 3D scene. The figure is only a symbol for "motion detected". */
public class SceneView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean alert;
    private float fade;      // 0 = figure hidden, 1 = fully shown
    private float angle;

    // head, neck, hip, shoulders, elbows, hands, knees, feet (x, y)
    private static final float[][] JOINTS = {
        {0, 1.75f}, {0, 1.5f}, {0, .95f},
        {-.25f, 1.45f}, {.25f, 1.45f}, {-.38f, 1.15f}, {.38f, 1.15f}, {-.45f, .85f}, {.45f, .85f},
        {-.18f, .5f}, {.18f, .5f}, {-.22f, 0}, {.22f, 0}
    };
    private static final int[][] BONES = {
        {0, 1}, {1, 2}, {1, 3}, {1, 4}, {3, 5}, {4, 6}, {5, 7}, {6, 8}, {2, 9}, {2, 10}, {9, 11}, {10, 12}
    };

    public SceneView(Context c) {
        super(c);
        setBackgroundColor(Color.rgb(8, 10, 16));
    }

    public void setAlert(boolean on) { alert = on; }

    /** Projects a point in room space to the screen. */
    private float[] project(float x, float y, float z) {
        double a = angle;
        float rx = (float) (x * Math.cos(a) - z * Math.sin(a));
        float rz = (float) (x * Math.sin(a) + z * Math.cos(a));
        float tilt = .45f;
        float ry = (float) ((y - 1) * Math.cos(tilt) + rz * Math.sin(tilt));
        float depth = (float) (rz * Math.cos(tilt) - (y - 1) * Math.sin(tilt)) + 8;
        float scale = Math.min(getWidth(), getHeight() * 1.2f) * 1.25f / depth;
        return new float[] {getWidth() / 2f + rx * scale, getHeight() * .55f - ry * scale};
    }

    private void line(Canvas c, float[] a, float[] b) {
        c.drawLine(a[0], a[1], b[0], b[1], p);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        angle += .004f;
        fade = Math.max(0, Math.min(1, fade + (alert ? .08f : -.04f)));

        // floor grid
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2);
        p.setColor(Color.rgb(30, 110, 50));
        for (int i = -5; i <= 5; i++) {
            float v = i * .6f;
            line(canvas, project(v, 0, -3), project(v, 0, 3));
            line(canvas, project(-3, 0, v), project(3, 0, v));
        }

        // blue dome
        p.setColor(Color.argb(90, 50, 110, 255));
        float r = 2.6f;
        for (int lat = 0; lat < 6; lat++) {
            double t = lat * Math.PI / 12;
            ring(canvas, (float) (r * Math.cos(t)), (float) (r * Math.sin(t)));
        }
        for (int lon = 0; lon < 12; lon++) {
            double g = lon * Math.PI / 6;
            float[] prev = null;
            for (int k = 0; k <= 12; k++) {
                double t = k * Math.PI / 24;
                float[] q = project((float) (r * Math.cos(t) * Math.cos(g)), (float) (r * Math.sin(t)),
                        (float) (r * Math.cos(t) * Math.sin(g)));
                if (prev != null) line(canvas, prev, q);
                prev = q;
            }
        }

        if (fade > 0) drawFigure(canvas);
        postInvalidateDelayed(33);
    }

    private void ring(Canvas canvas, float radius, float y) {
        float[] prev = null;
        for (int k = 0; k <= 36; k++) {
            double g = k * Math.PI / 18;
            float[] q = project((float) (radius * Math.cos(g)), y, (float) (radius * Math.sin(g)));
            if (prev != null) line(canvas, prev, q);
            prev = q;
        }
    }

    private void drawFigure(Canvas canvas) {
        float[][] s = new float[JOINTS.length][];
        for (int i = 0; i < JOINTS.length; i++) s[i] = project(JOINTS[i][0], JOINTS[i][1], 0);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(Color.argb((int) (60 * fade), 60, 255, 100));
        p.setStrokeWidth(28);
        for (int[] b : BONES) line(canvas, s[b[0]], s[b[1]]);
        p.setColor(Color.argb((int) (255 * fade), 60, 255, 100));
        p.setStrokeWidth(8);
        for (int[] b : BONES) line(canvas, s[b[0]], s[b[1]]);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb((int) (255 * fade), 255, 70, 70));
        for (float[] j : s) canvas.drawCircle(j[0], j[1], 9, p);
    }
}
