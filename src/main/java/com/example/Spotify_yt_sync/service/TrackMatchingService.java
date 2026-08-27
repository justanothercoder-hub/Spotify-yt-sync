package com.example.Spotify_yt_sync.service;

import com.example.Spotify_yt_sync.Model.AccessToken;
import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.strategy.MatchStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;

/**
 * Chains the tiered MatchStrategy implementations in priority order.
 * Tries each strategy in sequence until one produces a match,
 * then short-circuits.
 */
@Service
public class TrackMatchingService {

    private static final Logger log = LoggerFactory.getLogger(TrackMatchingService.class);

    private final List<MatchStrategy> strategies;

    /**
     * Strategies are injected in order by Spring. The order is controlled
     * by bean declaration order in the configuration (or @Order annotation).
     * Expected order: IsrcMatchStrategy → MetadataMatchStrategy → FuzzySearchMatchStrategy
     */
    public TrackMatchingService(List<MatchStrategy> strategies) {
        this.strategies = strategies.stream()
            .sorted(Comparator.comparingInt(s -> {
                Order order = AnnotationUtils.findAnnotation(s.getClass(), Order.class);
                return order != null ? order.value() : Integer.MAX_VALUE;
            }))
            .toList();
        log.info("TrackMatchingService initialized with {} strategies: {}",
                this.strategies.size(),
                this.strategies.stream().map(MatchStrategy::getStrategyName).toList());
    }

    /**
     * Attempts to find a YouTube video ID for the given track by
     * iterating through match strategies in priority order.
     *
     * @param accessToken YouTube OAuth access token
     * @param track       the Spotify track to match
     * @return Optional with YouTube video ID if any strategy matches, or empty
     */
    public Optional<String> findMatch(AccessToken accessToken, Track track) {
        log.info("Matching track: '{}' by '{}'", track.getTitle(), track.getArtist());

        for (MatchStrategy strategy : strategies) {
            log.debug("Trying strategy: {}", strategy.getStrategyName());
            Optional<String> result = strategy.match(accessToken, track);

            if (result.isPresent()) {
                log.info("Match found via {}: videoId={}", strategy.getStrategyName(), result.get());
                return result;
            }
        }

        log.warn("No match found for: '{}' by '{}'", track.getTitle(), track.getArtist());
        return Optional.empty();
    }
}
