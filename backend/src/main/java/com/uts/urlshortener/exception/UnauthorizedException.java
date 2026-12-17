package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when authentication credentials are missing, invalid, or expired.
 */
public class UnauthorizedException extends BaseApplicationException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }
}
