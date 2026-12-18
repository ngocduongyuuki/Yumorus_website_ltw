package com.yumorus.wbh.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Dinh dang JSON chuan cho moi phan hoi REST API (ke ca loi 401/403).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        int status,
        String message,
        T data,
        String path,
        LocalDateTime timestamp) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, 200, message, data, null, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> ok(String message) {
        return ok(message, null);
    }

    public static <T> ApiResponse<T> error(int status, String message, String path) {
        return new ApiResponse<>(false, status, message, null, path, LocalDateTime.now());
    }

    public static <T> ApiResponse<T> error(int status, String message, T data, String path) {
        return new ApiResponse<>(false, status, message, data, path, LocalDateTime.now());
    }
}
