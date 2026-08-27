package com.example.Spotify_yt_sync.Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SyncResult {

    private final List<Track> matchedTracks;
    private final List<Track> unmatchedTracks;
    private final List<String> errors;
    private final int totalProcessed;
    private final String playlistId;

    private SyncResult(Builder builder) {
        this.matchedTracks = Collections.unmodifiableList(new ArrayList<>(builder.matchedTracks));
        this.unmatchedTracks = Collections.unmodifiableList(new ArrayList<>(builder.unmatchedTracks));
        this.errors = Collections.unmodifiableList(new ArrayList<>(builder.errors));
        this.totalProcessed = builder.totalProcessed;
        this.playlistId = builder.playlistId;
    }

    public List<Track> getMatchedTracks() {
        return matchedTracks;
    }

    public List<Track> getUnmatchedTracks() {
        return unmatchedTracks;
    }

    public List<String> getErrors() {
        return errors;
    }

    public int getTotalProcessed() {
        return totalProcessed;
    }

    public String getPlaylistId() {
        return playlistId;
    }

    public int getMatchedCount() {
        return matchedTracks.size();
    }

    public int getUnmatchedCount() {
        return unmatchedTracks.size();
    }

    public static class Builder {
        private List<Track> matchedTracks = new ArrayList<>();
        private List<Track> unmatchedTracks = new ArrayList<>();
        private List<String> errors = new ArrayList<>();
        private int totalProcessed;
        private String playlistId;

        public Builder setMatchedTracks(List<Track> matchedTracks) {
            this.matchedTracks = matchedTracks != null ? matchedTracks : new ArrayList<>();
            return this;
        }

        public Builder setUnmatchedTracks(List<Track> unmatchedTracks) {
            this.unmatchedTracks = unmatchedTracks != null ? unmatchedTracks : new ArrayList<>();
            return this;
        }

        public Builder setErrors(List<String> errors) {
            this.errors = errors != null ? errors : new ArrayList<>();
            return this;
        }

        public Builder setTotalProcessed(int totalProcessed) {
            this.totalProcessed = totalProcessed;
            return this;
        }

        public Builder setPlaylistId(String playlistId) {
            this.playlistId = playlistId;
            return this;
        }

        public Builder addMatchedTrack(Track track) {
            this.matchedTracks.add(track);
            return this;
        }

        public Builder addUnmatchedTrack(Track track) {
            this.unmatchedTracks.add(track);
            return this;
        }

        public Builder addError(String error) {
            this.errors.add(error);
            return this;
        }

        public SyncResult build() {
            return new SyncResult(this);
        }
    }
}
