package com.git.amarradi.palatschinkencounter;

import android.app.Activity;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.color.MaterialColors;

/**
 * From Android 15 (API 35) apps are drawn edge-to-edge and {@code android:statusBarColor}
 * is ignored, so the area behind the status bar shows the white window background.
 * This paints that area in the top app bar color instead.
 */
public final class StatusBarBackground {

    private StatusBarBackground() {
    }

    public static void apply(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return; // older versions still honour the theme's status bar color
        }
        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();

        View background = new View(activity);
        // The Material 3 top app bar is drawn in colorSurface.
        background.setBackgroundColor(MaterialColors.getColor(activity,
                com.google.android.material.R.attr.colorSurface, 0));
        decor.addView(background, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP));

        ViewCompat.setOnApplyWindowInsetsListener(background, (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp.height != top) {
                lp.height = top;
                v.setLayoutParams(lp);
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(background);

        // Dark icons on the light surface, light icons on the dark one.
        WindowCompat.getInsetsController(activity.getWindow(), decor)
                .setAppearanceLightStatusBars(activity.getResources().getBoolean(R.bool.light_system_bars));
    }
}
