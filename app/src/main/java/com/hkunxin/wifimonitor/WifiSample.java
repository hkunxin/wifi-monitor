package com.hkunxin.wifimonitor;

public class WifiSample {
    public final long timestamp;
    public final String ssid;
    public final String bssid;
    public final int rssi;
    public final int frequency;
    public final int linkSpeed;

    public WifiSample(long ts, String ssid, String bssid, int rssi, int freq, int linkSpeed) {
        this.timestamp = ts;
        this.ssid = ssid;
        this.bssid = bssid;
        this.rssi = rssi;
        this.frequency = freq;
        this.linkSpeed = linkSpeed;
    }
}
