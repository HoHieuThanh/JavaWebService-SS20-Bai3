package com.example.bai3ss20.service;

import com.example.bai3ss20.dto.auth.AuthResponse;
import com.example.bai3ss20.dto.auth.LoginRequest;
import com.example.bai3ss20.dto.auth.RefreshRequest;
import com.example.bai3ss20.entity.AppUser;
import com.example.bai3ss20.entity.UserToken;
import com.example.bai3ss20.repository.AppUserRepository;
import com.example.bai3ss20.repository.UserTokenRepository;
import com.example.bai3ss20.security.InventoryUserPrincipal;
import com.example.bai3ss20.security.JwtService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository userRepository;
    private final UserTokenRepository userTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> unauthorized("Invalid username or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw unauthorized("Invalid username or password");
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        userTokenRepository.save(UserToken.builder()
                .user(user)
                .refreshToken(refreshToken)
                .revoked(false)
                .expired(false)
                .build());

        return new AuthResponse(accessToken, refreshToken, "Bearer");
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String refreshToken = request.refreshToken();
        if (refreshToken == null || refreshToken.isBlank()) {
            throw unauthorized("Refresh token is required");
        }

        try {
            if (!"REFRESH".equals(jwtService.extractType(refreshToken))) {
                throw unauthorized("Refresh token is required");
            }

            UserToken storedToken = userTokenRepository.findByRefreshToken(refreshToken)
                    .orElseThrow(() -> unauthorized("Refresh token is invalid"));

            if (storedToken.isRevoked() || storedToken.isExpired()) {
                throw unauthorized("Refresh token has been revoked or expired");
            }

            AppUser user = storedToken.getUser();
            String accessToken = jwtService.generateAccessToken(user);
            return new AuthResponse(accessToken, refreshToken, "Bearer");
        } catch (JwtException ex) {
            throw unauthorized("Refresh token is invalid");
        }
    }

    @Transactional
    public void logoutCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof InventoryUserPrincipal principal)) {
            throw unauthorized("Unauthorized");
        }

        List<UserToken> activeTokens = userTokenRepository.findAllByUser_IdAndRevokedFalseAndExpiredFalse(
                principal.getId());

        List<UserToken> revokedTokens = activeTokens.stream()
                .map(token -> {
                    token.setRevoked(true);
                    token.setExpired(true);
                    return token;
                })
                .toList();

        userTokenRepository.saveAll(revokedTokens);
        SecurityContextHolder.clearContext();
    }

    private ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
    }
}
