package com.uts.urlshortener.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base runtime exception carrying an HTTP status and machine-readable error code.
 */
@Getter
public abstract class BaseApplicationException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    protected BaseApplicationException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
