package com.example.Spotify_yt_sync.Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Playlist {

    private final String id;
    private final String name;
    private final String description;
    private final List<Track> tracks;

    private Playlist(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.tracks = Collections.unmodifiableList(new ArrayList<>(builder.tracks));
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public List<Track> getTracks() {
        return tracks;
    }

    public static class Builder {
        private String id;
        private String name;
        private String description;
        private List<Track> tracks = new ArrayList<>();

        public Builder setId(String id) {
            this.id = id;
            return this;
        }

        public Builder setName(String name) {
            this.name = name;
            return this;
        }

        public Builder setDescription(String description) {
            this.description = description;
            return this;
        }

        public Builder setTracks(List<Track> tracks) {
            this.tracks = tracks != null ? tracks : new ArrayList<>();
            return this;
        }

        public Builder addTrack(Track track) {
            this.tracks.add(track);
            return this;
        }

        public Playlist build() {
            if (name == null || name.isEmpty()) {
                throw new IllegalStateException("Playlist must have a name");
            }
            return new Playlist(this);
        }
    }
}
