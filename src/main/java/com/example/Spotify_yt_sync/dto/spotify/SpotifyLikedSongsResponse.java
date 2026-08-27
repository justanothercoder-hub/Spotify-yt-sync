package com.example.Spotify_yt_sync.dto.spotify;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Paginated wrapper for Spotify's "Get User's Saved Tracks" response.
 * Shape: { items: [{ track: SpotifyTrackDto }], next: "url_or_null", total: 123 }
 */
public class SpotifyLikedSongsResponse {

    private List<SavedTrackItem> items;
    private String next;
    private int total;

    public List<SavedTrackItem> getItems() {
        return items;
    }

    public void setItems(List<SavedTrackItem> items) {
        this.items = items;
    }

    public String getNext() {
        return next;
    }

    public void setNext(String next) {
        this.next = next;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    /**
     * Each item in the "items" array wraps a track with an "added_at" field.
     */
    public static class SavedTrackItem {

        private SpotifyTrackDto track;

        @JsonProperty("added_at")
        private String addedAt;

        public SpotifyTrackDto getTrack() {
            return track;
        }

        public void setTrack(SpotifyTrackDto track) {
            this.track = track;
        }

        public String getAddedAt() {
            return addedAt;
        }

        public void setAddedAt(String addedAt) {
            this.addedAt = addedAt;
        }
    }
}
