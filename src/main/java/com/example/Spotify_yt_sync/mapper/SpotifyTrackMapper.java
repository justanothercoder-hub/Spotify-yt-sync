package com.example.Spotify_yt_sync.mapper;

import com.example.Spotify_yt_sync.Model.Track;
import com.example.Spotify_yt_sync.dto.spotify.SpotifyTrackDto;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Adapter: converts Spotify API DTOs into the unified Track domain model.
 */
@Component
public class SpotifyTrackMapper {

    /**
     * Maps a SpotifyTrackDto to a Track.
     *
     * @param dto the Spotify track DTO (from the API response)
     * @return a Track domain object
     * @throws NullPointerException if dto is null
     */
    public Track toTrack(SpotifyTrackDto dto) {
        if (dto == null) {
            throw new NullPointerException("SpotifyTrackDto cannot be null");
        }

        String artist = "Unknown Artist";
        if (dto.getArtists() != null && !dto.getArtists().isEmpty()) {
            artist = dto.getArtists().stream()
                    .map(SpotifyTrackDto.Artist::getName)
                    .collect(Collectors.joining(", "));
        }

        Track.Builder builder = new Track.Builder()
                .setTitle(dto.getName())
                .setArtist(artist);

        if (dto.getAlbum() != null) {
            builder.setAlbum(dto.getAlbum().getName());
        }

        if (dto.getIsrc() != null) {
            builder.setIsrc(dto.getIsrc());
        }

        return builder.build();
    }
}
