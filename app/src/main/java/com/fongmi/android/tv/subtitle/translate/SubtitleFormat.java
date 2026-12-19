package com.fongmi.android.tv.subtitle.translate;

import java.util.Locale;
import java.util.Objects;

/**
 * 字幕文本格式。AI 字幕翻译支持的字幕容器格式及其解析器/写入器/扩展名/MIME 映射。
 */
public enum SubtitleFormat {

    SRT("srt", "application/x-subrip", new SrtSubtitleCueParser(), new SrtSubtitleCueWriter()),
    VTT("vtt", "text/vtt", new VttSubtitleCueParser(), new VttSubtitleCueWriter());

    private final String extension;
    private final String mimeType;
    private final SubtitleCueParser parser;
    private final SubtitleCueWriter writer;

    SubtitleFormat(String extension, String mimeType, SubtitleCueParser parser, SubtitleCueWriter writer) {
        this.extension = extension;
        this.mimeType = mimeType;
        this.parser = parser;
        this.writer = writer;
    }

    public String extension() {
        return extension;
    }

    public String mimeType() {
        return mimeType;
    }

    public SubtitleCueParser parser() {
        return parser;
    }

    public SubtitleCueWriter writer() {
        return writer;
    }

    /**
     * 根据文件扩展名和 MIME 判断格式；不支持则返回 {@code null}。
     */
    public static SubtitleFormat from(String name, String mimeType) {
        String lowerName = Objects.toString(name, "").toLowerCase(Locale.ROOT);
        String lowerMime = Objects.toString(mimeType, "").toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".srt") || lowerMime.contains("subrip")) return SRT;
        if (lowerName.endsWith(".vtt") || lowerMime.contains("vtt") || lowerMime.contains("webvtt")) return VTT;
        return null;
    }
}
