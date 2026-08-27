package com.example.Spotify_yt_sync.service;

import com.example.Spotify_yt_sync.Model.AccessToken;
import com.example.Spotify_yt_sync.Model.Track;

import java.util.List;

/**
 * Represents a source provider from which we can pull user's saved tracks.
 */
public interface TrackSource {

    /**
     * Fetches the user's liked/saved songs.
     *
     * @param accessToken OAuth access token for the provider
     * @return list of Tracks
     */
    List<Track> getLikedSongs(AccessToken accessToken);

    /**
     * @return the provider name (e.g., "spotify")
     */
    String getProviderName();
}
