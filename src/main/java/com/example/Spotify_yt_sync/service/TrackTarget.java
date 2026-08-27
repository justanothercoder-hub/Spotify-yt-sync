package com.example.Spotify_yt_sync.service;

import com.example.Spotify_yt_sync.Model.AccessToken;
import com.example.Spotify_yt_sync.Model.Track;

import java.util.List;
import java.util.Optional;

/**
 * Represents a target provider to which we can search and add tracks.
 */
public interface TrackTarget {

    /**
     * Creates a new playlist on the provider.
     *
     * @param accessToken OAuth access token
     * @param name        playlist name
     * @return the provider-specific playlist ID
     */
    String createPlaylist(AccessToken accessToken, String name);

    /**
     * Adds tracks (by provider-specific IDs) to a playlist.
     *
     * @param accessToken OAuth access token
     * @param playlistId  the target playlist ID
     * @param trackIds    list of provider-specific track/video IDs
     * @return list of track IDs that failed to be added
     */
    List<String> addTracksToPlaylist(AccessToken accessToken, String playlistId, List<String> trackIds);

    /**
     * Generic search method that returns lightweight results for flexible matching strategies.
     *
     * @param accessToken OAuth access token
     * @param query       the search query string
     * @param maxResults  maximum results to return
     * @return list of search results
     */
    List<SearchResult> search(AccessToken accessToken, String query, int maxResults);

    /**
     * @return the provider name (e.g., "youtube")
     */
    String getProviderName();

    /**
     * Lightweight search result representation containing only data needed for matching.
     */
    public record SearchResult(String videoId, String title, String channelTitle) {}
}
