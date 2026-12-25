package com.wifimotion;

import java.util.ArrayDeque;

/** Compares recent signal strength with an empty-room baseline. */
public class Detector {
    static final int WINDOW = 10;
    private final ArrayDeque<Integer> recent = new ArrayDeque<>();
    private double baseMean, baseStd;
    private boolean ready;

    public void calibrate(Iterable<Integer> samples) {
        baseMean = mean(samples);
        baseStd = std(samples);
        ready = true;
        recent.clear();
    }

    /** Returns true when the recent signal differs clearly from the baseline. */
    public boolean add(int rssi) {
        recent.addLast(rssi);
        if (recent.size() > WINDOW) recent.removeFirst();
        if (!ready || recent.size() < WINDOW) return false;
        return std(recent) > Math.max(1.5, baseStd * 2.5)
                || Math.abs(mean(recent) - baseMean) > Math.max(3.0, baseStd * 3);
    }

    static double mean(Iterable<Integer> v) {
        double s = 0; int n = 0;
        for (int x : v) { s += x; n++; }
        return n == 0 ? 0 : s / n;
    }

    static double std(Iterable<Integer> v) {
        double m = mean(v), s = 0; int n = 0;
        for (int x : v) { s += (x - m) * (x - m); n++; }
        return n == 0 ? 0 : Math.sqrt(s / n);
    }
}
