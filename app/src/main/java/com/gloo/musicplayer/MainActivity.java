package com.gloo.musicplayer;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gloo.musicplayer.adapter.MusicAdapter;
import com.gloo.musicplayer.model.AudioModel;
import com.gloo.musicplayer.repository.MusicRepository;
import com.gloo.musicplayer.util.TimeUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements MusicAdapter.OnSongClickListener {

    private MusicRepository musicRepository;
    private List<AudioModel> audioList = new ArrayList<>();
    private MusicAdapter musicAdapter;

    // ExoPlayer instance
    private ExoPlayer player;

    // UI Components
    private RecyclerView rvMusicList;
    private View layoutEmptyState;
    private TextView tvEmptyMessage;
    private TextView tvSongCount;

    // Bottom Player UI
    private ImageView ivPlayerArt;
    private TextView tvPlayerTitle;
    private TextView tvPlayerArtist;
    private TextView tvCurrentTime;
    private TextView tvRemainingTime;
    private TextView tvTotalTime;
    private SeekBar seekBarPlayback;
    private MaterialButton btnPrevious;
    private MaterialButton btnPlayPause;
    private MaterialButton btnNext;

    private AudioModel currentPlayingSong;
    private int currentPlayingIndex = -1;
    private boolean isUserSeeking = false;

    // Handler for real-time progress update
    private final Handler updateHandler = new Handler(Looper.getMainLooper());
    private final Runnable updateProgressRunnable = new Runnable() {
        @Override
        public void run() {
            if (player != null && player.isPlaying() && !isUserSeeking) {
                long currentPos = player.getCurrentPosition();
                long duration = player.getDuration();
                updateProgressUI(currentPos, duration);
                updateHandler.postDelayed(this, 500);
            }
        }
    };

    private final ActivityResultLauncher<String> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    checkNotificationPermissionAndLoad();
                } else {
                    showPermissionDeniedState();
                }
            });

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                loadMusicLibrary();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupRecyclerView();
        initPlayer();
        setupSeekBar();

        musicRepository = new MusicRepository();

        if (hasStoragePermission()) {
            checkNotificationPermissionAndLoad();
        } else {
            requestStoragePermission();
        }
    }

    private void initViews() {
        rvMusicList = findViewById(R.id.rvMusicList);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        tvEmptyMessage = findViewById(R.id.tvEmptyMessage);
        tvSongCount = findViewById(R.id.tvSongCount);

        ivPlayerArt = findViewById(R.id.ivPlayerArt);
        tvPlayerTitle = findViewById(R.id.tvPlayerTitle);
        tvPlayerArtist = findViewById(R.id.tvPlayerArtist);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvRemainingTime = findViewById(R.id.tvRemainingTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        seekBarPlayback = findViewById(R.id.seekBarPlayback);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        btnNext = findViewById(R.id.btnNext);

        btnPlayPause.setOnClickListener(v -> togglePlayPause());
        btnPrevious.setOnClickListener(v -> playPrevious());
        btnNext.setOnClickListener(v -> playNext());
    }

    private void setupRecyclerView() {
        musicAdapter = new MusicAdapter(this, this);
        rvMusicList.setLayoutManager(new LinearLayoutManager(this));
        rvMusicList.setAdapter(musicAdapter);
    }

    private void setupSeekBar() {
        seekBarPlayback.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && player != null) {
                    long duration = player.getDuration();
                    long currentPos = progress;
                    long remainingMs = Math.max(0, duration - currentPos);
                    tvCurrentTime.setText(TimeUtils.formatDuration(currentPos));
                    tvRemainingTime.setText(String.format(Locale.getDefault(), "-%s", TimeUtils.formatDuration(remainingMs)));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                isUserSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (player != null) {
                    player.seekTo(seekBar.getProgress());
                }
                isUserSeeking = false;
                startProgressUpdater();
            }
        });
    }

    private void initPlayer() {
        player = new ExoPlayer.Builder(this).build();
        player.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int playbackState) {
                if (playbackState == Player.STATE_READY) {
                    long duration = player.getDuration();
                    if (duration > 0) {
                        seekBarPlayback.setMax((int) duration);
                        tvTotalTime.setText(TimeUtils.formatDuration(duration));
                    }
                    startProgressUpdater();
                } else if (playbackState == Player.STATE_ENDED) {
                    stopProgressUpdater();
                    playNext();
                }
            }

            @Override
            public void onIsPlayingChanged(boolean isPlaying) {
                updatePlayPauseIcon(isPlaying);
                if (isPlaying) {
                    startProgressUpdater();
                } else {
                    stopProgressUpdater();
                }
            }

            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                Toast.makeText(MainActivity.this, "Playback error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                updatePlayPauseIcon(false);
                stopProgressUpdater();
            }
        });
    }

    private void startProgressUpdater() {
        updateHandler.removeCallbacks(updateProgressRunnable);
        updateHandler.post(updateProgressRunnable);
    }

    private void stopProgressUpdater() {
        updateHandler.removeCallbacks(updateProgressRunnable);
    }

    private void updateProgressUI(long currentPos, long duration) {
        if (duration > 0) {
            seekBarPlayback.setMax((int) duration);
            seekBarPlayback.setProgress((int) currentPos);

            long remainingMs = Math.max(0, duration - currentPos);
            tvCurrentTime.setText(TimeUtils.formatDuration(currentPos));
            tvRemainingTime.setText(String.format(Locale.getDefault(), "-%s", TimeUtils.formatDuration(remainingMs)));
            tvTotalTime.setText(TimeUtils.formatDuration(duration));
        }
    }

    private boolean hasStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestStoragePermission() {
        String permission = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        storagePermissionLauncher.launch(permission);
    }

    private void checkNotificationPermissionAndLoad() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        loadMusicLibrary();
    }

    private void loadMusicLibrary() {
        audioList = musicRepository.fetchAudioFiles(this);
        if (audioList.isEmpty()) {
            rvMusicList.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
            tvEmptyMessage.setText("No audio files found on device");
            tvSongCount.setText("0 tracks available");
        } else {
            rvMusicList.setVisibility(View.VISIBLE);
            layoutEmptyState.setVisibility(View.GONE);
            musicAdapter.setAudioList(audioList);
            tvSongCount.setText(String.format(Locale.getDefault(), "%d tracks available", audioList.size()));
        }
    }

    private void showPermissionDeniedState() {
        rvMusicList.setVisibility(View.GONE);
        layoutEmptyState.setVisibility(View.VISIBLE);
        tvEmptyMessage.setText("Storage permission required to read music files");
        tvSongCount.setText("Permission denied");
    }

    @Override
    public void onSongClick(AudioModel audioModel, int position) {
        playSong(position);
    }

    public void playSong(int index) {
        if (audioList.isEmpty() || index < 0 || index >= audioList.size()) {
            return;
        }

        currentPlayingIndex = index;
        currentPlayingSong = audioList.get(index);
        musicAdapter.setSelectedPosition(index);

        tvPlayerTitle.setText(currentPlayingSong.getTitle());
        tvPlayerArtist.setText(currentPlayingSong.getArtist());
        tvTotalTime.setText(TimeUtils.formatDuration(currentPlayingSong.getDuration()));

        Glide.with(this)
                .load(currentPlayingSong.getAlbumArtUri())
                .placeholder(R.drawable.ic_music_note)
                .error(R.drawable.ic_music_note)
                .into(ivPlayerArt);

        MediaItem mediaItem = MediaItem.fromUri(currentPlayingSong.getContentUri());
        player.setMediaItem(mediaItem);
        player.prepare();
        player.play();
    }

    private void togglePlayPause() {
        if (audioList.isEmpty()) {
            return;
        }

        if (currentPlayingIndex == -1) {
            playSong(0);
            return;
        }

        if (player.isPlaying()) {
            player.pause();
        } else {
            player.play();
        }
    }

    private void playNext() {
        if (audioList.isEmpty()) {
            return;
        }
        int nextIndex = (currentPlayingIndex + 1) % audioList.size();
        playSong(nextIndex);
    }

    private void playPrevious() {
        if (audioList.isEmpty()) {
            return;
        }
        int prevIndex = (currentPlayingIndex - 1 + audioList.size()) % audioList.size();
        playSong(prevIndex);
    }

    private void updatePlayPauseIcon(boolean isPlaying) {
        btnPlayPause.setIconResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopProgressUpdater();
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
