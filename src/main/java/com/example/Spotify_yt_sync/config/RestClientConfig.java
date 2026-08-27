package com.example.Spotify_yt_sync.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean("spotifyRestClient")
    public RestClient spotifyRestClient() {
        return RestClient.builder()
                .baseUrl("https://api.spotify.com/v1")
                .build();
    }

    @Bean("youtubeRestClient")
    public RestClient youtubeRestClient() {
        return RestClient.builder()
                .baseUrl("https://www.googleapis.com/youtube/v3")
                .build();
    }
}
