package com.example.Spotify_yt_sync.mapper;

import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.dto.youtube.YtSearchResultDto;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/**
 * Adapter: converts YouTube Data API search results into the unified Track domain model.
 */
@Component
public class YtTrackMapper {

    /**
     * Maps a YouTube search result item to a Track.
     * YouTube snippet titles may contain HTML entities (&amp; etc.) which are decoded.
     *
     * @param item the search result item from the YouTube Data API
     * @return a Track domain object
     * @throws NullPointerException if item or its snippet is null
     */
    public Track toTrack(YtSearchResultDto.SearchItem item) {
        if (item == null || item.getSnippet() == null) {
            throw new NullPointerException("YouTube search item and snippet cannot be null");
        }

        String title = HtmlUtils.htmlUnescape(item.getSnippet().getTitle());
        String artist = item.getSnippet().getChannelTitle();

        return new Track.Builder()
                .setTitle(title)
                .setArtist(artist != null ? artist : "Unknown")
                .build();
    }
}
