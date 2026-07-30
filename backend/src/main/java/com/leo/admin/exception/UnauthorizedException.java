package com.leo.admin.exception;

public class UnauthorizedException extends AppException {
    public UnauthorizedException(String message) {
        super(message, 40100, 401);
    }
}
