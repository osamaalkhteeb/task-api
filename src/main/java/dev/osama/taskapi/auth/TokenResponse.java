package dev.osama.taskapi.auth;

public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {
}
