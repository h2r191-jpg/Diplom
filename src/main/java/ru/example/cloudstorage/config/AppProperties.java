package ru.example.cloudstorage.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.nio.file.Path;

@Component
@ConfigurationProperties(prefix = "app")
public record AppProperties(Path storagePath, CorsProperties cors) {

    public record CorsProperties(String allowedOrigins) {
    }
}
