package com.example.app.web;

import java.time.Instant;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.app.user.UserNotFoundException;
import com.example.domain.shared.DomainException;
import com.example.domain.user.DuplicateEmailException;
import com.example.domain.user.InvalidUserIdException;

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<ErrorResponse> notFound(UserNotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e);
    }

    @ExceptionHandler(DuplicateEmailException.class)
    ResponseEntity<ErrorResponse> conflict(DuplicateEmailException e) {
        return build(HttpStatus.CONFLICT, e);
    }

    @ExceptionHandler(InvalidUserIdException.class)
    ResponseEntity<ErrorResponse> invalidUserId(InvalidUserIdException e) {
        return build(HttpStatus.BAD_REQUEST, e);
    }

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ErrorResponse> domain(DomainException e) {
        return build(HttpStatus.BAD_REQUEST, e);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                new ErrorResponse(Instant.now().toString(), "VALIDATION_FAILED", message)
        );
    }

    private static ResponseEntity<ErrorResponse> build(HttpStatus status, DomainException e) {
        return ResponseEntity.status(status).body(
                new ErrorResponse(Instant.now().toString(), e.code(), e.getMessage())
        );
    }

    record ErrorResponse(String timestamp, String code, String message) {}
}
