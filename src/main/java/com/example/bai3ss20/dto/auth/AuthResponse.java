package com.example.bai3ss20.dto.auth;

public record AuthResponse(String accessToken, String refreshToken, String tokenType) {
}
