package com.git.amarradi.palatschinkencounter.activity;

import static android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.AppCompatActivity;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.util.ChangelogParser;
import com.git.amarradi.palatschinkencounter.util.PageToolbar;
import com.git.amarradi.palatschinkencounter.util.StatusBarBackground;
import com.git.amarradi.palatschinkencounter.util.SystemBarInsets;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Shows res/raw/changelog.txt as one card per release, newest first as written in the file. */
public class ChangelogActivity extends AppCompatActivity {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.GERMAN);
    /** "Neu: Countdowns …" – a short label before a colon is set in bold. */
    private static final int MAX_LABEL_LENGTH = 16;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_Palatschinkencounter_NoActionBar);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_changelog);
        PageToolbar.setUp(this);
        StatusBarBackground.apply(this);
        SystemBarInsets.apply(this);
        setRequestedOrientation(SCREEN_ORIENTATION_PORTRAIT);

        // June is the app's birthday.
        boolean june = Calendar.getInstance().get(Calendar.MONTH) == Calendar.JUNE;
        findViewById(R.id.birthday).setVisibility(june ? View.VISIBLE : View.GONE);

        showReleases(findViewById(R.id.changelog_releases), readChangelog());
    }

    private List<ChangelogParser.Release> readChangelog() {
        try (Reader reader = new InputStreamReader(
                getResources().openRawResource(R.raw.changelog), StandardCharsets.UTF_8)) {
            return ChangelogParser.parse(reader);
        } catch (IOException e) {
            Log.e("ChangelogActivity", "Could not read the changelog", e);
            return Collections.emptyList();
        }
    }

    private void showReleases(ViewGroup container, List<ChangelogParser.Release> releases) {
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < releases.size(); i++) {
            ChangelogParser.Release release = releases.get(i);
            View card = inflater.inflate(R.layout.item_changelog_release, container, false);
            TextView version = card.findViewById(R.id.release_version);
            if (release.version.isEmpty()) {
                version.setVisibility(View.GONE);
            } else {
                version.setText(getString(R.string.changelog_version, release.version));
            }
            card.findViewById(R.id.release_latest).setVisibility(i == 0 ? View.VISIBLE : View.GONE);
            ((TextView) card.findViewById(R.id.release_date))
                    .setText(release.date == null ? "" : DATE.format(release.date));

            ViewGroup entries = card.findViewById(R.id.release_entries);
            for (String entry : release.entries) {
                View row = inflater.inflate(R.layout.item_changelog_entry, entries, false);
                ((TextView) row.findViewById(R.id.entry_text)).setText(withBoldLabel(entry));
                entries.addView(row);
            }
            container.addView(card);
        }
    }

    @VisibleForTesting
    static CharSequence withBoldLabel(String entry) {
        int colon = entry.indexOf(": ");
        if (colon <= 0 || colon > MAX_LABEL_LENGTH) {
            return entry;
        }
        SpannableString text = new SpannableString(entry);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, colon + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }
}
