package com.git.amarradi.palatschinkencounter.activity;

import static android.content.Context.MODE_PRIVATE;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.longClick;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.data.AppPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** End-to-end flows on a real device / emulator. */
@RunWith(AndroidJUnit4.class)
public class AppFlowTest {

    private Context context;

    @Before
    public void clearData() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void countResetAndCancel() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.tv_counterstate)).check(matches(withText("0")));
            onView(withId(R.id.counter_text_button)).perform(click(), click(), click());
            onView(withId(R.id.tv_counterstate)).check(matches(withText("3")));

            // Long press -> dialog -> cancel keeps the counter
            onView(withId(R.id.tv_counterstate)).perform(longClick());
            onView(withText(R.string.cancel)).perform(click());
            onView(withId(R.id.tv_counterstate)).check(matches(withText("3")));

            // Long press -> dialog -> reset
            onView(withId(R.id.tv_counterstate)).perform(longClick());
            onView(withText(R.string.resetOK)).perform(click());
            onView(withId(R.id.tv_counterstate)).check(matches(withText("0")));

            // Undo
            onView(withText(R.string.undo)).perform(click());
            onView(withId(R.id.tv_counterstate)).check(matches(withText("3")));
        }
    }

    @Test
    public void navigateToRecipeFromDrawer() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withContentDescription(R.string.drawer_open)).perform(click());
            onView(withText(R.string.txt_menu_item_recipe)).perform(click());
            onView(withId(R.id.ingredients_tv))
                    .check(matches(withText(context.getResources().getQuantityString(R.plurals.pancake_ingredients, 1, 1))));
            onView(withId(R.id.increase)).perform(click());
            onView(withId(R.id.ingredients_tv))
                    .check(matches(withText(context.getResources().getQuantityString(R.plurals.pancake_ingredients, 2, 2))));
            onView(withId(R.id.decrease)).perform(click(), click());
            onView(withText(R.string.portionstoosmall)).check(matches(isDisplayed()));
            onView(withText(R.string.OK)).perform(click());
        }
    }

    @Test
    public void shareButton_doesNotCrash() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.counter_text_button)).perform(click());
            onView(withId(R.id.floatingActionButton)).perform(click());
        }
    }
}
