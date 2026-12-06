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
                View latest = releases.getChildAt(0);
                assertEquals("Version " + BuildConfig.VERSION_NAME,
                        ((TextView) latest.findViewById(R.id.release_version)).getText().toString());
                assertEquals(View.VISIBLE, latest.findViewById(R.id.release_latest).getVisibility());
                assertEquals("06.12.2026", ((TextView) latest.findViewById(R.id.release_date)).getText().toString());
                ViewGroup entries = latest.findViewById(R.id.release_entries);
                assertEquals(4, entries.getChildCount());
                assertEquals("The older releases follow", 5, releases.getChildCount());
                assertEquals(View.GONE, releases.getChildAt(1).findViewById(R.id.release_latest).getVisibility());
                String first = ((TextView) entries.getChildAt(0).findViewById(R.id.entry_text)).getText().toString();
                assertFalse("No Markdown markers", first.startsWith("*"));
            });
        }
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
