package ru.example.cloudstorage.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ErrorResponse(
        String message,
        @JsonProperty("id") int statusCode
) {
}