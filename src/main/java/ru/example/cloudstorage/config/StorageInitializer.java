package ru.example.cloudstorage.config;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class StorageInitializer {

    private final Path storagePath;

    public StorageInitializer(AppProperties properties) {
        this.storagePath = properties.storagePath();
    }

    @PostConstruct
    public void init() throws IOException {
        if (!Files.exists(storagePath)) {
            Files.createDirectories(storagePath);
        }
    }
}
