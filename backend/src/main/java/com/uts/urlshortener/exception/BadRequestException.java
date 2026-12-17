package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a client request fails domain or format validation.
 */
public class BadRequestException extends BaseApplicationException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }
}
