package com.yumorus.wbh.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Loi nghiep vu kem HTTP status, duoc GlobalExceptionHandler chuyen thanh ApiResponse. */
@Getter
public class AppException extends RuntimeException {

    private final HttpStatus status;

    public AppException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
