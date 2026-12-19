package com.autotestflow.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;

import java.io.File;

/**
 * Workaround cho Windows: java.net.http.HttpClient (Selenium và RestClient của Spring đều dùng)
 * tạo Unix-domain socket trong %TEMP%. Khi %TEMP% là đường dẫn dạng 8.3 (vd. C:\Users\XUANSI~1\...)
 * JDK báo "Unable to establish loopback connection". Trỏ socket dir sang ./data/tmp để tránh lỗi.
 * <p>
 * Đăng ký là EnvironmentPostProcessor (META-INF/spring.factories) để chạy TRƯỚC khi tạo bean nào,
 * cho cả khi chạy app lẫn khi chạy @SpringBootTest.
 */
public class WindowsSocketFix implements EnvironmentPostProcessor {

    private static final String PROP = "jdk.net.unixdomain.tmpdir";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        apply();
    }

    public static synchronized void apply() {
        if (!System.getProperty("os.name", "").toLowerCase().startsWith("windows")) return;
        if (System.getProperty(PROP) != null) return;
        File dir = new File("data/tmp").getAbsoluteFile();
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        System.setProperty(PROP, dir.getPath());
    }
}
