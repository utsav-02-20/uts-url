package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an authenticated user attempts to access or modify a resource they do not own.
 */
public class ForbiddenException extends BaseApplicationException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }
}
