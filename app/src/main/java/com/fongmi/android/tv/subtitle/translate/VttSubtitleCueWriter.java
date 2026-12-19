package com.fongmi.android.tv.subtitle.translate;

import java.util.List;
import java.util.Locale;

/**
 * WebVTT 字幕写入器。输出标准 {@code WEBVTT} 头 + 空行 + 逐条 cue（时间轴毫秒用 {@code .} 分隔）。
 */
public final class VttSubtitleCueWriter implements SubtitleCueWriter {

    private static final String HEADER = "WEBVTT";

    @Override
    public String write(List<SubtitleCue> cues) {
        StringBuilder builder = new StringBuilder();
        builder.append(HEADER).append('\n').append('\n');
        if (cues == null) return builder.toString();
        for (SubtitleCue cue : cues) {
            if (cue == null) continue;
            builder.append(formatTimestamp(cue.getStartMs()))
                    .append(" --> ")
                    .append(formatTimestamp(cue.getEndMs()))
                    .append('\n');
            for (String line : cue.getTextLines()) builder.append(line == null ? "" : line).append('\n');
            builder.append('\n');
        }
        return builder.toString();
    }

    private static String formatTimestamp(long millis) {
        long value = Math.max(0L, millis);
        long hours = value / 3_600_000L;
        value %= 3_600_000L;
        long minutes = value / 60_000L;
        value %= 60_000L;
        long seconds = value / 1_000L;
        value %= 1_000L;
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", hours, minutes, seconds, value);
    }
}
