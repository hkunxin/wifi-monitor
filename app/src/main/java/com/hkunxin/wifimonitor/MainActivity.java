package com.hkunxin.wifimonitor;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_PERM = 100;
    private TextView tvSsid, tvBssid, tvRouter, tvRssi, tvFreq, tvSpeed, tvStatus, tvRoamCount;
    private SignalChartView chart;
    private ListView lvTimeline;
    private TimelineAdapter adapter;
    private WifiMonitorService service;
    private boolean bound = false;
    private Handler uiHandler;
    private Runnable uiPoll;

    private final ServiceConnection conn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder b) {
            service = ((WifiMonitorService.LocalBinder) b).getService();
            bound = true;
            refresh();
        }
        @Override public void onServiceDisconnected(ComponentName name) { bound = false; }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refresh(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        tvSsid = findViewById(R.id.tvSsid);
        tvBssid = findViewById(R.id.tvBssid);
        tvRouter = findViewById(R.id.tvRouter);
        tvRssi = findViewById(R.id.tvRssi);
        tvFreq = findViewById(R.id.tvFreq);
        tvSpeed = findViewById(R.id.tvSpeed);
        tvStatus = findViewById(R.id.tvStatus);
        tvRoamCount = findViewById(R.id.tvRoamCount);
        chart = findViewById(R.id.chart);
        lvTimeline = findViewById(R.id.lvTimeline);
        adapter = new TimelineAdapter(this, null);
        lvTimeline.setAdapter(adapter);

        uiHandler = new Handler(Looper.getMainLooper());
        uiPoll = new Runnable() {
            @Override public void run() { refresh(); uiHandler.postDelayed(this, 1000); }
        };
        uiHandler.post(uiPoll);

        requestPerms();
    }

    private void requestPerms() {
        String[] perms;
        if (Build.VERSION.SDK_INT >= 33) {
            perms = new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.POST_NOTIFICATIONS};
        } else if (Build.VERSION.SDK_INT >= 29) {
            perms = new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
        } else {
            perms = new String[]{Manifest.permission.ACCESS_COARSE_LOCATION};
        }
        boolean need = false;
        for (String p : perms) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need = true;
        }
        if (need) requestPermissions(perms, REQ_PERM);
        else startMonitor();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_PERM) {
            boolean ok = true;
            for (int g : grants) if (g != PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) startMonitor();
            else Toast.makeText(this, "需要定位权限才能读取 WiFi 信息", Toast.LENGTH_LONG).show();
        }
    }

    private void startMonitor() {
        Intent i = new Intent(this, WifiMonitorService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        bindService(i, conn, BIND_AUTO_CREATE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, new IntentFilter(WifiMonitorService.ACTION_UPDATE), Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, new IntentFilter(WifiMonitorService.ACTION_UPDATE));
        }
        tvStatus.setText("● 实时监控中 · 每秒采样");
    }

    private void refresh() {
        if (!bound || service == null) return;
        WifiSample s = service.getLatest();
        if (s != null) {
            String ssid = s.ssid;
            if (ssid != null && ssid.startsWith("\"") && ssid.endsWith("\"")) {
                ssid = ssid.substring(1, ssid.length() - 1);
            }
            tvSsid.setText(ssid);
            tvBssid.setText(s.bssid);
            tvRouter.setText(RouterMap.label(s.bssid));
            tvRssi.setText(s.rssi + " dBm");
            tvFreq.setText(s.frequency + " MHz");
            tvSpeed.setText(s.linkSpeed + " Mbps");
            chart.setSamples(service.getSamples());
        }
        int count = service.getRoamEvents().size();
        tvRoamCount.setText("切换次数: " + count);
        adapter = new TimelineAdapter(this, service.getRoamEvents());
        lvTimeline.setAdapter(adapter);
    }

    @Override protected void onDestroy() {
        if (bound) unbindService(conn);
        if (uiHandler != null && uiPoll != null) uiHandler.removeCallbacks(uiPoll);
        try { unregisterReceiver(receiver); } catch (Exception ignored) {}
        super.onDestroy();
    }
}
