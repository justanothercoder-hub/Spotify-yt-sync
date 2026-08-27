package com.example.Spotify_yt_sync.Model;

public class Track {

    private final String title;
    private final String artist;
    private final String album;
    private final String isrc;

    private Track(Builder builder) {
        this.title = builder.title;
        this.artist = builder.artist;
        this.album = builder.album;
        this.isrc = builder.isrc;
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getAlbum() {
        return album;
    }

    public String getIsrc() {
        return isrc;
    }

    public static class Builder {
        private String title;
        private String artist;
        private String album;
        private String isrc;

        public Builder setTitle(String title) {
            this.title = title;
            return this;
        }

        public Builder setArtist(String artist) {
            this.artist = artist;
            return this;
        }

        public Builder setAlbum(String album) {
            this.album = album;
            return this;
        }

        public Builder setIsrc(String isrc) {
            this.isrc = isrc;
            return this;
        }

        public Track build() {
            if (title == null || title.isEmpty()) {
                throw new IllegalStateException("Track must have a title");
            }
            if (artist == null || artist.isEmpty()) {
                throw new IllegalStateException("Track must have an artist");
            }
            return new Track(this);
        }
    }
}
