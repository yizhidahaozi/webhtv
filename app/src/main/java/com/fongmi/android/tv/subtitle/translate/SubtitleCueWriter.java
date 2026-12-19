package com.fongmi.android.tv.subtitle.translate;

import java.util.List;

/**
 * 字幕 cue 写入器。将统一的 {@link SubtitleCue} 列表序列化为某种字幕文本格式（SRT / VTT / ASS）。
 * <p>
 * 实现必须是线程安全且无状态的。
 */
public interface SubtitleCueWriter {

    /**
     * 将 cue 列表序列化为字幕文本。
     *
     * @param cues cue 列表
     * @return 字幕文本；空列表返回空字符串
     */
    String write(List<SubtitleCue> cues);
}
