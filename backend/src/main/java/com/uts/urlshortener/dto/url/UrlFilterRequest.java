package com.uts.urlshortener.dto.url;

/**
 * Query parameters for filtering, searching, sorting, and paginating a user's URLs.
 */
public record UrlFilterRequest(
        String search,
        Boolean active,
        Integer page,
        Integer size,
        String sortBy,
        String sortDir
) {
}
