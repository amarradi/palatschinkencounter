package com.git.amarradi.palatschinkencounter.activity;

import static android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.adapter.RecyclerViewRecipeAdapter;
import com.git.amarradi.palatschinkencounter.dialog.NotificationDialog;
import com.git.amarradi.palatschinkencounter.models.RecipeModel;
import com.git.amarradi.palatschinkencounter.util.PageToolbar;
import com.git.amarradi.palatschinkencounter.util.StatusBarBackground;
import com.git.amarradi.palatschinkencounter.util.SystemBarInsets;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Locale;

public class RecipeActivity extends AppCompatActivity implements NotificationDialog.NotificationDialogListener{

    ArrayList<RecipeModel> ingredientsModels = new ArrayList<>();
    ArrayList<RecipeModel> preparationModels = new ArrayList<>();
    private static final int SCREEN_ORIENTATION_UNSPECIFIED = SCREEN_ORIENTATION_PORTRAIT;

    private int portions = 1;

    @SuppressLint({"ResourceAsColor", "StringFormatInvalid", "NotifyDataSetChanged"})
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTheme(R.style.Theme_Palatschinkencounter_NoActionBar);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe);
        PageToolbar.setUp(this);
        StatusBarBackground.apply(this);
        SystemBarInsets.apply(this);
        setRequestedOrientation(SCREEN_ORIENTATION_UNSPECIFIED);
        TextView ingredients;
        MaterialButton decrease;
        MaterialButton increase;

        ingredients = findViewById(R.id.ingredients_tv);
        ingredients.setText(getResources().getQuantityString(R.plurals.pancake_ingredients, portions, portions));

        RecyclerView recyclerView_Ingredients = findViewById(R.id.recyclerView_ingredients);

        setupRecipeModels(portions);

        RecyclerViewRecipeAdapter recylerViewIngredientsAdapter =
                new RecyclerViewRecipeAdapter(this, ingredientsModels);
        recyclerView_Ingredients.setAdapter(recylerViewIngredientsAdapter);
        recyclerView_Ingredients.setLayoutManager(new LinearLayoutManager(this));
        RecyclerView recyclerView_Preparation = findViewById(R.id.RecyclerView_preparation);

        setupPreparationModels(portions);

        RecyclerViewRecipeAdapter recylerViewPreparationAdapter =
                new RecyclerViewRecipeAdapter(this, preparationModels);
        recyclerView_Preparation.setNestedScrollingEnabled(false);
        recyclerView_Preparation.setAdapter(recylerViewPreparationAdapter);
        recyclerView_Preparation.setLayoutManager(new LinearLayoutManager(this));

        increase = findViewById(R.id.increase);
        increase.setOnClickListener(v -> {
            portions++;
            showPortions(ingredients, recylerViewIngredientsAdapter, recylerViewPreparationAdapter);
        });

        decrease = findViewById(R.id.decrease);
        decrease.setOnClickListener(v -> {
            if(portions>1){
                portions--;
                showPortions(ingredients, recylerViewIngredientsAdapter, recylerViewPreparationAdapter);
            } else{
                ingredients.setText(getResources().getQuantityString(R.plurals.pancake_ingredients, portions, portions));
                NotificationDialog notificationDialog = new NotificationDialog();
                notificationDialog.show(getSupportFragmentManager(),getResources().getString(R.string.notification));
            }
        });

    }

    /** Shows the header, ingredients and preparation steps for the current number of portions. */
    @SuppressLint("NotifyDataSetChanged")
    private void showPortions(TextView header, RecyclerView.Adapter<?> ingredientsAdapter,
                              RecyclerView.Adapter<?> preparationAdapter) {
        header.setText(getResources().getQuantityString(R.plurals.pancake_ingredients, portions, portions));
        ingredientsModels.clear();
        setupRecipeModels(portions);
        ingredientsAdapter.notifyDataSetChanged();
        preparationModels.clear();
        setupPreparationModels(portions);
        preparationAdapter.notifyDataSetChanged();
    }

    /** The ingredient lines, in the order of {@code R.array.Ingredients} (the amounts for one portion). */
    private static final int[] INGREDIENT_LINES = {
            R.plurals.ingredient_flour,
            R.plurals.ingredient_eggs,
            R.plurals.ingredient_milk,
            R.plurals.ingredient_water,
            R.plurals.ingredient_salt,
            R.plurals.ingredient_oil,
    };

    public void setupRecipeModels(int person) {
        Resources resources = getResources();
        int[] amounts = resources.getIntArray(R.array.Ingredients);
        for (int i = 0; i < INGREDIENT_LINES.length; i++) {
            int amount = amounts[i] * person;
            ingredientsModels.add(new RecipeModel(resources.getQuantityString(INGREDIENT_LINES[i], amount, amount)));
        }
    }

    /** The steps; the first one says how many pancakes the batter makes, scaled with the portions. */
    private void setupPreparationModels(int person) {
        Resources resources = getResources();
        int min = resources.getInteger(R.integer.pieces_min) * person;
        int max = resources.getInteger(R.integer.pieces_max) * person;
        for (String step : resources.getStringArray(R.array.preparation_array)) {
            preparationModels.add(new RecipeModel(String.format(Locale.getDefault(), step, min, max)));
        }
    }

    @Override
    public void onOKClicked() {

    }
}