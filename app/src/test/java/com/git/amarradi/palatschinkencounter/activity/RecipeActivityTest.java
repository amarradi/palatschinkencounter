package com.git.amarradi.palatschinkencounter.activity;

import static android.os.Looper.getMainLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class RecipeActivityTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    private String firstStep(RecipeActivity a) {
        return a.preparationModels.get(0).getRecipeLine();
    }

    private String header(RecipeActivity a) {
        return ((TextView) a.findViewById(R.id.ingredients_tv)).getText().toString();
    }

    @Test
    public void startsWithOnePortion() {
        try (ActivityScenario<RecipeActivity> s = ActivityScenario.launch(RecipeActivity.class)) {
            s.onActivity(a -> {
                assertEquals(context.getResources().getQuantityString(R.plurals.pancake_ingredients, 1, 1), header(a));
                assertEquals("Ingredients for 1 portion", header(a));
                assertEquals(6, a.ingredientsModels.size());
                assertEquals("1 pinch of salt", a.ingredientsModels.get(4).getRecipeLine());
                assertEquals("1 tablespoon of sunflower oil", a.ingredientsModels.get(5).getRecipeLine());
                assertTrue(firstStep(a), firstStep(a).endsWith("I can bake 5–6 pieces"));
                assertEquals("200 grams of wheat flour (Type 405)", a.ingredientsModels.get(0).getRecipeLine());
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
                assertEquals(context.getResources().getQuantityString(R.plurals.pancake_ingredients, 3, 3), header(a));
                assertEquals("Ingredients for 3 portions", header(a));
                assertEquals(6, a.ingredientsModels.size());
                assertEquals("600 grams of wheat flour (Type 405)", a.ingredientsModels.get(0).getRecipeLine());
                assertEquals("6 eggs", a.ingredientsModels.get(1).getRecipeLine());
                assertEquals("3 pinches of salt", a.ingredientsModels.get(4).getRecipeLine());
                assertEquals("3 tablespoons of sunflower oil", a.ingredientsModels.get(5).getRecipeLine());
                assertTrue(firstStep(a), firstStep(a).endsWith("I can bake 15–18 pieces"));
                RecyclerView steps = a.findViewById(R.id.RecyclerView_preparation);
                assertEquals(a.preparationModels.size(), steps.getAdapter().getItemCount());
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
                assertEquals(context.getResources().getQuantityString(R.plurals.pancake_ingredients, 1, 1), header(a));
                assertEquals("200 grams of wheat flour (Type 405)", a.ingredientsModels.get(0).getRecipeLine());
                assertTrue(firstStep(a), firstStep(a).endsWith("I can bake 5–6 pieces"));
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
                assertEquals(context.getResources().getQuantityString(R.plurals.pancake_ingredients, 1, 1), header(a));
                assertEquals(6, a.ingredientsModels.size());
            });
        }
    }

    @Test
    @Config(qualifiers = "de-rDE")
    public void german_usesPluralsForPortionsAndIngredients() {
        try (ActivityScenario<RecipeActivity> s = ActivityScenario.launch(RecipeActivity.class)) {
            s.onActivity(a -> {
                assertEquals("Zutaten für 1 Portion", header(a));
                assertEquals("1 Prise Salz", a.ingredientsModels.get(4).getRecipeLine());
                a.findViewById(R.id.increase).performClick();
                a.findViewById(R.id.increase).performClick();
                assertEquals("Zutaten für 3 Portionen", header(a));
                assertEquals("6 Eier", a.ingredientsModels.get(1).getRecipeLine());
                assertEquals("3 Prisen Salz", a.ingredientsModels.get(4).getRecipeLine());
                assertEquals("3 Esslöffel Sonnenblumenöl", a.ingredientsModels.get(5).getRecipeLine());
                assertTrue(firstStep(a), firstStep(a).endsWith("kann ich 15–18 Stück backen"));
            });
        }
    }
}
