package com.git.amarradi.palatschinkencounter;

import static android.content.Context.MODE_PRIVATE;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.longClick;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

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
        context.getSharedPreferences(MainActivity.SHARED_PREFS, MODE_PRIVATE).edit().clear().commit();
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
    public void navigateToSettingsAndRecipe() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.item_setting)).perform(click());
            // Category and preference share the title, so tap the unique summary
            onView(withText(R.string.recipe_summary)).perform(click());
            onView(withId(R.id.ingredients_tv))
                    .check(matches(withText(context.getString(R.string.pancake_ingredients, 1))));
            onView(withId(R.id.increase)).perform(click());
            onView(withId(R.id.ingredients_tv))
                    .check(matches(withText(context.getString(R.string.pancake_ingredients, 2))));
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
