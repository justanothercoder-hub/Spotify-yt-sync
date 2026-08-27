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
 * Tier-3 matching: broadens the search by trying title-only and
 * title+album queries with a lower similarity threshold (>= 0.70).
 * This is the last-resort fallback before marking a track as unmatched.
 */
@Component
@Order(3)
public class FuzzySearchMatchStrategy implements MatchStrategy {

    private static final Logger log = LoggerFactory.getLogger(FuzzySearchMatchStrategy.class);
    private static final double SIMILARITY_THRESHOLD = 0.70;

    private final TrackTarget trackTarget;

    public FuzzySearchMatchStrategy(TrackTarget trackTarget) {
        this.trackTarget = trackTarget;
    }

    @Override
    public Optional<String> match(AccessToken accessToken, Track track) {
        // Try title-only search first
        Optional<String> result = searchWithQuery(accessToken, track.getTitle(), track);
        if (result.isPresent()) {
            return result;
        }

        // Try title + album as fallback
        if (track.getAlbum() != null && !track.getAlbum().isBlank()) {
            return searchWithQuery(accessToken, track.getTitle() + " " + track.getAlbum(), track);
        }

        return Optional.empty();
    }

    private Optional<String> searchWithQuery(AccessToken accessToken, String query, Track track) {
        log.info("Tier-3 fuzzy search for: '{}'", query);

        try {
            List<SearchResult> results = trackTarget.search(accessToken, query, 5);

            if (results.isEmpty()) {
                return Optional.empty();
            }

            String normalizedTitle = TextNormalizer.normalize(track.getTitle());
            String bestVideoId = null;
            double bestSimilarity = 0.0;

            for (SearchResult item : results) {
                String ytTitle = TextNormalizer.normalize(item.title());
                double similarity = TextNormalizer.jaroWinklerSimilarity(normalizedTitle, ytTitle);

                log.debug("Fuzzy comparing '{}' vs '{}' → similarity={}", normalizedTitle, ytTitle, similarity);

                if (similarity >= SIMILARITY_THRESHOLD && similarity > bestSimilarity) {
                    bestSimilarity = similarity;
                    bestVideoId = item.videoId();
                    
                    if (similarity >= 0.99) { // Short-circuit on perfect or near-perfect match
                        break;
                    }
                }
            }

            if (bestVideoId != null) {
                log.info("Fuzzy match found: videoId={}, similarity={}", bestVideoId, bestSimilarity);
                return Optional.of(bestVideoId);
            }
        } catch (Exception e) {
            log.warn("Fuzzy search failed for '{}': {}", query, e.getMessage());
        }

        return Optional.empty();
    }

    @Override
    public String getStrategyName() {
        return "Fuzzy Search (Tier-3)";
    }
}
