package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested domain resource does not exist.
 */
public class ResourceNotFoundException extends BaseApplicationException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
    }
}
