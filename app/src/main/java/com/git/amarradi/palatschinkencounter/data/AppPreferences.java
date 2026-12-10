package com.git.amarradi.palatschinkencounter.data;

/**
 * The shared preferences of the app. They hold the settings (theme, last screen); up to 2.2 they
 * also held the data that {@link LegacyPreferences} moves into the database.
 */
public final class AppPreferences {

    /** The file name; kept as it is, so the settings of earlier versions are found. */
    public static final String NAME = "sharedPrefs";

    private AppPreferences() {
    }
}
