package com.git.amarradi.palatschinkencounter.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Typeface;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.BuildConfig;
import com.git.amarradi.palatschinkencounter.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class ChangelogActivityTest {

    @Test
    public void showsEachReleaseAsCard_withVersionDateAndEntries() {
        try (ActivityScenario<ChangelogActivity> s = ActivityScenario.launch(ChangelogActivity.class)) {
            s.onActivity(a -> {
                ViewGroup releases = a.findViewById(R.id.changelog_releases);
                assertTrue(releases.getChildCount() >= 1);
                // Changes since the last release come first, without a date.
                View latest = releases.getChildAt(0);
                assertEquals("Version Unreleased",
                        ((TextView) latest.findViewById(R.id.release_version)).getText().toString());
                assertEquals(View.VISIBLE, latest.findViewById(R.id.release_latest).getVisibility());
                assertEquals("", ((TextView) latest.findViewById(R.id.release_date)).getText().toString());
                ViewGroup entries = latest.findViewById(R.id.release_entries);
                assertEquals(4, entries.getChildCount());
                View released = releases.getChildAt(1);
                assertEquals("Version " + BuildConfig.VERSION_NAME,
                        ((TextView) released.findViewById(R.id.release_version)).getText().toString());
                assertEquals("06.12.2026", ((TextView) released.findViewById(R.id.release_date)).getText().toString());
                assertEquals(View.GONE, released.findViewById(R.id.release_latest).getVisibility());
                assertEquals("The older releases follow", 6, releases.getChildCount());
                String first = ((TextView) entries.getChildAt(0).findViewById(R.id.entry_text)).getText().toString();
                assertFalse("No Markdown markers", first.startsWith("*"));
            });
        }
    }

    @Test
    public void isInEnglish_byDefault() {
        try (ActivityScenario<ChangelogActivity> s = ActivityScenario.launch(ChangelogActivity.class)) {
            s.onActivity(a -> assertEquals("Technical change so that F-Droid can build the app", entry(a, 2, 0)));
        }
    }

    @Test
    @Config(qualifiers = "de-rAT")
    public void isInGerman_inEveryGermanSpeakingCountry() {
        try (ActivityScenario<ChangelogActivity> s = ActivityScenario.launch(ChangelogActivity.class)) {
            s.onActivity(a -> {
                assertEquals("Technische Anpassung, damit die App auf F-Droid gebaut werden kann", entry(a, 2, 0));
                assertEquals("The app's texts too", "Erlauben", a.getString(R.string.countdown_notifications_allow));
            });
        }
    }

    private static String entry(ChangelogActivity a, int release, int index) {
        ViewGroup entries = ((ViewGroup) a.findViewById(R.id.changelog_releases)).getChildAt(release)
                .findViewById(R.id.release_entries);
        return ((TextView) entries.getChildAt(index).findViewById(R.id.entry_text)).getText().toString();
    }

    @Test
    public void shortLabelBeforeColon_isBold() {
        Spanned text = (Spanned) ChangelogActivity.withBoldLabel("Neu: Countdowns");
        StyleSpan[] spans = text.getSpans(0, text.length(), StyleSpan.class);
        assertEquals(1, spans.length);
        assertEquals(Typeface.BOLD, spans[0].getStyle());
        assertEquals(4, text.getSpanEnd(spans[0]));
        assertFalse(ChangelogActivity.withBoldLabel("Die Uhrzeit ist optional – ohne Haken bei: x") instanceof Spanned);
    }
}
