package com.example.bai3ss20.security;

import com.example.bai3ss20.entity.AppUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final Key signingKey;
    private final long accessTokenMinutes;
    private final long refreshTokenDays;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-minutes}") long accessTokenMinutes,
            @Value("${app.jwt.refresh-token-days}") long refreshTokenDays) {
        this.signingKey = Keys.hmacShaKeyFor(resolveSecretBytes(secret));
        this.accessTokenMinutes = accessTokenMinutes;
        this.refreshTokenDays = refreshTokenDays;
    }

    public String generateAccessToken(AppUser user) {
        return buildToken(user, "ACCESS", accessTokenMinutes * 60_000L);
    }

    public String generateRefreshToken(AppUser user) {
        return buildToken(user, "REFRESH", refreshTokenDays * 24L * 60L * 60L * 1000L);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Long extractUserId(String token) {
        return extractClaim(token, claims -> ((Number) claims.get("uid")).longValue());
    }

    public String extractType(String token) {
        return extractClaim(token, claims -> String.valueOf(claims.get("type")));
    }

    public boolean isTokenExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    public boolean isTokenValidSignature(String token) {
        extractAllClaims(token);
        return true;
    }

    private String buildToken(AppUser user, String type, long validForMillis) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + validForMillis);
        return Jwts.builder()
                .setSubject(user.getUsername())
                .addClaims(Map.of("uid", user.getId(), "type", type))
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    private byte[] resolveSecretBytes(String secret) {
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}
