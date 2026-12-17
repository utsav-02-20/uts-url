package com.uts.urlshortener.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a short URL is expired or deactivated and can no longer redirect.
 */
public class LinkGoneException extends BaseApplicationException {

    public LinkGoneException(String message) {
        super(HttpStatus.GONE, "LINK_GONE", message);
    }
}
