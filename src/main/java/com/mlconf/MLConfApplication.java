package com.mlconf;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MLConfApplication {

    public static void main(String[] args) {
        SpringApplication.run(MLConfApplication.class, args);
    }
}
