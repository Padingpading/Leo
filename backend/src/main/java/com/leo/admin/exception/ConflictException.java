package com.leo.admin.exception;

public class ConflictException extends AppException {
    public ConflictException(String message) {
        super(message, 40900, 409);
    }
}
