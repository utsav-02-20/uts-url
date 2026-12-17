package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when attempting to create a resource with an already-used unique key or alias.
 */
public class DuplicateResourceException extends BaseApplicationException {

    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", message);
    }
}
