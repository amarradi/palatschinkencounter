package com.git.amarradi.palatschinkencounter.activity;

import static android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
import static java.lang.String.format;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.git.amarradi.palatschinkencounter.BuildConfig;
import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.data.AppPreferences;
import com.git.amarradi.palatschinkencounter.data.PancakeCounter;
import com.git.amarradi.palatschinkencounter.data.PancakeCounterStore;
import com.git.amarradi.palatschinkencounter.dialog.WipeDataDialog;
import com.git.amarradi.palatschinkencounter.fragment.CountdownFragment;
import com.git.amarradi.palatschinkencounter.notification.CountdownAlarms;
import com.git.amarradi.palatschinkencounter.util.StatusBarBackground;
import com.git.amarradi.palatschinkencounter.util.SystemBarInsets;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements WipeDataDialog.WipeDialogListener {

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
    private DrawerLayout drawerLayout;
    private boolean countdownMode;
    private ActionBarDrawerToggle drawerToggle;
    private String saveDate;


    @SuppressLint("DefaultLocale")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Handle the splash screen transition. It applies its post-splash theme, so the
        // main screen's own theme (toolbar instead of action bar) is set afterwards.
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        setTheme(R.style.Theme_Palatschinkencounter_NoActionBar);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setSupportActionBar(findViewById(R.id.toolbar));
        setTitle(R.string.app_name);
        StatusBarBackground.applyBehind(this, findViewById(R.id.drawer_layout));
        setRequestedOrientation(SCREEN_ORIENTATION_UNSPECIFIED);
        floatingActionButton = findViewById(R.id.floatingActionButton);

        floatingActionButton.setOnClickListener(v -> {
            shareImage();
        });


        ImageButton counterTextButton = findViewById(R.id.counter_text_button);
        coordinatorLayout = findViewById(R.id.coordinatorLayout);
        // DrawerLayout ignores its own padding, so the content below it keeps clear of the
        // status and navigation bars; the drawer handles its insets itself.
        SystemBarInsets.apply(coordinatorLayout);

        textView = findViewById(R.id.tv_counterstate);
        
        tvSaveDate = findViewById(R.id.tv_saveDate);

        textView.setOnLongClickListener(v -> {
            deleteDialog();
            return false;
        });


        SharedPreferences sharedPreferences = getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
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
        setupNavigation();
        if (savedInstanceState == null) {
            askForNotifications();
            // Taking "Alarms and reminders" away stops the app and deletes its exact alarms, with
            // no broadcast to set them again; so they are set again whenever the app starts.
            CountdownAlarms.rescheduleAll(this);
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

    /**
     * The navigation drawer switches between counting pancakes and the date countdowns;
     * the choice is remembered.
     */
    private void setupNavigation() {
        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        drawerToggle = new ActionBarDrawerToggle(this, drawerLayout,
                findViewById(R.id.toolbar), R.string.drawer_open, R.string.drawer_close);
        drawerLayout.addDrawerListener(drawerToggle);
        drawerToggle.syncState();

        // Back closes an open drawer before it leaves the app.
        OnBackPressedCallback closeDrawer = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                drawerLayout.closeDrawer(GravityCompat.START);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, closeDrawer);
        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                closeDrawer.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                closeDrawer.setEnabled(false);
            }
        });

        SharedPreferences sharedPreferences = getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
        if (getIntent().getBooleanExtra(EXTRA_SHOW_COUNTDOWNS, false)) {
            sharedPreferences.edit().putString(MAIN_MODE, MODE_COUNTDOWN).apply();
        }
        boolean countdown = MODE_COUNTDOWN.equals(sharedPreferences.getString(MAIN_MODE, MODE_PANCAKES));
        navigationView.setCheckedItem(countdown ? R.id.nav_countdowns : R.id.nav_pancakes);
        showMode(countdown);
        TextView version = navigationView.getHeaderView(0).findViewById(R.id.nav_header_version);
        version.setText(getString(R.string.nav_version, BuildConfig.VERSION_NAME));
        keepHeaderBelowStatusBar(navigationView.getHeaderView(0));

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            boolean isMode = id == R.id.nav_pancakes || id == R.id.nav_countdowns;
            if (isMode) {
                boolean showCountdown = id == R.id.nav_countdowns;
                sharedPreferences.edit()
                        .putString(MAIN_MODE, showCountdown ? MODE_COUNTDOWN : MODE_PANCAKES)
                        .apply();
                navigationView.setCheckedItem(item);
                showMode(showCountdown);
            } else if (id == R.id.nav_theme) {
                showThemeDialog();
            } else if (id == R.id.nav_recipe) {
                startActivity(new Intent(this, RecipeActivity.class));
            } else if (id == R.id.nav_feedback) {
                sendFeedback();
            } else if (id == R.id.nav_about) {
                startActivity(new Intent(this, AboutActivity.class));
            } else if (id == R.id.nav_changelog) {
                startActivity(new Intent(this, ChangelogActivity.class));
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            // Only the two modes stay highlighted; the other entries are actions.
            return isMode;
        });
    }

    /**
     * Edge-to-edge (Android 15+) lets the drawer reach behind the status bar. NavigationView
     * passes the insets on to its header but does not pad it, so the header would be cut off.
     */
    private static void keepHeaderBelowStatusBar(View header) {
        final int top = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(header, (v, windowInsets) -> {
            int inset = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()
                    | WindowInsetsCompat.Type.displayCutout()).top;
            v.setPadding(v.getPaddingLeft(), top + inset, v.getPaddingRight(), v.getPaddingBottom());
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(header);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (countdownMode) {
            getMenuInflater().inflate(R.menu.menu_countdown, menu);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_countdown_info) {
            showCountdownInfo();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Explains how countdowns work; opened with the info button over the countdowns. */
    @VisibleForTesting
    AlertDialog showCountdownInfo() {
        return new MaterialAlertDialogBuilder(this)
                .setIcon(R.drawable.outline_hourglass_24)
                .setTitle(R.string.countdown_info)
                .setMessage(R.string.countdowns_about)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** Light, dark or follow the system; applied immediately and remembered. */
    private void showThemeDialog() {
        String[] values = {
                getString(R.string.system_preference_option_value),
                getString(R.string.lightmode_preference_option_value),
                getString(R.string.darkmode_preference_option_value)};
        String current = getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE)
                .getString(DESIGN_MODE, values[0]);
        int checked = Math.max(0, Arrays.asList(values).indexOf(current));
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.theme_preference)
                .setSingleChoiceItems(R.array.design_mode_preference_key, checked, (dialog, which) -> {
                    dialog.dismiss();
                    changeTheme(values[which]);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void sendFeedback() {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{"radischm@gmail.com"});
        intent.putExtra(Intent.EXTRA_SUBJECT, "Feedback");
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Snackbar.make(coordinatorLayout, R.string.no_mail_app, Snackbar.LENGTH_LONG).show();
        }
    }

    private void showMode(boolean countdown) {
        countdownMode = countdown;
        invalidateOptionsMenu(); // the info button belongs to the countdowns only
        // The toolbar names the screen: the app name over the pancakes, "Countdown" over the countdowns.
        // Activity.setTitle() is ignored once the toolbar has a title of its own (app:title).
        getSupportActionBar().setTitle(countdown ? R.string.countdown_screen_title : R.string.app_name);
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

    private void changeTheme(String theme_value) {
        switch (theme_value) {
            case "lightmode": {
                Log.d("changeTheme", "changeTheme: "+theme_value);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                SharedPreferences sharedPreferences = getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString(DESIGN_MODE, theme_value);
                editor.apply();
                break;
            }
            case "darkmode": {
                Log.d("changeTheme", "changeTheme: "+theme_value);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                SharedPreferences sharedPreferences = getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putString(DESIGN_MODE, theme_value);
                editor.apply();
                break;
            }
            case "system": {  Log.d("changeTheme", "changeTheme: "+theme_value);
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                SharedPreferences sharedPreferences = getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE);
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
        new PancakeCounterStore(this).save(counter, saveDate != null ? saveDate : "");
    }

    public void load_data() {
        PancakeCounter stored = new PancakeCounterStore(this).load();
        counter = stored.count;
        saveDate = stored.lastCountDate;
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