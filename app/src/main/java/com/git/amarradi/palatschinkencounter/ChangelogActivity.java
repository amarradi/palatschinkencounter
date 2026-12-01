package com.git.amarradi.palatschinkencounter;

import static android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Calendar;

public class ChangelogActivity extends AppCompatActivity {
    private static final int SCREEN_ORIENTATION_UNSPECIFIED = SCREEN_ORIENTATION_PORTRAIT;
    TextView tv_changelog, et_changelog;
    ImageView birthday;

    Calendar calendar = Calendar.getInstance();

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_Palatschinkencounter_NoActionBar);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_changelog);
        PageToolbar.setUp(this);
        StatusBarBackground.apply(this);
        SystemBarInsets.apply(this);
        setRequestedOrientation(SCREEN_ORIENTATION_UNSPECIFIED);
        tv_changelog = findViewById(R.id.tvChangeloghead);
        et_changelog = findViewById(R.id.etChangelog);

        birthday = findViewById(R.id.birthday);

        if (calendar.get(Calendar.MONTH) == Calendar.JUNE) {
            birthday.setVisibility(View.VISIBLE);
        } else {
            birthday.setVisibility(View.INVISIBLE);
        }
        readChangelog();

    }

    private void readChangelog() {
        try {
            InputStream inputStream = getResources().openRawResource(R.raw.changelog);
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder stringBuilder = new StringBuilder();

            String s;

            while ((s = bufferedReader.readLine()) != null) {
                stringBuilder.append(s).append("\n");
            }
            et_changelog.setText(stringBuilder.toString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}