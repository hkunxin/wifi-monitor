package com.hkunxin.wifimonitor;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TimelineAdapter extends BaseAdapter {
    private Context ctx;
    private List<RoamEvent> events;
    private SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    public TimelineAdapter(Context c, List<RoamEvent> e) { ctx = c; events = e; }

    @Override public int getCount() { return events == null ? 0 : events.size(); }
    @Override public Object getItem(int p) { return events.get(p); }
    @Override public long getItemId(int p) { return p; }

    @Override
    public View getView(int pos, View cv, ViewGroup parent) {
        if (cv == null) cv = LayoutInflater.from(ctx).inflate(android.R.layout.simple_list_item_2, parent, false);
        TextView t1 = cv.findViewById(android.R.id.text1);
        TextView t2 = cv.findViewById(android.R.id.text2);
        RoamEvent e = events.get(pos);
        String from = RouterMap.label(e.fromBssid);
        String to = RouterMap.label(e.toBssid);
        t1.setText(sdf.format(new Date(e.timestamp)) + "  " + from + " → " + to);
        t2.setText("停留 " + (e.dwellMs / 1000) + "s · 信号 " + e.rssi + " dBm");
        t1.setTextColor(Color.WHITE);
        t2.setTextColor(Color.parseColor("#AAAAAA"));
        return cv;
    }
}
