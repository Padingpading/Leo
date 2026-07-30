package com.leo.admin.exception;

import lombok.Getter;

@Getter
public class AppException extends RuntimeException {
    private final int code;
    private final int statusCode;
    private final Object details;

    public AppException(String message, int code, int statusCode) {
        this(message, code, statusCode, null);
    }

    public AppException(String message, int code, int statusCode, Object details) {
        super(message);
        this.code = code;
        this.statusCode = statusCode;
        this.details = details;
    }
}
