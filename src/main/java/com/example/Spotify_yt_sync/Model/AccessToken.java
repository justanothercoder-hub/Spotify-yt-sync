package com.example.Spotify_yt_sync.Model;

public record AccessToken(String value) {
    public AccessToken {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Access token cannot be null or blank");
        }
    }

    @Override
    public String toString() {
        return "AccessToken[value=***]"; // Prevent accidental logging of actual token
    }
}
