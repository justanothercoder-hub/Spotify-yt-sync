package com.example.Spotify_yt_sync.dto.youtube;

/**
 * DTO for inserting an item into a YouTube playlist via playlistItems.insert.
 * Shape: { snippet: { playlistId, resourceId: { kind, videoId } } }
 */
public class YtPlaylistItemDto {

    private Snippet snippet;

    public YtPlaylistItemDto() {
    }

    public YtPlaylistItemDto(String playlistId, String videoId) {
        this.snippet = new Snippet(playlistId, videoId);
    }

    public Snippet getSnippet() {
        return snippet;
    }

    public void setSnippet(Snippet snippet) {
        this.snippet = snippet;
    }

    public static class Snippet {
        private String playlistId;
        private ResourceId resourceId;

        public Snippet() {
        }

        public Snippet(String playlistId, String videoId) {
            this.playlistId = playlistId;
            this.resourceId = new ResourceId("youtube#video", videoId);
        }

        public String getPlaylistId() {
            return playlistId;
        }

        public void setPlaylistId(String playlistId) {
            this.playlistId = playlistId;
        }

        public ResourceId getResourceId() {
            return resourceId;
        }

        public void setResourceId(ResourceId resourceId) {
            this.resourceId = resourceId;
        }
    }

    public static class ResourceId {
        private String kind;
        private String videoId;

        public ResourceId() {
        }

        public ResourceId(String kind, String videoId) {
            this.kind = kind;
            this.videoId = videoId;
        }

        public String getKind() {
            return kind;
        }

        public void setKind(String kind) {
            this.kind = kind;
        }

        public String getVideoId() {
            return videoId;
        }

        public void setVideoId(String videoId) {
            this.videoId = videoId;
        }
    }
}
