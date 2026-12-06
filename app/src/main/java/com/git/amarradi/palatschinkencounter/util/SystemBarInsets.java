package com.git.amarradi.palatschinkencounter.util;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * From Android 15 (API 35) apps are drawn edge-to-edge, so content can end up behind the
 * navigation bar or display cutouts. This pads a view by those insets, on top of its own padding.
 */
public final class SystemBarInsets {

    private SystemBarInsets() {
    }

    /** Pads the root view of the activity's layout. Call after {@code setContentView}. */
    public static void apply(Activity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content != null && content.getChildCount() > 0) {
            apply(content.getChildAt(0));
        }
    }

    public static void apply(View view) {
        final int left = view.getPaddingLeft();
        final int top = view.getPaddingTop();
        final int right = view.getPaddingRight();
        final int bottom = view.getPaddingBottom();

        // Scrolling content may pass under the bars but can still be scrolled fully into view.
        if (view instanceof ViewGroup) {
            ((ViewGroup) view).setClipToPadding(false);
        }

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left + insets.left, top + insets.top,
                    right + insets.right, bottom + insets.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
