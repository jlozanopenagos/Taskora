package com.taskora.dto;

public record AuthResponse(String token, String type, UserSummary user) {

    public static AuthResponse bearer(String token, UserSummary user) {
        return new AuthResponse(token, "Bearer", user);
    }
}
