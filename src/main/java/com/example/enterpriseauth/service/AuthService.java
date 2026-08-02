package com.example.enterpriseauth.service;

import com.example.enterpriseauth.dto.AuthResponse;
import com.example.enterpriseauth.dto.LoginRequest;
import com.example.enterpriseauth.dto.RegisterRequest;
import com.example.enterpriseauth.dto.TokenRefreshRequest;
import com.example.enterpriseauth.entity.RefreshToken;
import com.example.enterpriseauth.entity.User;
import com.example.enterpriseauth.repository.RefreshTokenRepository;
import com.example.enterpriseauth.repository.UserRepository;
import com.example.enterpriseauth.security.TokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;

    private final long REFRESH_TOKEN_EXPIRATION_DAYS = 7;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       TokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered.");
        }

        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User newUser = new User(
                request.getEmail(),
                encodedPassword,
                User.Role.ROLE_USER,
                User.UserStatus.ACTIVE
        );

        userRepository.save(newUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }

        if (user.getStatus() != User.UserStatus.ACTIVE) {
            throw new IllegalStateException("User account is not active.");
        }

        String accessToken = tokenProvider.generateAccessToken(
                user.getId().toString(),
                user.getEmail(),
                user.getRole().name()
        );

        String rawRefreshToken = createRefreshToken(user, null);

        return new AuthResponse(accessToken, rawRefreshToken);
    }

    @Transactional(noRollbackFor = SecurityException.class)
    public AuthResponse refreshTokens(TokenRefreshRequest request) {
        String tokenHash = tokenProvider.hashToken(request.getRefreshToken());

        RefreshToken token = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token."));

        // COMPROMISE DETECTION: Re-use of previously invalidated token!
        if (token.isUsed() || token.isRevoked()) {
            refreshTokenRepository.revokeEntireFamily(token.getFamilyId());
            throw new SecurityException("Security Alarm: Invalid token reuse detected. Family invalidated.");
        }

        if (token.getExpiresAt().isBefore(Instant.now())) {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            throw new IllegalArgumentException("Refresh token has expired.");
        }

        // Mark present token as used
        token.setUsed(true);
        refreshTokenRepository.save(token);

        // Issue new access token + new rotated refresh token under the SAME family ID
        User user = token.getUser();
        String newAccessToken = tokenProvider.generateAccessToken(
                user.getId().toString(),
                user.getEmail(),
                user.getRole().name()
        );

        String newRawRefreshToken = createRefreshToken(user, token.getFamilyId());

        return new AuthResponse(newAccessToken, newRawRefreshToken);
    }

    private String createRefreshToken(User user, String familyId) {
        String rawToken = tokenProvider.generateOpaqueTokenString();
        String tokenHash = tokenProvider.hashToken(rawToken);

        if (familyId == null) {
            familyId = UUID.randomUUID().toString();
        }

        Instant expiresAt = Instant.now().plusSeconds(REFRESH_TOKEN_EXPIRATION_DAYS * 24 * 60 * 60);
        RefreshToken refreshToken = new RefreshToken(tokenHash, familyId, user, expiresAt);

        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }
}
