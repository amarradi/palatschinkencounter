package com.git.amarradi.palatschinkencounter.activity;

import static android.content.Context.MODE_PRIVATE;
import static android.os.Looper.getMainLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.BuildConfig;
import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.data.AppPreferences;
import com.git.amarradi.palatschinkencounter.util.StatusBarBackground;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/** The former settings screen now lives in the navigation drawer. */
@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class NavigationDrawerTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Before
    public void clearData() {
        context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void toolbar_hasNoOptionsMenu() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> assertEquals(0,
                    ((MaterialToolbar) a.findViewById(R.id.toolbar)).getMenu().size()));
        }
    }

    @Test
    public void toolbar_staysBelowStatusBar() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                        .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 63, 0, 42))
                        .build();
                ViewCompat.dispatchApplyWindowInsets(a.findViewById(R.id.drawer_layout), insets);
                View content = a.findViewById(R.id.coordinatorLayout);
                assertEquals(63, content.getPaddingTop());
                assertEquals(42, content.getPaddingBottom());
            });
        }
    }

    @Test
    public void header_staysBelowStatusBar() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View header = navigation(a).getHeaderView(0);
                int top = Math.round(24 * a.getResources().getDisplayMetrics().density);
                WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 63, 0, 0))
                        .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 42))
                        .build();
                ViewCompat.dispatchApplyWindowInsets(a.findViewById(R.id.drawer_layout), insets);
                assertEquals(top + 63, header.getPaddingTop());
            });
        }
    }

    @Test
    @Config(sdk = 35)
    public void statusBarStrip_isDrawnBehindTheDrawer() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                View drawer = a.findViewById(R.id.drawer_layout);
                WindowInsetsCompat insets = new WindowInsetsCompat.Builder()
                        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 63, 0, 0))
                        .build();
                ViewCompat.dispatchApplyWindowInsets(drawer, insets);
                // Painted as the DrawerLayout's own background, so the drawer and scrim cover it.
                StatusBarBackground.StripDrawable strip =
                        (StatusBarBackground.StripDrawable) drawer.getBackground();
                assertEquals(63, strip.getHeight());
                // No overlay above the drawer in the window decor.
                ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
                assertEquals(1, decor.getChildCount());
            });
        }
    }

    @Test
    public void header_showsVersion() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                TextView version = navigation(a).getHeaderView(0).findViewById(R.id.nav_header_version);
                assertEquals("Version " + BuildConfig.VERSION_NAME, version.getText().toString());
            });
        }
    }

    @Test
    public void entries_openTheirScreens_withoutStayingSelected() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                assertStarts(a, R.id.nav_recipe, RecipeActivity.class);
                assertStarts(a, R.id.nav_about, AboutActivity.class);
                assertStarts(a, R.id.nav_changelog, ChangelogActivity.class);
                assertEquals("The current mode stays highlighted",
                        R.id.nav_pancakes, navigation(a).getCheckedItem().getItemId());

                click(a, R.id.nav_feedback);
                Intent mail = shadowOf(a).getNextStartedActivity();
                assertEquals(Intent.ACTION_SENDTO, mail.getAction());
                assertEquals("mailto:", mail.getDataString());
            });
        }
    }

    @Test
    public void themeDialog_appliesAndRemembersChoice() {
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            s.onActivity(a -> {
                click(a, R.id.nav_theme);
                AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
                assertNotNull(dialog);
                ListView list = dialog.getListView();
                assertEquals("Follow system is preselected", 0, list.getCheckedItemPosition());
                list.performItemClick(list.getChildAt(2), 2, list.getItemIdAtPosition(2));
                shadowOf(getMainLooper()).idle();
            });
        }
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, AppCompatDelegate.getDefaultNightMode());
        assertEquals("darkmode", context.getSharedPreferences(AppPreferences.NAME, MODE_PRIVATE)
                .getString(MainActivity.DESIGN_MODE, null));
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    @Test
    public void aboutAndChangelog_open() {
        ActivityScenario.launch(AboutActivity.class).close();
        ActivityScenario.launch(ChangelogActivity.class).close();
    }

    private static void assertStarts(MainActivity a, int itemId, Class<?> activity) {
        click(a, itemId);
        Intent started = shadowOf(a).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(activity.getName(), started.getComponent().getClassName());
    }

    private static void click(MainActivity a, int itemId) {
        // Drop what was started before (e.g. the notification permission request at launch).
        while (shadowOf(a).getNextStartedActivity() != null) {
        }
        navigation(a).getMenu().performIdentifierAction(itemId, 0);
        shadowOf(getMainLooper()).idle();
    }

    private static NavigationView navigation(MainActivity a) {
        return a.findViewById(R.id.nav_view);
    }
}
