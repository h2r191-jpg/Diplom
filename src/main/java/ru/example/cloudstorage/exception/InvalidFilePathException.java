package ru.example.cloudstorage.exception;

public class InvalidFilePathException extends RuntimeException {
    public InvalidFilePathException(String message) {
        super(message);
    }
}