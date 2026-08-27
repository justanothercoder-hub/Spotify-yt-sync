package com.example.Spotify_yt_sync.strategy;

import com.example.Spotify_yt_sync.Model.AccessToken;

import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.dto.youtube.YtSearchResultDto;
import com.example.Spotify_yt_sync.service.TrackTarget;
import com.example.Spotify_yt_sync.service.TrackTarget.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Tier-1 matching: searches YouTube using the track's ISRC code.
 * ISRC is a globally unique identifier for a recording, giving the
 * highest confidence match when available.
 */
@Component
@Order(1)
public class IsrcMatchStrategy implements MatchStrategy {

    private static final Logger log = LoggerFactory.getLogger(IsrcMatchStrategy.class);
    private final TrackTarget trackTarget;

    public IsrcMatchStrategy(TrackTarget trackTarget) {
        this.trackTarget = trackTarget;
    }

    @Override
    public Optional<String> match(AccessToken accessToken, Track track) {
        String isrc = track.getIsrc();
        if (isrc == null || isrc.isBlank()) {
            log.debug("No ISRC available for track: {} by {}", track.getTitle(), track.getArtist());
            return Optional.empty();
        }

        log.info("Tier-1 ISRC search for: {}", isrc);

        try {
            List<SearchResult> results = trackTarget.search(accessToken, isrc, 1);

            if (!results.isEmpty()) {
                String videoId = results.get(0).videoId();
                log.info("ISRC match found: videoId={} for ISRC={}", videoId, isrc);
                return Optional.of(videoId);
            }
        } catch (Exception e) {
            log.warn("ISRC search failed for {}: {}", isrc, e.getMessage());
        }

        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return "ISRC Match (Tier-1)";
    }
}
