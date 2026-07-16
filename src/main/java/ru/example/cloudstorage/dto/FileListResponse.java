package ru.example.cloudstorage.dto;

import java.util.List;

public record FileListResponse(List<FileInfo> files) {
    public record FileInfo(String filename, Long size) {
    }
}