package com.gloo.musicplayer;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gloo.musicplayer.adapter.MusicAdapter;
import com.gloo.musicplayer.model.AudioModel;
import com.gloo.musicplayer.repository.MusicRepository;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements MusicAdapter.OnSongClickListener {

    private MusicRepository musicRepository;
    private List<AudioModel> audioList = new ArrayList<>();
    private MusicAdapter musicAdapter;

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

        btnPlayPause.setOnClickListener(v -> onPlayPauseClicked());
        btnPrevious.setOnClickListener(v -> onPreviousClicked());
        btnNext.setOnClickListener(v -> onNextClicked());
    }

    private void setupRecyclerView() {
        musicAdapter = new MusicAdapter(this, this);
        rvMusicList.setLayoutManager(new LinearLayoutManager(this));
        rvMusicList.setAdapter(musicAdapter);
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
            tvSongCount.setText(audioList.size() + " tracks available");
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
        currentPlayingSong = audioModel;
        currentPlayingIndex = position;
        musicAdapter.setSelectedPosition(position);

        tvPlayerTitle.setText(audioModel.getTitle());
        tvPlayerArtist.setText(audioModel.getArtist());

        Glide.with(this)
                .load(audioModel.getAlbumArtUri())
                .placeholder(R.drawable.ic_music_note)
                .error(R.drawable.ic_music_note)
                .into(ivPlayerArt);
    }

    private void onPlayPauseClicked() {
        // Playback control logic will be connected in Phase 5
    }

    private void onPreviousClicked() {
        // Previous track logic will be connected in Phase 5
    }

    private void onNextClicked() {
        // Next track logic will be connected in Phase 5
    }
}
