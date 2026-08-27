package com.example.Spotify_yt_sync.strategy;

import com.example.Spotify_yt_sync.Model.AccessToken;

import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.dto.youtube.YtSearchResultDto;
import com.example.Spotify_yt_sync.util.TextNormalizer;
import com.example.Spotify_yt_sync.service.TrackTarget;
import com.example.Spotify_yt_sync.service.TrackTarget.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Tier-2 matching: searches YouTube using normalized "artist title" query
 * and validates results with Jaro-Winkler similarity >= 0.85.
 */
@Component
@Order(2)
public class MetadataMatchStrategy implements MatchStrategy {

    private static final Logger log = LoggerFactory.getLogger(MetadataMatchStrategy.class);
    private static final double SIMILARITY_THRESHOLD = 0.85;

    private final TrackTarget trackTarget;

    public MetadataMatchStrategy(TrackTarget trackTarget) {
        this.trackTarget = trackTarget;
    }

    @Override
    public Optional<String> match(AccessToken accessToken, Track track) {
        String query = track.getArtist() + " " + track.getTitle();
        log.info("Tier-2 metadata search for: '{}'", query);

        try {
            List<SearchResult> results = trackTarget.search(accessToken, query, 5);

            if (results.isEmpty()) {
                return Optional.empty();
            }

            String normalizedTarget = TextNormalizer.normalize(track.getArtist() + " " + track.getTitle());

            for (SearchResult item : results) {
                String ytTitle = item.title();
                String ytChannel = item.channelTitle();
                String normalizedResult = TextNormalizer.normalize(ytChannel + " " + ytTitle);

                double similarity = TextNormalizer.jaroWinklerSimilarity(normalizedTarget, normalizedResult);
                log.debug("Comparing '{}' vs '{}' → similarity={}", normalizedTarget, normalizedResult, similarity);

                if (similarity >= SIMILARITY_THRESHOLD) {
                    log.info("Metadata match found: videoId={}, similarity={}", item.videoId(), similarity);
                    return Optional.of(item.videoId());
                }
            }
        } catch (Exception e) {
            log.warn("Metadata search failed for '{}': {}", query, e.getMessage());
        }

        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return "Metadata Match (Tier-2)";
    }
}
