package com.example.Spotify_yt_sync.service;

import com.example.Spotify_yt_sync.Model.AccessToken;

import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.dto.spotify.SpotifyLikedSongsResponse;
import com.example.Spotify_yt_sync.exception.ProviderAuthException;
import com.example.Spotify_yt_sync.mapper.SpotifyTrackMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Spotify implementation of TrackSource.
 * Handles fetching liked songs with pagination from the Spotify Web API.
 */
@Service
public class SpotifyService implements TrackSource {

    private static final Logger log = LoggerFactory.getLogger(SpotifyService.class);
    private static final int PAGE_SIZE = 50; // Spotify max per request

    private final RestClient spotifyRestClient;
    private final SpotifyTrackMapper trackMapper;

    public SpotifyService(
            @Qualifier("spotifyRestClient") RestClient spotifyRestClient,
            SpotifyTrackMapper trackMapper) {
        this.spotifyRestClient = spotifyRestClient;
        this.trackMapper = trackMapper;
    }

    @Override
    public List<Track> getLikedSongs(AccessToken accessToken) {
        log.info("Fetching liked songs from Spotify...");
        List<Track> allTracks = new ArrayList<>();
        String nextUrl = null;
        boolean firstCall = true;

        do {
            try {
                SpotifyLikedSongsResponse response;
                if (firstCall) {
                    response = spotifyRestClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path("/me/tracks")
                                    .queryParam("limit", PAGE_SIZE)
                                    .queryParam("offset", 0)
                                    .build())
                            .header("Authorization", "Bearer " + accessToken.value())
                            .retrieve()
                            .body(SpotifyLikedSongsResponse.class);
                    firstCall = false;
                } else {
                    java.net.URI next = java.net.URI.create(nextUrl);
                    String query = next.getRawQuery();
                    response = spotifyRestClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .path("/me/tracks")
                                    .query(query)
                                    .build())
                            .header("Authorization", "Bearer " + accessToken.value())
                            .retrieve()
                            .body(SpotifyLikedSongsResponse.class);
                }

                if (response == null || response.getItems() == null) {
                    break;
                }

                for (SpotifyLikedSongsResponse.SavedTrackItem item : response.getItems()) {
                    if (item.getTrack() != null) {
                        try {
                            Track track = trackMapper.toTrack(item.getTrack());
                            allTracks.add(track);
                        } catch (Exception e) {
                            log.warn("Failed to map track: {}", e.getMessage());
                        }
                    }
                }

                nextUrl = response.getNext();

                log.debug("Fetched {} tracks so far (total available: {})",
                        allTracks.size(), response.getTotal());

            } catch (HttpClientErrorException.Unauthorized e) {
                throw new ProviderAuthException("spotify",
                        "Spotify access token expired or invalid", e);
            }

        } while (nextUrl != null);

        log.info("Total liked songs fetched from Spotify: {}", allTracks.size());
        return allTracks;
    }



    @Override
    public String getProviderName() {
        return "spotify";
    }
}
