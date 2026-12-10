package com.git.amarradi.palatschinkencounter.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads res/raw/changelog.txt, a small Markdown subset: "## [2.1] - 2026-11-30" starts a release,
 * "* text" (or "- text") is an entry. Other non-empty lines count as entries too, so nothing
 * written there gets lost.
 */
public final class ChangelogParser {

    private static final Pattern RELEASE = Pattern.compile("^##\\s*\\[?([^\\]\\s]+)]?\\s*(?:-\\s*(\\S+))?.*$");
    private static final Pattern ENTRY = Pattern.compile("^[*-]\\s+(.*)$");

    private ChangelogParser() {
    }

    public static final class Release {
        @NonNull
        public final String version;
        /** Null if the heading has no (valid) date. */
        @Nullable
        public final LocalDate date;
        @NonNull
        public final List<String> entries;

        Release(@NonNull String version, @Nullable LocalDate date, @NonNull List<String> entries) {
            this.version = version;
            this.date = date;
            this.entries = Collections.unmodifiableList(entries);
        }
    }

    @NonNull
    public static List<Release> parse(@NonNull Reader source) throws IOException {
        List<Release> releases = new ArrayList<>();
        String version = null;
        LocalDate date = null;
        List<String> entries = new ArrayList<>();
        BufferedReader reader = new BufferedReader(source);
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            Matcher release = RELEASE.matcher(line);
            if (release.matches()) {
                if (version != null || !entries.isEmpty()) {
                    releases.add(new Release(version == null ? "" : version, date, entries));
                }
                version = release.group(1);
                date = parseDate(release.group(2));
                entries = new ArrayList<>();
                continue;
            }
            Matcher entry = ENTRY.matcher(line);
            entries.add(entry.matches() ? entry.group(1).trim() : line);
        }
        if (version != null || !entries.isEmpty()) {
            releases.add(new Release(version == null ? "" : version, date, entries));
        }
        return releases;
    }

    @Nullable
    private static LocalDate parseDate(@Nullable String text) {
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
