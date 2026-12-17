package com.uts.urlshortener.mapper;

import com.uts.urlshortener.dto.auth.UserResponse;
import com.uts.urlshortener.entity.User;
import org.springframework.stereotype.Component;

/**
 * Maps {@link User} entities to API response DTOs.
 */
@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
