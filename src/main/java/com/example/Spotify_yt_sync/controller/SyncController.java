package com.example.Spotify_yt_sync.controller;

import com.example.Spotify_yt_sync.Model.AccessToken;

import com.example.Spotify_yt_sync.Model.SyncResult;
import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.exception.ProviderAuthException;
import com.example.Spotify_yt_sync.exception.SyncException;
import com.example.Spotify_yt_sync.service.SpotifyService;
import com.example.Spotify_yt_sync.service.SyncOrchestrator;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for sync operations.
 * Requires both Spotify and Google OAuth to be connected.
 */
@RestController
@RequestMapping("/api")
public class SyncController {

    private final SyncOrchestrator syncOrchestrator;
    private final SpotifyService spotifyService;
    private final OAuth2AuthorizedClientService authorizedClientService;

    public SyncController(
            SyncOrchestrator syncOrchestrator,
            SpotifyService spotifyService,
            OAuth2AuthorizedClientService authorizedClientService) {
        this.syncOrchestrator = syncOrchestrator;
        this.spotifyService = spotifyService;
        this.authorizedClientService = authorizedClientService;
    }

    @PostMapping("/sync")
    public ResponseEntity<?> sync(@RequestParam(defaultValue = "Spotify Liked Songs") String playlistName) {
        try {
            AccessToken spotifyToken = getAccessToken("spotify");
            AccessToken youtubeToken = getAccessToken("google");

            SyncResult result = syncOrchestrator.sync(spotifyToken, youtubeToken, playlistName);
            return ResponseEntity.ok(result);

        } catch (ProviderAuthException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Authentication required for " + e.getProvider(),
                            "message", e.getMessage()
                    ));
        } catch (SyncException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Sync failed", "message", e.getMessage()));
        }
    }

    @GetMapping("/sync/preview")
    public ResponseEntity<?> preview() {
        try {
            AccessToken spotifyToken = getAccessToken("spotify");
            AccessToken youtubeToken = getAccessToken("google");

            SyncResult result = syncOrchestrator.preview(spotifyToken, youtubeToken);
            return ResponseEntity.ok(result);

        } catch (ProviderAuthException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Authentication required for " + e.getProvider(),
                            "message", e.getMessage()
                    ));
        }
    }

    @GetMapping("/liked-songs")
    public ResponseEntity<?> getLikedSongs() {
        try {
            AccessToken spotifyToken = getAccessToken("spotify");
            List<Track> tracks = spotifyService.getLikedSongs(spotifyToken);
            return ResponseEntity.ok(tracks);

        } catch (ProviderAuthException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Spotify authentication required",
                            "message", e.getMessage()
                    ));
        }
    }

    /**
     * Retrieves the access token for a provider.
     * DualProviderClientService ignores principalName, so we pass a dummy value.
     */
    private AccessToken getAccessToken(String registrationId) {
        OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(
                registrationId, "_ignored_");

        if (client == null || client.getAccessToken() == null) {
            throw new ProviderAuthException(registrationId,
                    "Not connected to " + registrationId + ". Please login first.");
        }

        return new AccessToken(client.getAccessToken().getTokenValue());
    }
}
