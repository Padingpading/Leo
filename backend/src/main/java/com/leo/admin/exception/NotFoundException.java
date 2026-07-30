package com.leo.admin.exception;

public class NotFoundException extends AppException {
    public NotFoundException(String message) {
        super(message, 40400, 404);
    }
}
