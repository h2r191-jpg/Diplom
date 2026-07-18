package ru.example.cloudstorage.service;

import ru.example.cloudstorage.config.AppProperties;
import ru.example.cloudstorage.exception.FileAlreadyExistsException;
import ru.example.cloudstorage.exception.FileNotFoundException;
import ru.example.cloudstorage.exception.EmptyNewNameException;
import ru.example.cloudstorage.model.FileEntity;
import ru.example.cloudstorage.model.UserEntity;
import ru.example.cloudstorage.repository.FileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты сервиса работы с файлами")
class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private AppProperties appProperties;

    @TempDir
    Path tempDir;

    private FileService fileService;
    private UserEntity testUser;
    private MultipartFile testFile;

    @BeforeEach
    void setUp() {
        when(appProperties.storagePath()).thenReturn(tempDir);
        fileService = new FileService(fileRepository, appProperties);

        testUser = UserEntity.builder()
                .id(1L)
                .login("user")
                .enabled(true)
                .build();

        testFile = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "Hello, World!".getBytes()
        );
    }

    @Test
    @DisplayName("Загрузка файла сохраняет его на диск и в БД")
    void uploadFile_shouldSaveToDiskAndDatabase() throws Exception {
        String filename = "test.txt";
        when(fileRepository.findByFilenameAndUser(filename, testUser))
                .thenReturn(Optional.empty());
        when(fileRepository.save(any(FileEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FileEntity savedEntity = fileService.upload(testUser, filename, testFile);

        assertThat(savedEntity.getFilename()).isEqualTo(filename);
        assertThat(savedEntity.getSize()).isEqualTo(testFile.getSize());

        Path userDir = tempDir.resolve("1");
        Path storedFile = userDir.resolve(filename);
        assertThat(Files.exists(storedFile)).isTrue();
        assertThat(Files.size(storedFile)).isEqualTo(testFile.getSize());

        verify(fileRepository).save(argThat(entity ->
                entity.getUser().equals(testUser) &&
                        entity.getFilename().equals(filename) &&
                        entity.getSize().equals(testFile.getSize())
        ));
    }

    @Test
    @DisplayName("Загрузка дубликата выбрасывает FileAlreadyExistsException")
    void uploadDuplicate_shouldThrowFileAlreadyExists() {
        String filename = "test.txt";
        when(fileRepository.findByFilenameAndUser(filename, testUser))
                .thenReturn(Optional.of(mock(FileEntity.class)));

        assertThatThrownBy(() -> fileService.upload(testUser, filename, testFile))
                .isInstanceOf(FileAlreadyExistsException.class)
                .hasMessage("File with this name already exists for the user");

        verify(fileRepository, never()).save(any());
    }

    @Test
    @DisplayName("Список файлов с limit возвращает ограниченное количество")
    void listWithLimit_shouldReturnLimitedFiles() {
        FileEntity e1 = FileEntity.builder().filename("a.txt").size(1L).build();
        FileEntity e2 = FileEntity.builder().filename("b.txt").size(2L).build();
        FileEntity e3 = FileEntity.builder().filename("c.txt").size(3L).build();
        List<FileEntity> all = List.of(e1, e2, e3);

        when(fileRepository.findAllByUserOrderByUploadedAtDesc(testUser)).thenReturn(all);

        List<FileEntity> response = fileService.list(testUser, 2);
        assertThat(response).hasSize(2);
        assertThat(response.get(0).getFilename()).isEqualTo("a.txt");
        assertThat(response.get(1).getFilename()).isEqualTo("b.txt");

        List<FileEntity> allResponse = fileService.list(testUser, null);
        assertThat(allResponse).hasSize(3);
    }

    @Test
    @DisplayName("Скачивание файла возвращает Resource")
    void downloadFile_shouldReturnResource() throws Exception {
        String filename = "test.txt";
        Path userDir = tempDir.resolve("1");
        Files.createDirectories(userDir);
        Path filePath = userDir.resolve(filename);
        Files.write(filePath, "content".getBytes());

        FileEntity entity = FileEntity.builder()
                .storagePath(filePath.toString())
                .build();
        when(fileRepository.findByFilenameAndUser(filename, testUser))
                .thenReturn(Optional.of(entity));

        Resource resource = fileService.download(testUser, filename);
        assertThat(resource).isNotNull();
        assertThat(resource.getFilename()).isEqualTo(filename);
        assertThat(resource.contentLength()).isEqualTo(7);
    }

    @Test
    @DisplayName("Скачивание несуществующего файла выбрасывает FileNotFoundException")
    void downloadNotFound_shouldThrowNotFound() {
        String filename = "nonexistent.txt";
        when(fileRepository.findByFilenameAndUser(filename, testUser))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> fileService.download(testUser, filename))
                .isInstanceOf(FileNotFoundException.class)
                .hasMessage("File not found");
    }

    @Test
    @DisplayName("Переименование файла обновляет имя и путь")
    void renameFile_shouldUpdateNameAndPath() throws Exception {
        String oldName = "old.txt";
        String newName = "new.txt";
        Path userDir = tempDir.resolve("1");
        Files.createDirectories(userDir);
        Path oldPath = userDir.resolve(oldName);
        Files.write(oldPath, "content".getBytes());

        FileEntity entity = FileEntity.builder()
                .filename(oldName)
                .storagePath(oldPath.toString())
                .build();
        when(fileRepository.findByFilenameAndUser(oldName, testUser))
                .thenReturn(Optional.of(entity));
        when(fileRepository.findByFilenameAndUser(newName, testUser))
                .thenReturn(Optional.empty());

        fileService.rename(testUser, oldName, newName);

        assertThat(entity.getFilename()).isEqualTo(newName);
        assertThat(Path.of(entity.getStoragePath()).getFileName().toString()).isEqualTo(newName);
        assertThat(Files.exists(oldPath)).isFalse();
        assertThat(Files.exists(oldPath.resolveSibling(newName))).isTrue();

        verify(fileRepository).save(entity);
    }

    @Test
    @DisplayName("Переименование с уже существующим именем выбрасывает FileAlreadyExistsException")
    void renameToExisting_shouldThrowFileAlreadyExists() {
        String oldName = "old.txt";
        String newName = "existing.txt";
        FileEntity entity = mock(FileEntity.class);
        when(fileRepository.findByFilenameAndUser(oldName, testUser))
                .thenReturn(Optional.of(entity));
        when(fileRepository.findByFilenameAndUser(newName, testUser))
                .thenReturn(Optional.of(mock(FileEntity.class)));

        assertThatThrownBy(() -> fileService.rename(testUser, oldName, newName))
                .isInstanceOf(FileAlreadyExistsException.class)
                .hasMessage("File with new name already exists");

        verify(fileRepository, never()).save(any());
    }

    @Test
    @DisplayName("Переименование с пустым новым именем выбрасывает EmptyNewNameException")
    void renameToEmptyName_shouldThrowEmptyNewName() {
        String oldName = "old.txt";
        String newName = "";
        FileEntity entity = mock(FileEntity.class);
        when(fileRepository.findByFilenameAndUser(oldName, testUser))
                .thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> fileService.rename(testUser, oldName, newName))
                .isInstanceOf(EmptyNewNameException.class)
                .hasMessage("New name cannot be empty");

        verify(fileRepository, never()).save(any());
    }

    @Test
    @DisplayName("Удаление файла удаляет с диска и из БД")
    void deleteFile_shouldDeleteFromDiskAndDB() throws Exception {
        String filename = "delete.txt";
        Path userDir = tempDir.resolve("1");
        Files.createDirectories(userDir);
        Path filePath = userDir.resolve(filename);
        Files.write(filePath, "content".getBytes());

        FileEntity entity = FileEntity.builder()
                .storagePath(filePath.toString())
                .build();
        when(fileRepository.findByFilenameAndUser(filename, testUser))
                .thenReturn(Optional.of(entity));

        fileService.delete(testUser, filename);

        assertThat(Files.exists(filePath)).isFalse();
        verify(fileRepository).delete(entity);
    }
}