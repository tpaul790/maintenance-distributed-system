package com.maintenance.utility;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class UtilityServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UtilityServiceApplication.class, args);
    }
}
