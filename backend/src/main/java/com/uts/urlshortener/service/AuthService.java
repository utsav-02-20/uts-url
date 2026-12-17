package com.uts.urlshortener.service;

import com.uts.urlshortener.dto.auth.AuthResponse;
import com.uts.urlshortener.dto.auth.LoginRequest;
import com.uts.urlshortener.dto.auth.RefreshTokenRequest;
import com.uts.urlshortener.dto.auth.RegisterRequest;
import com.uts.urlshortener.entity.RefreshToken;
import com.uts.urlshortener.entity.User;
import com.uts.urlshortener.exception.ForbiddenException;
import com.uts.urlshortener.exception.UnauthorizedException;
import com.uts.urlshortener.mapper.UserMapper;
import com.uts.urlshortener.repository.RefreshTokenRepository;
import com.uts.urlshortener.repository.UserRepository;
import com.uts.urlshortener.security.JwtProperties;
import com.uts.urlshortener.security.JwtService;
import com.uts.urlshortener.util.TokenHashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

/**
 * Coordinates registration, credential authentication, JWT issuance,
 * refresh-token rotation, and token revocation.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TOKEN_TYPE_BEARER = "Bearer";

    private final UserService userService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final UserMapper userMapper;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        User user = userService.registerUser(request);
        return issueTokenPair(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Invalid email or password");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return issueTokenPair(user);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(RefreshTokenRequest request) {
        Instant now = Instant.now();
        String tokenHash = TokenHashUtil.sha256Hex(request.refreshToken().trim());

        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        User user = existing.getUser();
        if (!user.isEnabled()) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new UnauthorizedException("User account is disabled");
        }

        if (existing.isRevoked()) {
            // Reuse of an already-rotated or revoked refresh token revokes the user's active session family.
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (existing.isExpiredAt(now)) {
            existing.setRevoked(true);
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired");
        }

        String nextRawToken = TokenHashUtil.generateOpaqueToken();
        String nextTokenHash = TokenHashUtil.sha256Hex(nextRawToken);

        existing.setRevoked(true);
        existing.setRevokedAt(now);
        existing.setReplacedByTokenHash(nextTokenHash);
        refreshTokenRepository.save(existing);

        saveRefreshToken(user, nextTokenHash, now);
        String accessToken = jwtService.generateAccessToken(user);

        return new AuthResponse(
                TOKEN_TYPE_BEARER,
                accessToken,
                jwtService.getAccessTokenExpirationSeconds(),
                nextRawToken,
                userMapper.toResponse(user)
        );
    }

    @Transactional
    public void logout(RefreshTokenRequest request, Long currentUserId) {
        String tokenHash = TokenHashUtil.sha256Hex(request.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (!existing.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("You do not have permission to revoke this refresh token");
        }

        if (!existing.isRevoked()) {
            existing.setRevoked(true);
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
        }
    }

    private AuthResponse issueTokenPair(User user) {
        Instant now = Instant.now();
        String rawRefreshToken = TokenHashUtil.generateOpaqueToken();
        String refreshTokenHash = TokenHashUtil.sha256Hex(rawRefreshToken);

        saveRefreshToken(user, refreshTokenHash, now);
        String accessToken = jwtService.generateAccessToken(user);

        return new AuthResponse(
                TOKEN_TYPE_BEARER,
                accessToken,
                jwtService.getAccessTokenExpirationSeconds(),
                rawRefreshToken,
                userMapper.toResponse(user)
        );
    }

    private void saveRefreshToken(User user, String tokenHash, Instant now) {
        RefreshToken refreshToken = RefreshToken.builder()
                .tokenHash(tokenHash)
                .user(user)
                .expiresAt(now.plus(jwtProperties.getRefreshTokenExpiration()))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);
    }
}
