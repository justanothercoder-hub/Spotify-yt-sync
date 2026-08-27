package com.example.Spotify_yt_sync.service;

import com.example.Spotify_yt_sync.Model.AccessToken;

import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.dto.youtube.YtPlaylistItemDto;
import com.example.Spotify_yt_sync.dto.youtube.YtSearchResultDto;
import com.example.Spotify_yt_sync.exception.ProviderAuthException;
import com.example.Spotify_yt_sync.mapper.YtTrackMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * YouTube Music implementation of TrackTarget.
 * Uses the YouTube Data API v3 for searching, creating playlists,
 * and adding videos to playlists.
 */
@Service
public class YouTubeService implements TrackTarget {

    private static final Logger log = LoggerFactory.getLogger(YouTubeService.class);

    private final RestClient youtubeRestClient;
    private final YtTrackMapper trackMapper;

    public YouTubeService(
            @Qualifier("youtubeRestClient") RestClient youtubeRestClient,
            YtTrackMapper trackMapper) {
        this.youtubeRestClient = youtubeRestClient;
        this.trackMapper = trackMapper;
    }

    @Override
    public String createPlaylist(AccessToken accessToken, String name) {
        log.info("Creating YouTube playlist: '{}'", name);

        try {
            // YouTube playlists.insert request body
            Map<String, Object> requestBody = Map.of(
                    "snippet", Map.of(
                            "title", name,
                            "description", "Synced from Spotify liked songs"
                    ),
                    "status", Map.of(
                            "privacyStatus", "private"
                    )
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> response = youtubeRestClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/playlists")
                            .queryParam("part", "snippet,status")
                            .build())
                    .header("Authorization", "Bearer " + accessToken.value())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);

            if (response != null && response.containsKey("id")) {
                String playlistId = (String) response.get("id");
                log.info("YouTube playlist created: id={}", playlistId);
                return playlistId;
            }

            throw new RuntimeException("Failed to create YouTube playlist — no ID in response");

        } catch (HttpClientErrorException.Unauthorized e) {
            throw new ProviderAuthException("youtube",
                    "YouTube access token expired or invalid", e);
        }
    }

    @Override
    public List<String> addTracksToPlaylist(AccessToken accessToken, String playlistId, List<String> videoIds) {
        log.info("Adding {} videos to YouTube playlist: {}", videoIds.size(), playlistId);
        List<String> failedVideoIds = new java.util.ArrayList<>();

        for (String videoId : videoIds) {
            try {
                YtPlaylistItemDto requestBody = new YtPlaylistItemDto(playlistId, videoId);

                youtubeRestClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .path("/playlistItems")
                                .queryParam("part", "snippet")
                                .build())
                        .header("Authorization", "Bearer " + accessToken.value())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .toBodilessEntity();

                log.debug("Added videoId={} to playlist={}", videoId, playlistId);

            } catch (HttpClientErrorException.Unauthorized e) {
                throw new ProviderAuthException("youtube",
                        "YouTube access token expired or invalid", e);
            } catch (Exception e) {
                log.error("Failed to add videoId={} to playlist: {}", videoId, e.getMessage());
                failedVideoIds.add(videoId);
                // Continue with remaining tracks rather than failing the entire batch
            }
        }
        return failedVideoIds;
    }

    @Override
    public List<SearchResult> search(AccessToken accessToken, String query, int maxResults) {
        log.debug("Searching YouTube for: '{}'", query);
        List<SearchResult> searchResults = new java.util.ArrayList<>();

        try {
            YtSearchResultDto response = youtubeRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search")
                            .queryParam("part", "snippet")
                            .queryParam("q", query)
                            .queryParam("type", "video")
                            .queryParam("videoCategoryId", "10")
                            .queryParam("maxResults", maxResults)
                            .build())
                    .header("Authorization", "Bearer " + accessToken.value())
                    .retrieve()
                    .body(YtSearchResultDto.class);

            if (response != null && response.getItems() != null) {
                for (YtSearchResultDto.SearchItem item : response.getItems()) {
                    if (item.getId() != null && item.getSnippet() != null) {
                        searchResults.add(new SearchResult(
                                item.getId().getVideoId(),
                                item.getSnippet().getTitle(),
                                item.getSnippet().getChannelTitle()
                        ));
                    }
                }
            }
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new ProviderAuthException("youtube",
                    "YouTube access token expired or invalid", e);
        } catch (Exception e) {
            log.warn("YouTube search failed for '{}': {}", query, e.getMessage());
        }

        return searchResults;
    }

    @Override
    public String getProviderName() {
        return "youtube";
    }
}
