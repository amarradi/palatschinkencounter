package com.git.amarradi.palatschinkencounter.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.activity.AboutActivity;
import com.git.amarradi.palatschinkencounter.activity.ChangelogActivity;
import com.git.amarradi.palatschinkencounter.activity.RecipeActivity;
import com.google.android.material.appbar.MaterialToolbar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

/** Recipe, about and changelog use their own MaterialToolbar with a back arrow. */
@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class PageToolbarTest {

    @Test
    public void recipe() {
        check(RecipeActivity.class, R.string.txt_menu_item_recipe);
    }

    @Test
    public void about() {
        check(AboutActivity.class, R.string.about);
    }

    @Test
    public void changelog() {
        check(ChangelogActivity.class, R.string.changelogActivity);
    }

    private static <A extends AppCompatActivity> void check(Class<A> activity, int title) {
        try (ActivityScenario<A> s = ActivityScenario.launch(activity)) {
            s.onActivity(a -> {
                assertNull("No window action bar besides the toolbar", a.getSupportActionBar());
                MaterialToolbar toolbar = a.findViewById(R.id.toolbar);
                assertEquals(a.getString(title), String.valueOf(toolbar.getTitle()));
                assertNotNull("Back arrow", toolbar.getNavigationIcon());
                assertEquals(a.getString(R.string.navigate_up),
                        String.valueOf(toolbar.getNavigationContentDescription()));

                View back = null;
                for (int i = 0; i < toolbar.getChildCount(); i++) {
                    View child = toolbar.getChildAt(i);
                    if (a.getString(R.string.navigate_up).contentEquals(
                            String.valueOf(child.getContentDescription()))) {
                        back = child;
                    }
                }
                assertNotNull(back);
                back.performClick();
                assertTrue("Back arrow leaves the screen", a.isFinishing());
            });
        }
    }
}
