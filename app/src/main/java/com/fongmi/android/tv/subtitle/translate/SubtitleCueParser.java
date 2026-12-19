package com.fongmi.android.tv.subtitle.translate;

import java.util.List;

/**
 * 字幕 cue 解析器。将某种字幕文本格式（SRT / VTT / ASS）解析为统一的 {@link SubtitleCue} 列表。
 * <p>
 * 实现必须是线程安全且无状态的（一次 {@link #parse} 不依赖上一次调用）。
 */
public interface SubtitleCueParser {

    /**
     * 解析字幕文本为 cue 列表。
     *
     * @param text 字幕文本（UTF-8）
     * @return 解析出的 cue 列表；无法解析的内容跳过，返回空列表表示没有有效 cue
     */
    List<SubtitleCue> parse(String text);
}
