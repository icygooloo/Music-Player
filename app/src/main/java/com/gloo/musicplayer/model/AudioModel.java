package com.gloo.musicplayer.model;

import android.content.ContentUris;
import android.net.Uri;
import android.provider.MediaStore;

import java.io.Serializable;

/**
 * Model representing an audio file retrieved from MediaStore.
 */
public class AudioModel implements Serializable {

    private final long id;
    private final String title;
    private final String artist;
    private final String album;
    private final long duration;
    private final String path;
    private final long albumId;

    public AudioModel(long id, String title, String artist, String album, long duration, String path, long albumId) {
        this.id = id;
        this.title = (title != null && !title.trim().isEmpty()) ? title : "Unknown Title";
        this.artist = (artist != null && !artist.trim().isEmpty() && !artist.equals("<unknown>")) ? artist : "Unknown Artist";
        this.album = (album != null && !album.trim().isEmpty() && !album.equals("<unknown>")) ? album : "Unknown Album";
        this.duration = duration;
        this.path = path;
        this.albumId = albumId;
    }

    public long getId() {
        return id;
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

    public long getDuration() {
        return duration;
    }

    public String getPath() {
        return path;
    }

    public long getAlbumId() {
        return albumId;
    }

    public Uri getContentUri() {
        return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
    }

    public Uri getAlbumArtUri() {
        return ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId);
    }
}
