package ru.example.cloudstorage.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.example.cloudstorage.config.AppProperties;
import ru.example.cloudstorage.exception.EmptyFileException;
import ru.example.cloudstorage.exception.FileAlreadyExistsException;
import ru.example.cloudstorage.exception.FileNotFoundException;
import ru.example.cloudstorage.exception.InvalidFilenameException;
import ru.example.cloudstorage.exception.InvalidFilePathException;
import ru.example.cloudstorage.exception.EmptyNewNameException;
import ru.example.cloudstorage.model.FileEntity;
import ru.example.cloudstorage.model.UserEntity;
import ru.example.cloudstorage.repository.FileRepository;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class FileService {

    private static final Logger log = LoggerFactory.getLogger(FileService.class);
    private final FileRepository fileRepository;
    private final Path storagePath;

    public FileService(FileRepository fileRepository, AppProperties properties) {
        this.fileRepository = fileRepository;
        this.storagePath = properties.storagePath();
        log.info("FileService initialized with storagePath={}", storagePath);
    }

    public List<FileEntity> list(UserEntity user, Integer limit) {
        log.debug("Listing files for user={}, limit={}", user.getId(), limit);
        List<FileEntity> fileEntities = fileRepository.findAllByUserOrderByUploadedAtDesc(user);

        if (limit != null && limit > 0) {
            log.debug("Limiting results to {}", limit);
            fileEntities = fileEntities.stream().limit(limit).toList();
        }

        log.debug("Returning {} files for user={}", fileEntities.size(), user.getId());
        return fileEntities;
    }

    @Transactional
    public FileEntity upload(UserEntity user, String filename, MultipartFile file) throws IOException {
        log.info("Uploading file: {} for user={}", filename, user.getId());

        if (file.isEmpty()) {
            log.warn("Upload failed: file is empty");
            throw new EmptyFileException("File is empty");
        }

        Path safeFilename = Objects.requireNonNull(Paths.get(filename).getFileName());
        if (!safeFilename.toString().equals(filename)) {
            log.warn("Upload failed: invalid filename {}", filename);
            throw new InvalidFilenameException("Invalid filename");
        }

        if (fileRepository.findByFilenameAndUser(filename, user).isPresent()) {
            log.warn("Upload failed: file {} already exists for user={}", filename, user.getId());
            throw new FileAlreadyExistsException("File with this name already exists for the user");
        }

        Path userDir = storagePath.resolve(String.valueOf(user.getId()));
        Files.createDirectories(userDir);

        Path target = userDir.resolve(safeFilename.toString()).normalize();
        if (!target.startsWith(userDir)) {
            log.warn("Upload failed: invalid file path {}", filename);
            throw new InvalidFilePathException("Invalid file path");
        }

        try (InputStream is = file.getInputStream()) {
            Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
        }

        FileEntity fileEntity = FileEntity.builder()
                .user(user)
                .filename(filename)
                .storagePath(target.toString())
                .size(file.getSize())
                .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                .uploadedAt(LocalDateTime.now())
                .build();

        fileRepository.save(fileEntity);
        log.info("File uploaded successfully: {} (size={})", filename, file.getSize());
        return fileEntity;
    }

    public Resource download(UserEntity user, String filename) throws IOException {
        log.info("Downloading file: {} for user={}", filename, user.getId());

        FileEntity fileEntity = fileRepository.findByFilenameAndUser(filename, user)
                .orElseThrow(() -> {
                    log.warn("File not found: {} for user={}", filename, user.getId());
                    return new FileNotFoundException("File not found");
                });

        Path filePath = Paths.get(fileEntity.getStoragePath());
        if (!Files.exists(filePath)) {
            log.warn("File not found on disk: {}", filePath);
            throw new FileNotFoundException("File not found on disk");
        }

        log.debug("File found on disk: {}", filePath);
        return new FileSystemResource(filePath.toFile());
    }

    @Transactional
    public void rename(UserEntity user, String oldName, String newName) throws IOException {
        log.info("Renaming file: {} -> {} for user={}", oldName, newName, user.getId());

        if (newName == null || newName.isBlank()) {
            log.warn("Rename failed: new name is empty");
            throw new EmptyNewNameException("New name cannot be empty");
        }

        FileEntity fileEntity = fileRepository.findByFilenameAndUser(oldName, user)
                .orElseThrow(() -> {
                    log.warn("Rename failed: file {} not found for user={}", oldName, user.getId());
                    return new FileNotFoundException("File not found");
                });

        if (fileRepository.findByFilenameAndUser(newName, user).isPresent()) {
            log.warn("Rename failed: file {} already exists for user={}", newName, user.getId());
            throw new FileAlreadyExistsException("File with new name already exists");
        }

        Path oldPath = Paths.get(fileEntity.getStoragePath());
        Path newPath = oldPath.resolveSibling(newName);

        if (Files.exists(oldPath)) {
            Files.move(oldPath, newPath, StandardCopyOption.REPLACE_EXISTING);
        }

        fileEntity.setFilename(newName);
        fileEntity.setStoragePath(newPath.toString());
        fileRepository.save(fileEntity);
        log.info("File renamed successfully: {} -> {}", oldName, newName);
    }

    @Transactional
    public void delete(UserEntity user, String filename) throws IOException {
        log.info("Deleting file: {} for user={}", filename, user.getId());

        FileEntity fileEntity = fileRepository.findByFilenameAndUser(filename, user)
                .orElseThrow(() -> {
                    log.warn("Delete failed: file {} not found for user={}", filename, user.getId());
                    return new FileNotFoundException("File not found");
                });

        Path filePath = Paths.get(fileEntity.getStoragePath());
        if (Files.exists(filePath)) {
            Files.delete(filePath);
            log.debug("File deleted from disk: {}", filePath);
        }

        fileRepository.delete(fileEntity);
        log.info("File deleted successfully: {}", filename);
    }
}