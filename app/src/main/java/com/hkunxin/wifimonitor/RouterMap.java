package com.hkunxin.wifimonitor;

import java.util.HashMap;
import java.util.Map;

public class RouterMap {
    private static final Map<String, String> KNOWN = new HashMap<>();
    static {
        KNOWN.put("dc:d8:7c:07:cb:3d", "主路由 5G");
        KNOWN.put("08:9b:4b:c1:26:9d", "二级路由 5G (cr660x)");
        KNOWN.put("68:77:da:0c:8d:a8", "2.4G AP");
    }

    public static String label(String bssid) {
        if (bssid == null) return "未连接";
        String label = KNOWN.get(bssid.toLowerCase());
        return label != null ? label : bssid;
    }

    public static boolean isMain(String bssid) {
        return "dc:d8:7c:07:cb:3d".equalsIgnoreCase(bssid);
    }

    public static boolean isSecondary(String bssid) {
        return "08:9b:4b:c1:26:9d".equalsIgnoreCase(bssid);
    }
}
