package ru.example.cloudstorage.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import ru.example.cloudstorage.dto.ErrorResponse;

import java.nio.file.FileAlreadyExistsException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException e) {
        log.warn("Unauthorized: {}", e.getMessage());
        return buildErrorResponse(e.getMessage(), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler({
            BadRequestException.class,
            IllegalArgumentException.class,
            FileAlreadyExistsException.class,
            EmptyFileException.class,
            InvalidFilenameException.class,
            InvalidFilePathException.class,
            EmptyNewNameException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(RuntimeException e) {
        log.warn("Bad request: {}", e.getMessage());
        return buildErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(FileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(FileNotFoundException e) {
        log.warn("Not found: {}", e.getMessage());
        return buildErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        log.warn("Method not allowed: {}", e.getMessage());
        return buildErrorResponse("Method not allowed", HttpStatus.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<ErrorResponse> handleInternal(Throwable t) {
        log.error("Internal server error", t);
        String safeMessage = "Internal server error";
        if (t != null && t.getMessage() != null) {
            safeMessage += ": " + t.getMessage();
        }
        return buildErrorResponse(safeMessage, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(String message, HttpStatus status) {
        ErrorResponse body = new ErrorResponse(message, status.value());
        return ResponseEntity.status(status).body(body);
    }
}