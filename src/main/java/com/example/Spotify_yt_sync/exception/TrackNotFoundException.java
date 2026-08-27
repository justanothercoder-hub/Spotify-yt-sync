package com.example.Spotify_yt_sync.exception;

public class TrackNotFoundException extends RuntimeException {

    private final String trackTitle;
    private final String artist;

    public TrackNotFoundException(String trackTitle, String artist) {
        super("Track not found: " + trackTitle + " by " + artist);
        this.trackTitle = trackTitle;
        this.artist = artist;
    }

    public String getTrackTitle() {
        return trackTitle;
    }

    public String getArtist() {
        return artist;
    }
}
