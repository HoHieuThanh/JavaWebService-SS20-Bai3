package com.example.bai3ss20.security;

import com.example.bai3ss20.entity.AppUser;
import com.example.bai3ss20.repository.AppUserRepository;
import com.example.bai3ss20.repository.UserTokenRepository;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AppUserRepository userRepository;
    private final UserTokenRepository userTokenRepository;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return "/api/inventory/auth/login".equals(path) || "/api/inventory/auth/refresh".equals(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        String token = extractBearerToken(header);

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            if (!"ACCESS".equals(jwtService.extractType(token))) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Access token is required");
                return;
            }

            String username = jwtService.extractUsername(token);
            Long userId = jwtService.extractUserId(token);
            AppUser user = userRepository.findByUsername(username)
                    .filter(found -> found.getId().equals(userId))
                    .orElse(null);

            if (user == null || !userTokenRepository.existsByUser_IdAndRevokedFalseAndExpiredFalse(userId)) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Session has been revoked");
                return;
            }

            InventoryUserPrincipal principal = InventoryUserPrincipal.from(user);
            var authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException ex) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Access token has expired");
        } catch (JwtException | IllegalArgumentException ex) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid access token");
        }
    }

    private String extractBearerToken(String header) {
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }
        return header.substring(BEARER_PREFIX.length()).trim();
    }
}
