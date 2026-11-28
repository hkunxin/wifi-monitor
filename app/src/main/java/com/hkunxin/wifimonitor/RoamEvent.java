package com.hkunxin.wifimonitor;

public class RoamEvent {
    public final long timestamp;
    public final String fromBssid;
    public final String toBssid;
    public final int rssi;
    public final long dwellMs;

    public RoamEvent(long ts, String from, String to, int rssi, long dwell) {
        this.timestamp = ts;
        this.fromBssid = from;
        this.toBssid = to;
        this.rssi = rssi;
        this.dwellMs = dwell;
    }
}
