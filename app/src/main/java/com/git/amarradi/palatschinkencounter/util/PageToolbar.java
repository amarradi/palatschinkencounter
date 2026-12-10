package com.git.amarradi.palatschinkencounter.util;

import androidx.appcompat.app.AppCompatActivity;

import com.git.amarradi.palatschinkencounter.R;
import com.google.android.material.appbar.MaterialToolbar;

/**
 * The secondary screens (recipe, about, changelog) bring their own MaterialToolbar instead of
 * the window's action bar: titled with the activity label, with a back arrow.
 */
public final class PageToolbar {

    private PageToolbar() {
    }

    /** Call after {@code setContentView}; the layout needs a toolbar with id {@code toolbar}. */
    public static void setUp(AppCompatActivity activity) {
        MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
        toolbar.setTitle(activity.getTitle());
        toolbar.setNavigationOnClickListener(v -> activity.getOnBackPressedDispatcher().onBackPressed());
    }
}
