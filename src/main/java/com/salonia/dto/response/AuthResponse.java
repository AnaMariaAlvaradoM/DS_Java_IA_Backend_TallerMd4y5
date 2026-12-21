package com.salonia.dto.response;

public record AuthResponse(
        String token,
        String type,
        String rol
) {

    public AuthResponse(String token, String type) {
        this(token, type, null);
    }

}