package ru.example.cloudstorage.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

import java.util.List;

@RestController
public class FileController {

    private static final Logger log = LoggerFactory.getLogger(FileController.class);
    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    private UserEntity getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            log.warn("No authenticated user found in context");
            throw new IllegalStateException("No authenticated user found in context");
        }
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof UserEntity)) {
            log.warn("Invalid principal type: {}", principal != null ? principal.getClass() : "null");
            throw new IllegalStateException("Invalid principal type");
        }
        return (UserEntity) principal;
    }

    @GetMapping("/list")
    public ResponseEntity<FileListResponse> list(
            @RequestParam(value = "limit", required = false) Integer limit) {
        log.info("Listing files for user, limit={}", limit);
        UserEntity user = getCurrentUser();
        List<ru.example.cloudstorage.model.FileEntity> fileEntities = fileService.list(user, limit);
        List<FileListResponse.FileInfo> files = fileEntities.stream()
                .map(f -> new FileListResponse.FileInfo(f.getFilename(), f.getSize()))
                .toList();
        log.info("Returning {} files", files.size());
        return ResponseEntity.ok(new FileListResponse(files));
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadResponse> upload(
            @RequestParam("filename") String filename,
            @RequestParam("file") MultipartFile file) throws Exception {
        log.info("Upload request for file: {}, size: {}", filename, file.getSize());
        UserEntity user = getCurrentUser();
        ru.example.cloudstorage.model.FileEntity savedEntity = fileService.upload(user, filename, file);
        log.info("File uploaded successfully: {}", savedEntity.getFilename());
        return ResponseEntity.ok(new UploadResponse(savedEntity.getFilename(), savedEntity.getSize()));
    }

    @GetMapping("/file")
    public ResponseEntity<Resource> download(
            @RequestParam("filename") String filename) throws Exception {
        log.info("Download request for file: {}", filename);
        UserEntity user = getCurrentUser();
        Resource resource = fileService.download(user, filename);
        log.debug("File found, preparing download");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(resource);
    }

    @PutMapping("/file")
    public ResponseEntity<Void> rename(
            @RequestParam("filename") String oldName,
            @RequestBody RenameRequest renameRequest) throws Exception {
        log.info("Rename request: {} -> {}", oldName, renameRequest.name());
        UserEntity user = getCurrentUser();
        fileService.rename(user, oldName, renameRequest.name());
        log.info("File renamed successfully");
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/file")
    public ResponseEntity<Void> delete(
            @RequestParam("filename") String filename) throws Exception {
        log.info("Delete request for file: {}", filename);
        UserEntity user = getCurrentUser();
        fileService.delete(user, filename);
        log.info("File deleted successfully");
        return ResponseEntity.ok().build();
    }
}