package com.leo.admin.exception;

public class BadRequestException extends AppException {
    public BadRequestException(String message) {
        super(message, 40000, 400);
    }
}
