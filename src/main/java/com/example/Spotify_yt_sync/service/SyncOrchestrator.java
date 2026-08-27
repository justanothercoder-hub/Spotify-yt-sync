package com.example.Spotify_yt_sync.service;

import com.example.Spotify_yt_sync.Model.AccessToken;

import com.example.Spotify_yt_sync.Model.SyncResult;
import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.exception.ProviderAuthException;
import com.example.Spotify_yt_sync.exception.SyncException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Template Method / Orchestrator: drives the end-to-end sync pipeline.
 *
 * 1. Fetch liked songs from the source provider (Spotify)
 * 2. For each song, find a match on the target provider (YouTube)
 * 3. Create a playlist on the target
 * 4. Add matched songs to the playlist
 * 5. Return a SyncResult summary
 *
 * The orchestrator is provider-agnostic — it relies on TrackSource,
 * TrackTarget, and TrackMatchingService to complete the pipeline.
 */
@Service
public class SyncOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(SyncOrchestrator.class);
    private static final String DEFAULT_PLAYLIST_NAME = "Spotify Liked Songs";

    private final TrackSource sourceProvider;
    private final TrackTarget targetProvider;
    private final TrackMatchingService matchingService;

    public SyncOrchestrator(
            TrackSource sourceProvider,
            TrackTarget targetProvider,
            TrackMatchingService matchingService) {
        this.sourceProvider = sourceProvider;
        this.targetProvider = targetProvider;
        this.matchingService = matchingService;
    }

    /**
     * Executes the full sync pipeline.
     *
     * @param spotifyToken  Spotify OAuth access token
     * @param youtubeToken  YouTube/Google OAuth access token
     * @return SyncResult with matched/unmatched tracks and the created playlist ID
     */
    public SyncResult sync(AccessToken spotifyToken, AccessToken youtubeToken) {
        return sync(spotifyToken, youtubeToken, DEFAULT_PLAYLIST_NAME);
    }

    /**
     * Executes the full sync pipeline with a custom playlist name.
     */
    public SyncResult sync(AccessToken spotifyToken, AccessToken youtubeToken, String playlistName) {
        log.info("Starting sync pipeline...");

        try {
            // Step 1: Fetch liked songs from source
            List<Track> likedSongs = sourceProvider.getLikedSongs(spotifyToken);
            log.info("Fetched {} liked songs from Spotify", likedSongs.size());

            if (likedSongs.isEmpty()) {
                log.info("No liked songs found — nothing to sync");
                return new SyncResult.Builder()
                        .setTotalProcessed(0)
                        .build();
            }

            // Step 2: Match each song on YouTube
            List<Track> matchedTracks = new ArrayList<>();
            List<Track> unmatchedTracks = new ArrayList<>();
            List<String> matchedVideoIds = new ArrayList<>();
            List<String> errors = new ArrayList<>();

            for (Track track : likedSongs) {
                try {
                    Optional<String> videoId = matchingService.findMatch(youtubeToken, track);

                    if (videoId.isPresent()) {
                        matchedTracks.add(track);
                        matchedVideoIds.add(videoId.get());
                    } else {
                        unmatchedTracks.add(track);
                    }
                    
                    // Simple rate limiting to respect YouTube Data API quotas
                    Thread.sleep(100);
                    
                } catch (ProviderAuthException e) {
                    throw e; // Let auth exceptions propagate immediately
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new SyncException("Sync interrupted", e);
                } catch (Exception e) {
                    errors.add("Error matching '" + track.getTitle() + "': " + e.getMessage());
                    unmatchedTracks.add(track);
                    log.error("Error matching track '{}': {}", track.getTitle(), e.getMessage());
                }
            }

            log.info("Matching complete: {} matched, {} unmatched, {} errors",
                    matchedTracks.size(), unmatchedTracks.size(), errors.size());

            // Step 3: Create YouTube playlist
            String playlistId = null;
            if (!matchedVideoIds.isEmpty()) {
                playlistId = targetProvider.createPlaylist(youtubeToken, playlistName);

                // Step 4: Add matched videos to the playlist
                List<String> failedInsertions = targetProvider.addTracksToPlaylist(youtubeToken, playlistId, matchedVideoIds);
                
                if (!failedInsertions.isEmpty()) {
                    errors.add(failedInsertions.size() + " tracks failed to be added to the YouTube playlist.");
                    // In a more complex scenario, we might map videoIds back to tracks to list them exactly
                }
                
                log.info("Added {} videos to YouTube playlist: {} ({} failed)", 
                        matchedVideoIds.size() - failedInsertions.size(), playlistId, failedInsertions.size());
            }

            // Step 5: Build and return result
            return new SyncResult.Builder()
                    .setMatchedTracks(matchedTracks)
                    .setUnmatchedTracks(unmatchedTracks)
                    .setErrors(errors)
                    .setTotalProcessed(likedSongs.size())
                    .setPlaylistId(playlistId)
                    .build();

        } catch (ProviderAuthException e) {
            throw e; // Propagate naturally
        } catch (Exception e) {
            log.error("Sync pipeline failed: {}", e.getMessage(), e);
            throw new SyncException("Sync pipeline failed: " + e.getMessage(), e);
        }
    }

    /**
     * Dry-run: performs matching without creating a playlist or adding tracks.
     * Useful for previewing what would be synced.
     */
    public SyncResult preview(AccessToken spotifyToken, AccessToken youtubeToken) {
        log.info("Starting sync preview (dry-run)...");

        try {
            List<Track> likedSongs = sourceProvider.getLikedSongs(spotifyToken);
            List<Track> matchedTracks = new ArrayList<>();
            List<Track> unmatchedTracks = new ArrayList<>();
            List<String> errors = new ArrayList<>();

            for (Track track : likedSongs) {
                try {
                    Optional<String> videoId = matchingService.findMatch(youtubeToken, track);
                    if (videoId.isPresent()) {
                        matchedTracks.add(track);
                    } else {
                        unmatchedTracks.add(track);
                    }
                    // Rate limit
                    Thread.sleep(100);
                } catch (ProviderAuthException e) {
                    throw e;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new SyncException("Sync preview interrupted", e);
                } catch (Exception e) {
                    errors.add("Error matching '" + track.getTitle() + "': " + e.getMessage());
                    unmatchedTracks.add(track);
                }
            }

            return new SyncResult.Builder()
                    .setMatchedTracks(matchedTracks)
                    .setUnmatchedTracks(unmatchedTracks)
                    .setErrors(errors)
                    .setTotalProcessed(likedSongs.size())
                    .build();

        } catch (ProviderAuthException e) {
            throw e; // Propagate Auth exceptions naturally
        } catch (Exception e) {
            throw new SyncException("Sync preview failed: " + e.getMessage(), e);
        }
    }
}
