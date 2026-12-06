package com.git.amarradi.palatschinkencounter.activity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.text.method.LinkMovementMethod;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.git.amarradi.palatschinkencounter.BuildConfig;
import com.git.amarradi.palatschinkencounter.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class AboutActivityTest {

    @Test
    @Config(qualifiers = "de-rDE")
    public void countdownSection_quotesPsalm90() {
        try (ActivityScenario<AboutActivity> s = ActivityScenario.launch(AboutActivity.class)) {
            s.onActivity(a -> {
                assertEquals(
                        "„Lass uns begreifen, wie viel Zeit uns noch bleibt, damit Weisheit unser Wesen bestimmt.“",
                        ((TextView) a.findViewById(R.id.tv_countdown_verse)).getText().toString());
                String reflection = ((TextView) a.findViewById(R.id.tv_countdown_reflection)).getText().toString();
                assertTrue(reflection.startsWith("Wir zählen vieles im Leben"));
                assertTrue(reflection.endsWith("Was ist zwischen mir und Gott noch offen?"));
            });
        }
    }

    @Test
    public void showsVersion_andClickableGithubLink() {
        try (ActivityScenario<AboutActivity> s = ActivityScenario.launch(AboutActivity.class)) {
            s.onActivity(a -> {
                assertEquals("Version " + BuildConfig.VERSION_NAME,
                        ((TextView) a.findViewById(R.id.tvVersion)).getText().toString());
                TextView oss = a.findViewById(R.id.itsos);
                assertTrue(oss.getMovementMethod() instanceof LinkMovementMethod);
                assertTrue(oss.getText().toString().contains("GitHub"));
            });
        }
    }
}
