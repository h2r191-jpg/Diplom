package ru.example.cloudstorage.controller;

import ru.example.cloudstorage.dto.FileListResponse;
import ru.example.cloudstorage.dto.UploadResponse;
import ru.example.cloudstorage.dto.RenameRequest;
import ru.example.cloudstorage.model.UserEntity;
import ru.example.cloudstorage.service.FileService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    private UserEntity getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user found in context");
        }
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof UserEntity)) {
            throw new IllegalStateException("Invalid principal type");
        }
        return (UserEntity) principal;
    }

    @GetMapping("/list")
    public ResponseEntity<FileListResponse> list(
            @RequestParam(value = "limit", required = false) Integer limit) {

        UserEntity user = getCurrentUser(); // Извлекаем из SecurityContext
        return ResponseEntity.ok(fileService.list(user, limit));
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadResponse> upload(
            @RequestParam("filename") String filename,
            @RequestParam("file") MultipartFile file) throws Exception {

        UserEntity user = getCurrentUser();
        return ResponseEntity.ok(fileService.upload(user, filename, file));
    }

    @GetMapping("/file")
    public ResponseEntity<Resource> download(
            @RequestParam("filename") String filename) throws Exception {

        UserEntity user = getCurrentUser();
        Resource resource = fileService.download(user, filename);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(resource);
    }

    @PutMapping("/file")
    public ResponseEntity<Void> rename(
            @RequestParam("filename") String oldName,
            @RequestBody RenameRequest renameRequest) throws Exception {

        UserEntity user = getCurrentUser();
        fileService.rename(user, oldName, renameRequest.name());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> delete(
            @RequestParam("filename") String filename) throws Exception {

        UserEntity user = getCurrentUser();
        fileService.delete(user, filename);
        return ResponseEntity.ok().build();
    }
}