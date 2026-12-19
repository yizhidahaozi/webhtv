package com.fongmi.android.tv.subtitle.translate;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WebVTT 字幕解析器。
 * <p>
 * 支持标准 WebVTT 结构：可选的 BOM、{@code WEBVTT} 头、{@code NOTE}/{@code STYLE}/{@code REGION} 元数据块、
 * {@code 00:00:01.000 --> 00:00:02.000} 时间轴（毫秒用 {@code .} 分隔），以及时间轴行后可选的位置对齐设置。
 * 时间戳兼容小时数可省略的 {@code MM:SS.mmm} 形式，以及少数工具用 {@code ,} 分隔毫秒的形式。
 */
public final class VttSubtitleCueParser implements SubtitleCueParser {

    private static final Pattern HEADER = Pattern.compile("(?i)^\\s*WEBVTT(\\s+.*)?$");
    private static final Pattern TIMING = Pattern.compile(
            "(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})[.,](\\d{3})\\s*-->\\s*(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})[.,](\\d{3})[ \\t]*(.*)");

    @Override
    public List<SubtitleCue> parse(String text) {
        List<SubtitleCue> cues = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return cues;

        List<String> lines = splitLines(text);
        int cursor = 0;

        // 跳过 BOM
        if (!lines.isEmpty() && !lines.get(0).isEmpty() && lines.get(0).charAt(0) == '\uFEFF') {
            lines.set(0, lines.get(0).substring(1));
        }

        // 跳过 WEBVTT 头
        if (!lines.isEmpty() && HEADER.matcher(lines.get(0)).matches()) cursor++;

        int index = 1;
        while (cursor < lines.size()) {
            String line = lines.get(cursor);
            if (line.trim().isEmpty()) {
                cursor++;
                continue;
            }
            if (isMetadataHeader(line)) {
                cursor = skipMetadataBlock(lines, cursor);
                continue;
            }
            Matcher matcher = TIMING.matcher(line.trim());
            if (matcher.matches()) {
                long startMs = parseTimestamp(matcher, 1, 2, 3, 4);
                long endMs = parseTimestamp(matcher, 5, 6, 7, 8);
                cursor++;
                List<String> textLines = new ArrayList<>();
                while (cursor < lines.size() && !lines.get(cursor).trim().isEmpty()) {
                    textLines.add(lines.get(cursor));
                    cursor++;
                }
                while (!textLines.isEmpty() && textLines.get(textLines.size() - 1).trim().isEmpty()) {
                    textLines.remove(textLines.size() - 1);
                }
                if (!textLines.isEmpty()) {
                    cues.add(new SubtitleCue(index++, startMs, endMs, textLines));
                }
            } else {
                cursor++;
            }
        }
        return cues;
    }

    private static List<String> splitLines(String text) {
        List<String> lines = new ArrayList<>();
        String value = text.replace("\r\n", "\n").replace('\r', '\n');
        for (String line : value.split("\n", -1)) lines.add(line);
        return lines;
    }

    private static boolean isMetadataHeader(String line) {
        String value = line.trim().toUpperCase(LocaleHolder.LOCALE);
        return value.startsWith("NOTE") || value.startsWith("STYLE") || value.startsWith("REGION");
    }

    private static int skipMetadataBlock(List<String> lines, int cursor) {
        int next = cursor + 1;
        while (next < lines.size() && !lines.get(next).trim().isEmpty()) next++;
        return next;
    }

    private static long parseTimestamp(Matcher matcher, int hoursGroup, int minutesGroup, int secondsGroup, int millisGroup) {
        String hoursText = matcher.group(hoursGroup);
        long hours = hoursText == null ? 0L : Long.parseLong(hoursText);
        long minutes = Long.parseLong(matcher.group(minutesGroup));
        long seconds = Long.parseLong(matcher.group(secondsGroup));
        long millis = Long.parseLong(matcher.group(millisGroup));
        return (((hours * 60L) + minutes) * 60L + seconds) * 1000L + millis;
    }

    /** 避免在热路径反复 new Locale。 */
    private static final class LocaleHolder {
        private static final java.util.Locale LOCALE = java.util.Locale.ROOT;
    }
}
