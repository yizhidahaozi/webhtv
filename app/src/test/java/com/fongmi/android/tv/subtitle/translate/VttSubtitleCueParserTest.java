package com.fongmi.android.tv.subtitle.translate;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VttSubtitleCueParserTest {

    @Test
    public void parse_skipsHeaderAndMetadataAndKeepsCues() {
        String vtt = "WEBVTT\n"
                + "\n"
                + "NOTE this is a comment\n"
                + "that spans two lines\n"
                + "\n"
                + "00:00:01.200 --> 00:00:03.400\n"
                + "Hello there\n"
                + "General Kenobi\n"
                + "\n"
                + "00:00:04.000 --> 00:00:05.250 align:start\n"
                + "Next line\n";

        List<SubtitleCue> cues = new VttSubtitleCueParser().parse(vtt);

        assertEquals(2, cues.size());
        assertEquals(1200L, cues.get(0).getStartMs());
        assertEquals(3400L, cues.get(0).getEndMs());
        assertEquals(List.of("Hello there", "General Kenobi"), cues.get(0).getTextLines());
        assertEquals(4000L, cues.get(1).getStartMs());
        assertEquals(5250L, cues.get(1).getEndMs());
        assertEquals(List.of("Next line"), cues.get(1).getTextLines());
    }

    @Test
    public void parse_supportsShortHourlessTimestampAndCommaMillis() {
        String vtt = "WEBVTT\n\n"
                + "00:01.200 --> 00:03.400\n"
                + "one\n\n"
                + "00:04,000 --> 00:05,250\n"
                + "two\n";

        List<SubtitleCue> cues = new VttSubtitleCueParser().parse(vtt);

        assertEquals(2, cues.size());
        assertEquals(1200L, cues.get(0).getStartMs());
        assertEquals(3400L, cues.get(0).getEndMs());
        assertEquals(4000L, cues.get(1).getStartMs());
        assertEquals(5250L, cues.get(1).getEndMs());
    }

    @Test
    public void parse_skipsStyleAndRegionBlocks() {
        String vtt = "WEBVTT\n\n"
                + "STYLE\n"
                + "::cue { color: white; }\n"
                + "\n"
                + "REGION\n"
                + "id:fred\n"
                + "\n"
                + "00:00:01.000 --> 00:00:02.000\n"
                + "line\n";

        List<SubtitleCue> cues = new VttSubtitleCueParser().parse(vtt);

        assertEquals(1, cues.size());
        assertEquals(1000L, cues.get(0).getStartMs());
    }

    @Test
    public void parse_returnsEmptyForGarbage() {
        assertTrue(new VttSubtitleCueParser().parse("").isEmpty());
        assertTrue(new VttSubtitleCueParser().parse("WEBVTT\n\nnot a cue\n").isEmpty());
    }
}
