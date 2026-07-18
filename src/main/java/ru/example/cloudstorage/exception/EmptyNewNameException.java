package ru.example.cloudstorage.exception;

public class EmptyNewNameException extends RuntimeException {
    public EmptyNewNameException(String message) {
        super(message);
    }
}