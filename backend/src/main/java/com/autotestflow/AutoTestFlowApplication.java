package com.autotestflow;

import com.autotestflow.config.WindowsSocketFix;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AutoTestFlowApplication {
    public static void main(String[] args) {
        WindowsSocketFix.apply();
        SpringApplication.run(AutoTestFlowApplication.class, args);
    }
}
