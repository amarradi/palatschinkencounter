package com.git.amarradi.palatschinkencounter;

import static android.os.Looper.getMainLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.PreferenceManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class SettingsTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void themePreference_defaultsToFollowSystem() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
        PreferenceManager.setDefaultValues(context, R.xml.preferences, true);
        assertEquals("The theme setting should default to 'system' (as MainActivity does)",
                context.getString(R.string.system_preference_option_value),
                PreferenceManager.getDefaultSharedPreferences(context)
                        .getString(context.getString(R.string.theme_key), null));
    }

    @Test
    public void settingsScreen_opensAndShowsVersion() {
        try (ActivityScenario<SettingActivity> s = ActivityScenario.launch(SettingActivity.class)) {
            s.onActivity(a -> {
                shadowOf(getMainLooper()).idle();
                SettingsFragment f = (SettingsFragment) a.getSupportFragmentManager()
                        .findFragmentById(android.R.id.content);
                assertNotNull(f);
                Preference version = f.findPreference("version_preference");
                assertNotNull(version);
                assertEquals("Palatschinkencounter " + BuildConfig.VERSION_NAME, version.getTitle().toString());
            });
        }
    }

    @Test
    public void aboutAndChangelog_open() {
        ActivityScenario.launch(AboutActivity.class).close();
        ActivityScenario.launch(ChangelogActivity.class).close();
    }
}
