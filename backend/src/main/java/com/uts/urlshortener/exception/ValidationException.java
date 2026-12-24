package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when URL, alias, or expiration input fails domain validation.
 */
public class ValidationException extends BaseApplicationException {

    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
