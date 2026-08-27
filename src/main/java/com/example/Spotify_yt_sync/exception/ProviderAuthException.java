package com.example.Spotify_yt_sync.exception;

public class ProviderAuthException extends RuntimeException {

    private final String provider;

    public ProviderAuthException(String provider, String message) {
        super(message);
        this.provider = provider;
    }

    public ProviderAuthException(String provider, String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
    }

    public String getProvider() {
        return provider;
    }
}
