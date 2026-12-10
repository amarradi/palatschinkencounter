package com.git.amarradi.palatschinkencounter.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.annotation.Config;

@RunWith(AndroidJUnit4.class)
@Config(sdk = 34)
public class CountdownTextUpdateTest {

    private static TextView laidOut(String text) {
        TextView view = new TextView(ApplicationProvider.getApplicationContext());
        // As on a card; setText() reads the layout params once the view has been laid out.
        view.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        view.setText(text);
        view.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        return view;
    }

    @Test
    public void sameText_causesNoNewLayout() {
        TextView view = laidOut("42");
        RecyclerViewCountdownAdapter.ViewHolder.setTextIfChanged(view, "42");
        assertFalse(view.isLayoutRequested());
    }

    @Test
    public void changedText_isSet() {
        TextView view = laidOut("42");
        RecyclerViewCountdownAdapter.ViewHolder.setTextIfChanged(view, "41");
        assertEquals("41", view.getText().toString());
        assertTrue(view.isLayoutRequested());
    }
}
