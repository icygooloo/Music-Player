package com.gloo.musicplayer.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.gloo.musicplayer.R;
import com.gloo.musicplayer.model.AudioModel;
import com.gloo.musicplayer.util.TimeUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for rendering music tracks in the song list.
 */
public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.MusicViewHolder> {

    public interface OnSongClickListener {
        void onSongClick(AudioModel audioModel, int position);
    }

    private final Context context;
    private List<AudioModel> audioList = new ArrayList<>();
    private final OnSongClickListener listener;
    private int selectedPosition = -1;

    public MusicAdapter(Context context, OnSongClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setAudioList(List<AudioModel> audioList) {
        this.audioList = (audioList != null) ? audioList : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setSelectedPosition(int position) {
        int previous = selectedPosition;
        selectedPosition = position;
        if (previous >= 0 && previous < getItemCount()) {
            notifyItemChanged(previous);
        }
        if (selectedPosition >= 0 && selectedPosition < getItemCount()) {
            notifyItemChanged(selectedPosition);
        }
    }

    @NonNull
    @Override
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_music_track, parent, false);
        return new MusicViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        AudioModel audio = audioList.get(position);

        holder.tvSongTitle.setText(audio.getTitle());
        holder.tvSongArtist.setText(String.format("%s • %s", audio.getArtist(), audio.getAlbum()));
        holder.tvSongDuration.setText(TimeUtils.formatDuration(audio.getDuration()));

        if (position == selectedPosition) {
            holder.tvSongTitle.setTextColor(Color.parseColor("#1E88E5"));
        } else {
            holder.tvSongTitle.setTextColor(Color.parseColor("#000000"));
        }

        Glide.with(context)
                .load(audio.getAlbumArtUri())
                .placeholder(R.drawable.ic_music_note)
                .error(R.drawable.ic_music_note)
                .into(holder.ivAlbumArt);

        holder.itemView.setOnClickListener(v -> {
            int currentPos = holder.getBindingAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION && listener != null) {
                listener.onSongClick(audio, currentPos);
            }
        });

    }

    @Override
    public int getItemCount() {
        return audioList.size();
    }

    static class MusicViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivAlbumArt;
        final TextView tvSongTitle;
        final TextView tvSongArtist;
        final TextView tvSongDuration;

        public MusicViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAlbumArt = itemView.findViewById(R.id.ivAlbumArt);
            tvSongTitle = itemView.findViewById(R.id.tvSongTitle);
            tvSongArtist = itemView.findViewById(R.id.tvSongArtist);
            tvSongDuration = itemView.findViewById(R.id.tvSongDuration);
        }
    }
}
