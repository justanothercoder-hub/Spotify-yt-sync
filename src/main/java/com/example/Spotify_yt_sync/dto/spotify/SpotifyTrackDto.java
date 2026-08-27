package com.example.Spotify_yt_sync.dto.spotify;

import java.util.List;
import java.util.Map;

/**
 * Represents a single track item from Spotify's "Get User's Saved Tracks" API.
 * Maps the nested JSON: { track: { name, artists: [{name}], album: {name}, external_ids: {isrc} } }
 */
public class SpotifyTrackDto {

    private String name;
    private List<Artist> artists;
    private Album album;
    private Map<String, String> externalIds;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Artist> getArtists() {
        return artists;
    }

    public void setArtists(List<Artist> artists) {
        this.artists = artists;
    }

    public Album getAlbum() {
        return album;
    }

    public void setAlbum(Album album) {
        this.album = album;
    }

    public Map<String, String> getExternalIds() {
        return externalIds;
    }

    public void setExternalIds(Map<String, String> externalIds) {
        this.externalIds = externalIds;
    }

    /**
     * Convenience method to extract ISRC from external_ids map.
     */
    public String getIsrc() {
        if (externalIds != null) {
            return externalIds.get("isrc");
        }
        return null;
    }

    public static class Artist {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public static class Album {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
