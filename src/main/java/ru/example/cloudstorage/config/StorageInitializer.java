package ru.example.cloudstorage.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class StorageInitializer {

    private static final Logger log = LoggerFactory.getLogger(StorageInitializer.class);
    private final Path storagePath;

    public StorageInitializer(AppProperties properties) {
        this.storagePath = properties.storagePath();
    }

    @PostConstruct
    public void init() throws IOException {
        log.info("Initializing storage at path: {}", storagePath);
        if (!Files.exists(storagePath)) {
            Files.createDirectories(storagePath);
            log.info("Storage directory created: {}", storagePath);
        } else {
            log.info("Storage directory already exists: {}", storagePath);
        }
    }
}