package com.fongmi.android.tv.subtitle.translate;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VttSubtitleCueWriterTest {

    @Test
    public void write_outputsWebvttHeaderAndDotMillisTimestamps() {
        List<SubtitleCue> cues = List.of(
                new SubtitleCue(1, 1200L, 3400L, List.of("你好", "将军")),
                new SubtitleCue(2, 4000L, 5250L, List.of("下一句"))
        );

        String text = new VttSubtitleCueWriter().write(cues);

        assertTrue(text.startsWith("WEBVTT\n\n"));
        assertEquals("WEBVTT\n"
                + "\n"
                + "00:00:01.200 --> 00:00:03.400\n"
                + "你好\n"
                + "将军\n"
                + "\n"
                + "00:00:04.000 --> 00:00:05.250\n"
                + "下一句\n"
                + "\n", text);
    }

    @Test
    public void write_emptyCuesKeepsHeaderOnly() {
        assertEquals("WEBVTT\n\n", new VttSubtitleCueWriter().write(List.of()));
    }
}
