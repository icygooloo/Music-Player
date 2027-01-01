package com.gloo.musicplayer.service;

import androidx.annotation.Nullable;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;

/**
 * Service for managing background music playback and MediaSession lifecycle.
 */
public class MusicPlaybackService extends MediaSessionService {

    @Nullable
    @Override
    public MediaSession onGetSession(@androidx.annotation.NonNull MediaSession.ControllerInfo controllerInfo) {
        return null;
    }

}
