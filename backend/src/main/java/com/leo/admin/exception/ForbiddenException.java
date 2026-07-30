package com.leo.admin.exception;

public class ForbiddenException extends AppException {
    public ForbiddenException(String message) {
        super(message, 40300, 403);
    }
}
