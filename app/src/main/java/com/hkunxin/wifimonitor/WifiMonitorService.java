package com.hkunxin.wifimonitor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class WifiMonitorService extends Service {
    public static final String ACTION_UPDATE = "com.hkunxin.wifimonitor.UPDATE";
    private static final String TAG = "WifiMon";
    private static final String CHANNEL_ID = "wifi_monitor";
    private static final int SAMPLE_INTERVAL_MS = 1000;
    private static final int MAX_SAMPLES = 300;

    private WifiManager wifiManager;
    private Handler handler;
    private Runnable sampleTask;
    private String lastBssid;
    private long lastBssidChange;
    private final List<WifiSample> samples = new ArrayList<>();
    private final List<RoamEvent> roamEvents = new ArrayList<>();
    private WifiSample latest;

    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        public WifiMonitorService getService() { return WifiMonitorService.this; }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wifiManager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        handler = new Handler(Looper.getMainLooper());
        createChannel();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, buildNotification(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, buildNotification());
        }
        startSampling();
        Log.i(TAG, "service started");
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "WiFi 监控", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            b = new Notification.Builder(this, CHANNEL_ID);
        } else {
            b = new Notification.Builder(this);
        }
        return b.setContentTitle("WiFi 监控运行中")
                .setContentText("实时监控信号与路由切换")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void startSampling() {
        sampleTask = new Runnable() {
            @Override
            public void run() {
                sample();
                handler.postDelayed(this, SAMPLE_INTERVAL_MS);
            }
        };
        handler.post(sampleTask);
    }

    private void sample() {
        if (wifiManager == null) return;
        WifiInfo info = wifiManager.getConnectionInfo();
        if (info == null) return;
        String ssid = info.getSSID();
        String bssid = info.getBSSID();
        int rssi = info.getRssi();
        int freq = info.getFrequency();
        int link = info.getLinkSpeed();

        WifiSample s = new WifiSample(System.currentTimeMillis(), ssid, bssid, rssi, freq, link);
        synchronized (samples) {
            samples.add(s);
            if (samples.size() > MAX_SAMPLES) samples.remove(0);
        }
        latest = s;

        if (bssid != null && !bssid.equalsIgnoreCase(lastBssid)) {
            if (lastBssid != null) {
                long dwell = System.currentTimeMillis() - lastBssidChange;
                RoamEvent ev = new RoamEvent(System.currentTimeMillis(), lastBssid, bssid, rssi, dwell);
                synchronized (roamEvents) {
                    roamEvents.add(0, ev);
                    if (roamEvents.size() > 100) roamEvents.remove(roamEvents.size() - 1);
                }
                Log.i(TAG, "ROAM " + lastBssid + " -> " + bssid + " dwell=" + dwell + "ms rssi=" + rssi);
            }
            lastBssid = bssid;
            lastBssidChange = System.currentTimeMillis();
        }

        Intent update = new Intent(ACTION_UPDATE);
        update.setPackage(getPackageName());
        sendBroadcast(update);
    }

    public List<WifiSample> getSamples() {
        synchronized (samples) { return new ArrayList<>(samples); }
    }

    public List<RoamEvent> getRoamEvents() {
        synchronized (roamEvents) { return new ArrayList<>(roamEvents); }
    }

    public WifiSample getLatest() { return latest; }

    @Override
    public IBinder onBind(Intent intent) { return binder; }

    @Override
    public void onDestroy() {
        if (handler != null && sampleTask != null) handler.removeCallbacks(sampleTask);
        super.onDestroy();
    }
}
