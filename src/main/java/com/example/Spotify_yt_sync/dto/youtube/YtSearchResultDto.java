package com.example.Spotify_yt_sync.dto.youtube;

import java.util.List;

/**
 * Maps the YouTube Data API v3 search.list response.
 * Shape: { items: [{ id: { videoId }, snippet: { title, channelTitle } }] }
 */
public class YtSearchResultDto {

    private List<SearchItem> items;

    public List<SearchItem> getItems() {
        return items;
    }

    public void setItems(List<SearchItem> items) {
        this.items = items;
    }

    public static class SearchItem {
        private VideoId id;
        private Snippet snippet;

        public VideoId getId() {
            return id;
        }

        public void setId(VideoId id) {
            this.id = id;
        }

        public Snippet getSnippet() {
            return snippet;
        }

        public void setSnippet(Snippet snippet) {
            this.snippet = snippet;
        }
    }

    public static class VideoId {
        private String videoId;

        public String getVideoId() {
            return videoId;
        }

        public void setVideoId(String videoId) {
            this.videoId = videoId;
        }
    }

    public static class Snippet {
        private String title;
        private String channelTitle;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getChannelTitle() {
            return channelTitle;
        }

        public void setChannelTitle(String channelTitle) {
            this.channelTitle = channelTitle;
        }
    }
}
