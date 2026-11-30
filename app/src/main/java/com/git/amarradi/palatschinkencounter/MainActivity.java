package com.git.amarradi.palatschinkencounter;


import static android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
import static java.lang.String.format;
import static java.util.Objects.requireNonNull;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.splashscreen.SplashScreen;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceManager;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

public class MainActivity extends AppCompatActivity implements SharedPreferences.OnSharedPreferenceChangeListener, WipeDataDialog.WipeDialogListener {

    public static final String SHARED_PREFS = "sharedPrefs";
    public static final String COUNTER = "text";
    public static final String SAVEDATE = "date";
    public static final String DESIGN_MODE = "system";
    public static final String MAIN_MODE = "main_mode";
    public static final String MODE_PANCAKES = "pancakes";
    public static final String MODE_COUNTDOWN = "countdown";
    /** Set by the countdown notification: open the app on the countdown list. */
    public static final String EXTRA_SHOW_COUNTDOWNS = "show_countdowns";

    public static final String SCREENSHOT_PNG = "screenshot.png";
    private static final int SCREEN_ORIENTATION_UNSPECIFIED = SCREEN_ORIENTATION_PORTRAIT;
    private CoordinatorLayout coordinatorLayout;
    FloatingActionButton floatingActionButton;
    @SuppressLint("DefaultLocale")

    private int counter = 0;
    private TextView textView;
    private TextView tvSaveDate;
    private String saveDate;


