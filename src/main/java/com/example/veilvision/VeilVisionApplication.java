package com.example.veilvision;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.example.veilvision.config.FileStorageProperties;

@SpringBootApplication
@EnableConfigurationProperties(FileStorageProperties.class)
public class VeilVisionApplication {

    public static void main(String[] args) {
        SpringApplication.run(VeilVisionApplication.class, args);
    }
}