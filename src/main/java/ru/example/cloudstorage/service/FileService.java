package ru.example.cloudstorage.service;

import ru.example.cloudstorage.config.AppProperties;
import ru.example.cloudstorage.dto.FileListResponse;
import ru.example.cloudstorage.dto.UploadResponse;
import ru.example.cloudstorage.exception.BadRequestException;
import ru.example.cloudstorage.exception.FileNotFoundException;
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

    private final FileRepository fileRepository;
    private final Path storagePath;

    public FileService(FileRepository fileRepository, AppProperties properties) {
        this.fileRepository = fileRepository;
        this.storagePath = properties.storagePath();
    }

    public FileListResponse list(UserEntity user, Integer limit) {
        List<FileEntity> fileEntities = fileRepository.findAllByUserOrderByUploadedAtDesc(user);

        if (limit != null && limit > 0) {
            fileEntities = fileEntities.stream().limit(limit).toList();
        }

        List<FileListResponse.FileInfo> files = fileEntities.stream()
                .map(f -> new FileListResponse.FileInfo(f.getFilename(), f.getSize()))
                .toList();
        return new FileListResponse(files);
    }

    @Transactional
    public UploadResponse upload(UserEntity user, String filename, MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }

        Path safeFilename = Objects.requireNonNull(Paths.get(filename).getFileName());
        if (!safeFilename.toString().equals(filename)) {
            throw new BadRequestException("Invalid filename");
        }

        if (fileRepository.findByFilenameAndUser(filename, user).isPresent()) {
            throw new BadRequestException("File with this name already exists for the user");
        }

        Path userDir = storagePath.resolve(String.valueOf(user.getId()));
        Files.createDirectories(userDir);

        Path target = userDir.resolve(safeFilename.toString()).normalize();
        if (!target.startsWith(userDir)) {
            throw new BadRequestException("Invalid file path");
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
        return new UploadResponse(filename, file.getSize());
    }

    public Resource download(UserEntity user, String filename) throws IOException {
        FileEntity fileEntity = fileRepository.findByFilenameAndUser(filename, user)
                .orElseThrow(() -> new FileNotFoundException("File not found"));

        Path filePath = Paths.get(fileEntity.getStoragePath());
        if (!Files.exists(filePath)) {
            throw new FileNotFoundException("File not found on disk");
        }

        return new FileSystemResource(filePath.toFile());
    }

    @Transactional
    public void rename(UserEntity user, String oldName, String newName) throws IOException {
        if (newName == null || newName.isBlank()) {
            throw new BadRequestException("New name cannot be empty");
        }

        FileEntity fileEntity = fileRepository.findByFilenameAndUser(oldName, user)
                .orElseThrow(() -> new FileNotFoundException("File not found"));

        if (fileRepository.findByFilenameAndUser(newName, user).isPresent()) {
            throw new BadRequestException("File with new name already exists");
        }

        Path oldPath = Paths.get(fileEntity.getStoragePath());
        Path newPath = oldPath.resolveSibling(newName);

        if (Files.exists(oldPath)) {
            Files.move(oldPath, newPath, StandardCopyOption.REPLACE_EXISTING);
        }

        fileEntity.setFilename(newName);
        fileEntity.setStoragePath(newPath.toString());
        fileRepository.save(fileEntity);
    }

    @Transactional
    public void delete(UserEntity user, String filename) throws IOException {
        FileEntity fileEntity = fileRepository.findByFilenameAndUser(filename, user)
                .orElseThrow(() -> new FileNotFoundException("File not found"));

        Path filePath = Paths.get(fileEntity.getStoragePath());
        if (Files.exists(filePath)) {
            Files.delete(filePath);
        }
        fileRepository.delete(fileEntity);
    }
}
