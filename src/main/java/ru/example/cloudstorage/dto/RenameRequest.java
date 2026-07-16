package ru.example.cloudstorage.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RenameRequest(@JsonProperty("name") String name) {
}