package com.wifimotion;

import android.app.Activity;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PERIOD_MS = 500;
    private static final int WAIT_TICKS = 20;   // 10 seconds to move away
    private static final int LEARN_TICKS = 60;  // 30 seconds of measuring

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Detector detector = new Detector();
    private final List<Integer> samples = new ArrayList<>();
    private WifiManager wifi;
    private ToneGenerator tone;
    private TextView status, value;
    private GraphView graph;
    private SceneView scene;
    private int tick = -1;   // -1 means not calibrating
    private boolean calibrated, wasMoving;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 96, 32, 64);
        root.setFitsSystemWindows(true);

        status = text(26);
        value = text(18);
        graph = new GraphView(this);
        scene = new SceneView(this);
        TextView note = text(13);
        note.setTextColor(Color.GRAY);
        note.setText("কঙ্কালটি শুধু নড়াচড়ার প্রতীক, আসল অবস্থান বা ভঙ্গি নয়");
        Button button = new Button(this);
        button.setText("ফাঁকা ঘর মাপুন");
        button.setOnClickListener(v -> {
            samples.clear();
            tick = 0;
            calibrated = false;
            scene.setAlert(false);
        });

        root.addView(status);
        root.addView(value);
        root.addView(scene, new LinearLayout.LayoutParams(-1, 0, 3));
        root.addView(note);
        root.addView(graph, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(button);
        setContentView(root);
        status.setText("ফোন স্থির রেখে বোতাম চাপুন");
    }

    private TextView text(int size) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 16, 0, 16);
        return t;
    }

    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            sample();
            handler.postDelayed(this, PERIOD_MS);
        }
    };

    @SuppressWarnings("deprecation")
    private void sample() {
        int rssi = wifi.getConnectionInfo().getRssi();
        if (!wifi.isWifiEnabled() || rssi <= -127) {
            show("WiFi সংযোগ নেই", Color.GRAY);
            value.setText("");
            scene.setAlert(false);
            return;
        }
        value.setText("সিগন্যাল: " + rssi + " dBm");
        graph.add(rssi);
        boolean moving = detector.add(rssi);

        if (tick >= 0) {
            tick++;
            if (tick <= WAIT_TICKS) {
                show("সরে যান: " + (WAIT_TICKS - tick) / 2 + " সেকেন্ড", Color.YELLOW);
            } else {
                samples.add(rssi);
                show("মাপা হচ্ছে: " + (LEARN_TICKS - samples.size()) / 2 + " সেকেন্ড", Color.CYAN);
                if (samples.size() >= LEARN_TICKS) {
                    detector.calibrate(samples);
                    calibrated = true;
                    wasMoving = false;
                    tick = -1;
                    beep();
                }
            }
        } else if (calibrated) {
            show(moving ? "নড়াচড়া ধরা পড়েছে!" : "শান্ত", moving ? Color.RED : Color.GREEN);
            if (moving && !wasMoving) beep();
            wasMoving = moving;
            scene.setAlert(moving);
        }
    }

    private void show(String s, int color) {
        status.setText(s);
        status.setTextColor(color);
    }

    private void beep() {
        if (tone != null) tone.startTone(ToneGenerator.TONE_PROP_BEEP, 300);
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
        } catch (RuntimeException e) {
            tone = null;
        }
        handler.post(loop);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(loop);
        if (tone != null) tone.release();
        tone = null;
        super.onPause();
    }
}
