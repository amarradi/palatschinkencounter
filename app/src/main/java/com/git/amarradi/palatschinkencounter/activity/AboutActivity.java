package com.git.amarradi.palatschinkencounter.activity;

import static android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.git.amarradi.palatschinkencounter.BuildConfig;
import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.util.PageToolbar;
import com.git.amarradi.palatschinkencounter.util.StatusBarBackground;
import com.git.amarradi.palatschinkencounter.util.SystemBarInsets;

public class AboutActivity extends AppCompatActivity {

    private static final int SCREEN_ORIENTATION_UNSPECIFIED = SCREEN_ORIENTATION_PORTRAIT;

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        setTheme(R.style.Theme_Palatschinkencounter_NoActionBar);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        PageToolbar.setUp(this);
        StatusBarBackground.apply(this);
        SystemBarInsets.apply(this);
        setRequestedOrientation(SCREEN_ORIENTATION_UNSPECIFIED);

        TextView oss = findViewById(R.id.itsos);
        oss.setMovementMethod(LinkMovementMethod.getInstance());
        TextView appVersion = findViewById(R.id.tvVersion);
        appVersion.setText(getString(R.string.changelog_version, BuildConfig.VERSION_NAME));
    }

}
