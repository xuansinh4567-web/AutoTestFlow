package com.autotestflow.config;

import java.io.File;

/**
 * Workaround cho Windows: java.net.http.HttpClient (Selenium dùng để nói chuyện với chromedriver)
 * tạo Unix-domain socket trong %TEMP%. Khi %TEMP% là đường dẫn dạng 8.3 (vd. C:\Users\XUANSI~1\...)
 * JDK báo "Unable to establish loopback connection". Trỏ socket dir sang ./data/tmp để tránh lỗi.
 */
public final class WindowsSocketFix {

    private static final String PROP = "jdk.net.unixdomain.tmpdir";

    private WindowsSocketFix() {}

    public static synchronized void apply() {
        if (!System.getProperty("os.name", "").toLowerCase().startsWith("windows")) return;
        if (System.getProperty(PROP) != null) return;
        File dir = new File("data/tmp").getAbsoluteFile();
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        System.setProperty(PROP, dir.getPath());
    }
}
