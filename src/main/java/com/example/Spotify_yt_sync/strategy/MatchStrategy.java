package com.example.Spotify_yt_sync.strategy;

import com.example.Spotify_yt_sync.Model.AccessToken;
import com.example.Spotify_yt_sync.Model.Track;

import java.util.Optional;

/**
 * Strategy interface for matching a Spotify track to a YouTube video.
 * Implementations represent different tiers of matching confidence.
 */
public interface MatchStrategy {

    /**
     * Attempts to find a matching YouTube video ID for the given track.
     *
     * @param accessToken the YouTube OAuth access token
     * @param track       the track to search for
     * @return Optional containing the YouTube video ID if matched, or empty
     */
    Optional<String> match(AccessToken accessToken, Track track);

    /**
     * @return a human-readable name for this strategy tier (for logging)
     */
    String getStrategyName();
}
