package com.uts.urlshortener.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;

/**
 * Structured error payload returned inside {@link ApiResponse} on failures.
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ApiError {

    private final String code;
    private final String message;
    private final Map<String, String> fieldErrors;
}
