package ru.example.cloudstorage.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import ru.example.cloudstorage.model.FileEntity;
import ru.example.cloudstorage.model.UserEntity;

import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaRepository<FileEntity, Long> {

    @EntityGraph(attributePaths = {"user"})
    List<FileEntity> findAllByUserOrderByUploadedAtDesc(UserEntity user);
    Optional<FileEntity> findByFilenameAndUser(@Param("filename") String filename, @Param("user") UserEntity user);
}