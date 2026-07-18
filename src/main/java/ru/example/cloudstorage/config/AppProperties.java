package ru.example.cloudstorage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@ConfigurationProperties(prefix = "app")
public record AppProperties(Path storagePath, CorsProperties cors) {

    private static final Logger log = LoggerFactory.getLogger(AppProperties.class);

    public AppProperties(Path storagePath, CorsProperties cors) {
        this.storagePath = storagePath;
        this.cors = cors;
        log.info("AppProperties initialized with storagePath={}", storagePath);
    }

    public record CorsProperties(String allowedOrigins) {
    }
}