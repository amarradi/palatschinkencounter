package com.git.amarradi.palatschinkencounter;

import static android.os.Looper.getMainLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class RecipeActivityTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    private String header(RecipeActivity a) {
        return ((TextView) a.findViewById(R.id.ingredients_tv)).getText().toString();
    }

    @Test
    public void startsWithOnePortion() {
        try (ActivityScenario<RecipeActivity> s = ActivityScenario.launch(RecipeActivity.class)) {
            s.onActivity(a -> {
                assertEquals(context.getString(R.string.pancake_ingredients, 1), header(a));
                assertEquals(6, a.ingredientsModels.size());
                assertEquals("200 Gramm of wheat flour (Type 405)", a.ingredientsModels.get(0).getRecipeLine());
                assertEquals(context.getResources().getStringArray(R.array.preparation_array).length,
                        a.preparationModels.size());
            });
        }
    }

    @Test
    public void increase_scalesIngredients() {
        try (ActivityScenario<RecipeActivity> s = ActivityScenario.launch(RecipeActivity.class)) {
            s.onActivity(a -> {
                a.findViewById(R.id.increase).performClick();
                a.findViewById(R.id.increase).performClick();
                assertEquals(context.getString(R.string.pancake_ingredients, 3), header(a));
                assertEquals(6, a.ingredientsModels.size());
                assertEquals("600 Gramm of wheat flour (Type 405)", a.ingredientsModels.get(0).getRecipeLine());
                assertEquals("6 eggs", a.ingredientsModels.get(1).getRecipeLine());
                RecyclerView rv = a.findViewById(R.id.recyclerView_ingredients);
                assertEquals(6, rv.getAdapter().getItemCount());
            });
        }
    }

    @Test
    public void decrease_goesBackDown() {
        try (ActivityScenario<RecipeActivity> s = ActivityScenario.launch(RecipeActivity.class)) {
            s.onActivity(a -> {
                a.findViewById(R.id.increase).performClick();
                a.findViewById(R.id.decrease).performClick();
                assertEquals(context.getString(R.string.pancake_ingredients, 1), header(a));
                assertEquals("200 Gramm of wheat flour (Type 405)", a.ingredientsModels.get(0).getRecipeLine());
            });
        }
    }

    @Test
    public void decreaseBelowOne_showsHintAndStaysAtOne() {
        try (ActivityScenario<RecipeActivity> s = ActivityScenario.launch(RecipeActivity.class)) {
            s.onActivity(a -> {
                a.findViewById(R.id.decrease).performClick();
                shadowOf(getMainLooper()).idle();
                assertNotNull(a.getSupportFragmentManager()
                        .findFragmentByTag(context.getString(R.string.notification)));
                assertEquals(context.getString(R.string.pancake_ingredients, 1), header(a));
                assertEquals(6, a.ingredientsModels.size());
            });
        }
    }
}
