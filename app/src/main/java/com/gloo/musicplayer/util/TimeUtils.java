package com.gloo.musicplayer.util;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Utility class for time and duration formatting.
 */
public class TimeUtils {

    public static String formatDuration(long durationMs) {
        if (durationMs <= 0) {
            return "00:00";
        }
        long minutes = TimeUnit.MILLISECONDS.toMinutes(durationMs);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(durationMs) - TimeUnit.MINUTES.toSeconds(minutes);
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }
}
