package com.git.amarradi.palatschinkencounter.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.io.IOException;
import java.io.StringReader;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public class ChangelogParserTest {

    private static List<ChangelogParser.Release> parse(String text) throws IOException {
        return ChangelogParser.parse(new StringReader(text));
    }

    @Test
    public void releasesWithDateAndEntries() throws IOException {
        List<ChangelogParser.Release> releases = parse(
                "## [2.1] - 2026-11-30\n\n* Neu: Countdowns\n* Farben\n\n## [2.0] - 2026-06-01\n- Material 3\n");
        assertEquals(2, releases.size());
        assertEquals("2.1", releases.get(0).version);
        assertEquals(LocalDate.of(2026, 11, 30), releases.get(0).date);
        assertEquals(Arrays.asList("Neu: Countdowns", "Farben"), releases.get(0).entries);
        assertEquals("2.0", releases.get(1).version);
        assertEquals(Arrays.asList("Material 3"), releases.get(1).entries);
    }

    @Test
    public void headingWithoutBracketsOrDate() throws IOException {
        ChangelogParser.Release release = parse("## 1.0.18\n* Theme folgt dem System").get(0);
        assertEquals("1.0.18", release.version);
        assertNull(release.date);
    }

    @Test
    public void invalidDate_isIgnored() throws IOException {
        assertNull(parse("## [2.2] - bald\n* x").get(0).date);
    }

    @Test
    public void plainLines_andTextBeforeTheFirstHeading_areKept() throws IOException {
        List<ChangelogParser.Release> releases = parse("Vorwort\n## [2.1]\nohne Stern\n");
        assertEquals("", releases.get(0).version);
        assertEquals(Arrays.asList("Vorwort"), releases.get(0).entries);
        assertEquals(Arrays.asList("ohne Stern"), releases.get(1).entries);
    }

    @Test
    public void emptyFile_hasNoReleases() throws IOException {
        assertEquals(0, parse("\n\n").size());
    }
}
