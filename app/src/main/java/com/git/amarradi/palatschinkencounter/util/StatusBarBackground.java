package com.git.amarradi.palatschinkencounter.util;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.git.amarradi.palatschinkencounter.R;
import com.google.android.material.color.MaterialColors;

/**
 * From Android 15 (API 35) apps are drawn edge-to-edge and {@code android:statusBarColor}
 * is ignored, so the area behind the status bar shows the white window background.
 * This paints that area in the top app bar color instead.
 */
public final class StatusBarBackground {

    private StatusBarBackground() {
    }

    /** Paints the status bar area on top of the whole window. */
    public static void apply(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return; // older versions still honour the theme's status bar color
        }
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();

        View background = new View(activity);
        background.setBackgroundColor(surfaceColor(activity));
        decor.addView(background, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP));

        ViewCompat.setOnApplyWindowInsetsListener(background, (v, insets) -> {
            int top = statusBarHeight(insets);
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp.height != top) {
                lp.height = top;
                v.setLayoutParams(lp);
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(background);
        lightIcons(activity);
    }

    /**
     * Paints the status bar area as the background of {@code behind}, so its children are drawn
     * over it: a navigation drawer and its scrim then also cover the status bar.
     */
    public static void applyBehind(Activity activity, View behind) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return;
        }
        StripDrawable strip = new StripDrawable(surfaceColor(activity));
        behind.setBackground(strip);
        ViewCompat.setOnApplyWindowInsetsListener(behind, (v, insets) -> {
            strip.setHeight(statusBarHeight(insets));
            return insets;
        });
        ViewCompat.requestApplyInsets(behind);
        lightIcons(activity);
    }

    private static int surfaceColor(Activity activity) {
        // The Material 3 top app bar is drawn in colorSurface.
        return MaterialColors.getColor(activity, com.google.android.material.R.attr.colorSurface, 0);
    }

    private static int statusBarHeight(WindowInsetsCompat insets) {
        return insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
    }

    /** Dark icons on the light surface, light icons on the dark one. */
    private static void lightIcons(Activity activity) {
        WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView())
                .setAppearanceLightStatusBars(activity.getResources().getBoolean(R.bool.light_system_bars));
    }

    /** A band of one color along the top edge; the rest stays transparent. */
    @VisibleForTesting
    public static final class StripDrawable extends Drawable {
        private final Paint paint = new Paint();
        private int height;

        StripDrawable(int color) {
            paint.setColor(color);
        }

        void setHeight(int height) {
            if (this.height != height) {
                this.height = height;
                invalidateSelf();
            }
        }

        public int getHeight() {
            return height;
        }

        public int getColor() {
            return paint.getColor();
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            if (height > 0) {
                canvas.drawRect(getBounds().left, getBounds().top,
                        getBounds().right, getBounds().top + height, paint);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
