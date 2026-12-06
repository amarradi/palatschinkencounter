package com.git.amarradi.palatschinkencounter.models;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.git.amarradi.palatschinkencounter.R;

/**
 * The colors a countdown card can have. Saved by {@link #key}; each color has a light and a
 * dark variant (values / values-night), so it fits both themes. {@link #DEFAULT} keeps the neutral look.
 */
public enum CountdownColor {
    DEFAULT("", 0, R.string.countdown_color_default),
    RED("red", R.color.countdown_red, R.string.countdown_color_red),
    ORANGE("orange", R.color.countdown_orange, R.string.countdown_color_orange),
    YELLOW("yellow", R.color.countdown_yellow, R.string.countdown_color_yellow),
    GREEN("green", R.color.countdown_green, R.string.countdown_color_green),
    TEAL("teal", R.color.countdown_teal, R.string.countdown_color_teal),
    BLUE("blue", R.color.countdown_blue, R.string.countdown_color_blue),
    PURPLE("purple", R.color.countdown_purple, R.string.countdown_color_purple),
    PINK("pink", R.color.countdown_pink, R.string.countdown_color_pink);

    @NonNull
    public final String key;
    @ColorRes
    public final int color;
    @StringRes
    public final int name;

    CountdownColor(@NonNull String key, @ColorRes int color, @StringRes int name) {
        this.key = key;
        this.color = color;
        this.name = name;
    }

    /** Unknown or missing keys fall back to {@link #DEFAULT}. */
    @NonNull
    public static CountdownColor of(@Nullable String key) {
        for (CountdownColor c : values()) {
            if (c.key.equals(key)) {
                return c;
            }
        }
        return DEFAULT;
    }
}
