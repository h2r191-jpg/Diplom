package ru.example.cloudstorage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CloudStorageApplication {

    private static final Logger log = LoggerFactory.getLogger(CloudStorageApplication.class);

    static void main(String[] args) {
        log.info("Starting CloudStorageApplication");
        SpringApplication.run(CloudStorageApplication.class, args);
        log.info("CloudStorageApplication started");
    }
}