    @SuppressLint("DefaultLocale")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_Palatschinkencounter);
        // Handle the splash screen transition.
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        requireNonNull(getSupportActionBar()).setDisplayShowHomeEnabled(true);
        Objects.requireNonNull(getSupportActionBar()).setLogo(R.mipmap.logo_psc_round);
        getSupportActionBar().setDisplayUseLogoEnabled(false);
        Typeface typeface = getResources().getFont(R.font.opensans_regular);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        StatusBarBackground.apply(this);
        SystemBarInsets.apply(this);
        setRequestedOrientation(SCREEN_ORIENTATION_UNSPECIFIED);
        floatingActionButton = findViewById(R.id.floatingActionButton);

        floatingActionButton.setOnClickListener(v -> {
            shareImage();
        });


        ImageButton counterTextButton = findViewById(R.id.counter_text_button);
        coordinatorLayout = findViewById(R.id.coordinatorLayout);

        textView = findViewById(R.id.tv_counterstate);
        TextView textView_start = findViewById(R.id.tv_startpage);
        textView.setTypeface(typeface);
        textView_start.setTypeface(typeface);
        
        tvSaveDate = findViewById(R.id.tv_saveDate);
        setupSharedPreferences();

        textView.setOnLongClickListener(v -> {
            deleteDialog();
            return false;
        });


        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        String themes = sharedPreferences.getString(DESIGN_MODE, "");
        changeTheme(themes);
        load_data();
        updateViews();

        counterTextButton.setOnClickListener(v -> {
            counter++;
            saveDate = setDate();
            textView.setText(String.format("%d", counter));
            tvSaveDate.setText(String.format(getResources().getString(R.string.last_count_date), saveDate));
            save_data();
        });
        load_data();
        updateViews();
        setupModeToggle();
        if (savedInstanceState == null) {
            askForNotifications();
        }
    }

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

    /** Countdowns notify when they are reached; Android 13+ asks the user once at the start. */
    private void askForNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /** Switch between counting pancakes and the date countdowns; the choice is remembered. */
    private void setupModeToggle() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        if (getIntent().getBooleanExtra(EXTRA_SHOW_COUNTDOWNS, false)) {
            sharedPreferences.edit().putString(MAIN_MODE, MODE_COUNTDOWN).apply();
        }
        boolean countdown = MODE_COUNTDOWN.equals(sharedPreferences.getString(MAIN_MODE, MODE_PANCAKES));
        MaterialButtonToggleGroup toggle = findViewById(R.id.mode_toggle);
        toggle.check(countdown ? R.id.mode_countdown : R.id.mode_pancakes);
        showMode(countdown);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            boolean showCountdown = checkedId == R.id.mode_countdown;
            sharedPreferences.edit()
                    .putString(MAIN_MODE, showCountdown ? MODE_COUNTDOWN : MODE_PANCAKES)
                    .apply();
            showMode(showCountdown);
        });
    }

    private void showMode(boolean countdown) {
        findViewById(R.id.pancake_view).setVisibility(countdown ? View.GONE : View.VISIBLE);
        floatingActionButton.setVisibility(countdown ? View.GONE : View.VISIBLE);

        FragmentManager fm = getSupportFragmentManager();
        Fragment fragment = fm.findFragmentByTag(CountdownFragment.TAG);
        FragmentTransaction transaction = fm.beginTransaction().setReorderingAllowed(true);
        if (fragment == null) {
            if (!countdown) {
                return; // created lazily the first time countdowns are shown
            }
            transaction.add(R.id.countdown_container, CountdownFragment.class, null, CountdownFragment.TAG);
        } else if (countdown) {
            transaction.show(fragment);
        } else {
            transaction.hide(fragment);
        }
        transaction.commitNow();
    }

    private String setDate() {
        SimpleDateFormat simpleDateFormat;
        simpleDateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMAN);
        return simpleDateFormat.format(new Date());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu, menu);
        return true;
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        if (item.getItemId() == R.id.item_setting) {
            Intent intentSetting = new Intent(this, SettingActivity.class);
            startActivity(intentSetting);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @SuppressLint({"StringFormatMatches", "ResourceType"})
    private void shareImage() {
        Resources resources = getResources();

        Snackbar snackbar = Snackbar.make(coordinatorLayout,
                resources.getString(R.string.ready_to_share),Snackbar.LENGTH_LONG);
        snackbar.show();

        ImageButton imageButton = findViewById(R.id.counter_text_button);
        imageButton.setVisibility(View.INVISIBLE);

        floatingActionButton.setVisibility(View.INVISIBLE);
        View view1 = getWindow().getDecorView().getRootView();
        Bitmap bitmap = getBitMapFromView(view1);
        imageButton.setVisibility(View.VISIBLE);
        floatingActionButton.setVisibility(View.VISIBLE);
        File cacheFile = new File(getCacheDir(), SCREENSHOT_PNG);
        String shareText = String.format(resources.getString(R.string.share_counter), counter);
        String chooserTitle = resources.getString(R.string.share_with);

        new Thread(() -> {
            try (OutputStream outputStream = Files.newOutputStream(cacheFile.toPath())) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            } catch (Exception e) {
                Log.e("MainActivity", "Could not write screenshot", e);
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                Uri contentUri = FileProvider.getUriForFile(MainActivity.this, getPackageName(), cacheFile);
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setDataAndType(contentUri, getContentResolver().getType(contentUri));
                shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(shareIntent, chooserTitle));
            });
        }).start();
    }

    private Bitmap getBitMapFromView(View view) {
        Bitmap bitmap;
        bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Drawable background = view.getBackground();
        background.draw(canvas);
        view.draw(canvas);
        return bitmap;
    }

    private void setupSharedPreferences() {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        sharedPreferences.registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals("theme")) {
            loadThemeFromPreference(sharedPreferences);
        }
    }

    private void loadThemeFromPreference(SharedPreferences sharedPreferences) {
        changeTheme(sharedPreferences.getString(getString(R.string.theme_key), getString(R.string.system_preference_option_value)));
    }

    private void changeTheme(String theme_value) {
        switch (theme_value) {
            case "lightmode": {
                Log.d("changeTheme", "changeTheme: "+theme_value);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString(DESIGN_MODE, theme_value);
                editor.apply();
                break;
            }
            case "darkmode": {
                Log.d("changeTheme", "changeTheme: "+theme_value);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString(DESIGN_MODE, theme_value);
                editor.apply();
                break;
            }
            case "system": {  Log.d("changeTheme", "changeTheme: "+theme_value);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString(DESIGN_MODE, theme_value);
                editor.apply();
                break;
            }
        }
    }

    public void deleteDialog() {
        WipeDataDialog dialog = new WipeDataDialog();
        dialog.show(getSupportFragmentManager(), "delete dialog");
    }

    public void save_data() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt(COUNTER, counter);
        editor.putString(SAVEDATE, saveDate);
        editor.apply();
    }

    public void load_data() {
        SharedPreferences sharedPreferences = getSharedPreferences(SHARED_PREFS, MODE_PRIVATE);
        counter = sharedPreferences.getInt(COUNTER, 0);
        saveDate = sharedPreferences.getString(SAVEDATE, "");

    }

    @SuppressLint("DefaultLocale")
    public void updateViews() {

        textView.setText(format("%d", counter));
        if (counter != 0 || tvSaveDate.getText()!= "" ) {
            tvSaveDate.setText(String.format(getResources().getString(R.string.last_count_date), saveDate));
        } else {
            tvSaveDate.setText("");
        }

    }

    public void reset_counter() {
        Resources resources = getResources();
        int undoCounter = counter;
        String undoSaveDate = saveDate;
        counter = 0;
        saveDate = "";
        tvSaveDate.setText("");
        updateViews();
        save_data();
        Snackbar snackbar = Snackbar.make(coordinatorLayout,resources.getString(R.string.reset),Snackbar.LENGTH_LONG);
        snackbar.setAction(resources.getString(R.string.undo), v -> {
            counter = undoCounter;
            saveDate = undoSaveDate;
            updateViews();
            save_data();
        });
        snackbar.show();
    }

    @Override
    public void onYesClicked() {
        reset_counter();
    }
}