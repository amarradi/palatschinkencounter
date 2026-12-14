package com.git.amarradi.palatschinkencounter.fragment;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.adapter.RecyclerViewCountdownAdapter;
import com.git.amarradi.palatschinkencounter.data.CountdownStore;
import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;
import com.git.amarradi.palatschinkencounter.notification.CountdownAlarms;
import com.git.amarradi.palatschinkencounter.util.DateDiff;
import com.git.amarradi.palatschinkencounter.util.DateInput;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * List of titled countdowns (e.g. "Retirement – 01.01.2050") that count live, second by second.
 * Shown on the main screen when the user switches from pancakes to countdowns.
 */
public class CountdownFragment extends Fragment {

    public static final String TAG = "countdowns";

    @VisibleForTesting
    static Clock clock = Clock.systemDefaultZone();

    /** Writes the picture to share; tests replace it to run right away. */
    @VisibleForTesting
    static Executor shareExecutor = Executors.newSingleThreadExecutor();

    /** The picture to share, in the cache directory that the FileProvider serves. */
    static final String SHARE_FILE = "countdown.png";
    /** Width of the shared picture; wide enough for the card to look as in the list. */
    private static final int SHARE_WIDTH_DP = 400;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            adapter.tick();
            // Run again right after the next full second.
            handler.postDelayed(this, 1000 - clock.millis() % 1000);
        }
    };

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // Denied for good: Android shows no dialog any more, only the settings can help.
                if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    openNotificationSettings();
                }
                updateNotificationHint();
            });

    private CountdownStore store;
    private RecyclerViewCountdownAdapter adapter;
    private View empty;
    private View notificationHint;
    private TextView notificationHintText;
    /** At least one countdown is still ahead, so an alarm is waiting for it. */
    private boolean anyUpcoming;
    private View root;
    private ExtendedFloatingActionButton fab;
    private View fabMenu;
    private View fabScrim;
    private boolean fabMenuOpen;
    private final OnBackPressedCallback closeFabMenuOnBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            setFabMenuOpen(false);
        }
    };

    public CountdownFragment() {
        super(R.layout.fragment_countdown);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        store = new CountdownStore(requireContext());
        root = view;
        empty = view.findViewById(R.id.countdown_empty);
        notificationHint = view.findViewById(R.id.notification_hint);
        notificationHintText = view.findViewById(R.id.notification_hint_text);
        view.findViewById(R.id.notification_allow).setOnClickListener(v -> onHintAction());
        RecyclerView list = view.findViewById(R.id.rv_countdowns);
        adapter = new RecyclerViewCountdownAdapter(CountdownFragment::now, this::showEditor, this::share,
                store::setCollapsed);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);
        // Live updates use payloads; no change animation, so the numbers don't flicker.
        list.setItemAnimator(null);

        fab = view.findViewById(R.id.fab_add_countdown);
        fabMenu = view.findViewById(R.id.fab_menu);
        fabScrim = view.findViewById(R.id.fab_scrim);
        fab.setOnClickListener(v -> setFabMenuOpen(!fabMenuOpen));
        fabScrim.setOnClickListener(v -> setFabMenuOpen(false));
        view.findViewById(R.id.fab_add_count_down).setOnClickListener(v -> {
            setFabMenuOpen(false);
            showEditor(null, false);
        });
        view.findViewById(R.id.fab_add_count_up).setOnClickListener(v -> {
            setFabMenuOpen(false);
            showEditor(null, true);
        });
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), closeFabMenuOnBack);

        reload();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateTicker();
        updateNotificationHint(); // also after returning from the permission dialog or the settings
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (hidden) {
            setFabMenuOpen(false);
        }
        updateTicker();
    }

    /** Ticks only while the list is actually on screen and has something to count. */
    private void updateTicker() {
        handler.removeCallbacks(ticker);
        if (isResumed() && !isHidden() && adapter != null && adapter.getItemCount() > 0) {
            ticker.run();
        }
    }

    static LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    private void reload() {
        List<CountdownModel> countdowns = store.load();
        adapter.setItems(countdowns, store.collapsed());
        empty.setVisibility(countdowns.isEmpty() ? View.VISIBLE : View.GONE);
        LocalDateTime now = now();
        anyUpcoming = false;
        for (CountdownModel c : countdowns) {
            anyUpcoming |= !c.isCountUp() && c.getTarget().isAfter(now);
        }
        updateNotificationHint();
        updateTicker(); // starts with the first countdown, stops after the last one is deleted
    }

    /**
     * The add button opens a small menu above it, one button per kind of counter, and turns into
     * a close button; the list behind is dimmed. A tap beside it or Back closes it again.
     */
    @VisibleForTesting
    void setFabMenuOpen(boolean open) {
        if (fab == null || fabMenuOpen == open) {
            return;
        }
        fabMenuOpen = open;
        closeFabMenuOnBack.setEnabled(open);
        fab.setIconResource(open ? R.drawable.round_close_24 : R.drawable.round_add_24);
        fab.setContentDescription(open ? getString(R.string.countdown_add_close) : null);
        if (open) {
            fab.shrink();
        } else {
            fab.extend();
        }
        long duration = getResources().getInteger(android.R.integer.config_shortAnimTime);
        fabScrim.animate().cancel();
        fabMenu.animate().cancel();
        if (open) {
            fabScrim.setVisibility(View.VISIBLE);
            fabScrim.animate().alpha(0.85f).setDuration(duration).start();
            fabMenu.setVisibility(View.VISIBLE);
            fabMenu.setAlpha(0f);
            fabMenu.setTranslationY(dp(16));
            fabMenu.animate().alpha(1f).translationY(0).setDuration(duration).start();
        } else {
            fabScrim.animate().alpha(0f).setDuration(duration)
                    .withEndAction(() -> fabScrim.setVisibility(View.GONE)).start();
            fabMenu.animate().alpha(0f).translationY(dp(16)).setDuration(duration)
                    .withEndAction(() -> fabMenu.setVisibility(View.GONE)).start();
        }
    }

    @VisibleForTesting
    boolean isFabMenuOpen() {
        return fabMenuOpen;
    }

    /** Opens the add/edit dialog; {@code existing == null} creates a new countdown. */
    @VisibleForTesting
    AlertDialog showEditor(@Nullable CountdownModel existing) {
        return showEditor(existing, false);
    }

    /**
     * Opens the add/edit dialog. {@code existing == null} creates a new counter of the kind
     * chosen before ({@code newCountUp}); an existing one can be switched to the other kind.
     */
    @VisibleForTesting
    AlertDialog showEditor(@Nullable CountdownModel existing, boolean newCountUp) {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_countdown, (ViewGroup) null);
        TextInputLayout tilTitle = form.findViewById(R.id.til_title);
        TextInputLayout tilDate = form.findViewById(R.id.til_date);
        TextInputLayout tilTime = form.findViewById(R.id.til_time);
        TextInputEditText etTitle = form.findViewById(R.id.et_title);
        TextInputEditText etDate = form.findViewById(R.id.et_date);
        TextInputEditText etTime = form.findViewById(R.id.et_time);
        MaterialCheckBox cbTime = form.findViewById(R.id.cb_time);
        MaterialCheckBox cbStart = form.findViewById(R.id.cb_start);
        View startFields = form.findViewById(R.id.start_fields);
        TextInputLayout tilStartDate = form.findViewById(R.id.til_start_date);
        TextInputLayout tilStartTime = form.findViewById(R.id.til_start_time);
        TextInputEditText etStartDate = form.findViewById(R.id.et_start_date);
        TextInputEditText etStartTime = form.findViewById(R.id.et_start_time);
        MaterialButtonToggleGroup modeToggle = form.findViewById(R.id.mode_toggle);
        boolean[] countUp = {existing != null ? existing.isCountUp() : newCountUp};
        // The kind of a new counter was chosen at the button; only an existing one can switch.
        modeToggle.setVisibility(existing != null ? View.VISIBLE : View.GONE);

        if (existing != null) {
            etTitle.setText(existing.getTitle());
            etDate.setText(DateInput.DATE.format(existing.getTarget()));
            if (existing.isTimeSet()) {
                etTime.setText(DateInput.formatTime(existing.getTarget()));
            }
        }
        // Without the check mark only the date counts, and the countdown runs until noon.
        cbTime.setChecked(existing != null && existing.isTimeSet());
        tilTime.setVisibility(cbTime.isChecked() ? View.VISIBLE : View.GONE);
        cbTime.setOnCheckedChangeListener((b, checked) -> {
            tilTime.setVisibility(checked ? View.VISIBLE : View.GONE);
            tilTime.setError(null);
            if (checked) {
                etTime.requestFocus();
            }
        });

        // The start is where the progress bar begins and never lies in the future. Without the
        // check mark it is today at noon; an empty start date also means today and an empty start
        // time noon – but not later than now.
        tilStartDate.setPlaceholderText(DateInput.DATE.format(now()));
        if (existing != null) {
            etStartDate.setText(DateInput.DATE.format(existing.getCreated()));
            etStartTime.setText(DateInput.formatTime(existing.getCreated()));
        }
        cbStart.setChecked(existing != null);
        startFields.setVisibility(cbStart.isChecked() ? View.VISIBLE : View.GONE);
        cbStart.setOnCheckedChangeListener((b, checked) -> {
            startFields.setVisibility(checked ? View.VISIBLE : View.GONE);
            tilStartDate.setError(null);
            tilStartTime.setError(null);
            if (checked) {
                etStartDate.requestFocus();
            }
        });

        CountdownColor[] color = {existing != null ? existing.getColor() : CountdownColor.DEFAULT};
        LinearLayout swatches = form.findViewById(R.id.color_swatches);
        for (CountdownColor c : CountdownColor.values()) {
            View swatch = new View(requireContext());
            int size = dp(36);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(dp(6), 0, dp(6), 0);
            swatch.setLayoutParams(lp);
            swatch.setTag(c);
            swatch.setContentDescription(getString(c.name));
            swatch.setOnClickListener(v -> {
                color[0] = c;
                updateSwatches(swatches, c);
            });
            swatches.addView(swatch);
        }
        updateSwatches(swatches, color[0]);

        // An error only describes the input it was shown for: it goes once the field is edited.
        clearErrorOnEdit(tilTitle, etTitle);
        clearErrorOnEdit(tilDate, etDate);
        clearErrorOnEdit(tilTime, etTime);
        clearErrorOnEdit(tilStartDate, etStartDate);
        clearErrorOnEdit(tilStartTime, etStartTime);

        tilDate.setEndIconOnClickListener(v -> pickDate(etDate, countUp[0]));
        tilTime.setEndIconOnClickListener(v -> pickTime(etTime));
        tilStartDate.setEndIconOnClickListener(v -> pickDate(etStartDate, true));
        tilStartTime.setEndIconOnClickListener(v -> pickTime(etStartTime));

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(editorTitle(existing, countUp[0]))
                .setView(form)
                .setPositiveButton(R.string.countdown_save, null)
                .setNegativeButton(R.string.countdown_cancel, null);
        if (existing != null) {
            builder.setNeutralButton(R.string.countdown_delete, (d, w) -> confirmDelete(existing));
        }
        AlertDialog dialog = builder.show();

        // A count-up starts at the date it is given: the date is its start, and it has no
        // separate start for a progress bar. A new one starts right now unless changed.
        Runnable applyMode = () -> {
            boolean up = countUp[0];
            if (up && isEmpty(etDate)) {
                LocalDateTime start = now().truncatedTo(ChronoUnit.MINUTES);
                etDate.setText(DateInput.DATE.format(start));
                cbTime.setChecked(true);
                etTime.setText(DateInput.formatTime(start));
            }
            dialog.setTitle(editorTitle(existing, up));
            tilDate.setHint(up ? R.string.countdown_start_date_hint : R.string.countdown_date_hint);
            tilTime.setHint(up ? R.string.countdown_start_time_hint : R.string.countdown_time_hint);
            tilDate.setPlaceholderText(up ? DateInput.DATE.format(now())
                    : getString(R.string.countdown_date_placeholder));
            cbStart.setVisibility(up ? View.GONE : View.VISIBLE);
            startFields.setVisibility(!up && cbStart.isChecked() ? View.VISIBLE : View.GONE);
            tilDate.setError(null);
            tilTime.setError(null);
        };
        modeToggle.check(countUp[0] ? R.id.mode_count_up : R.id.mode_countdown);
        applyMode.run();
        modeToggle.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) {
                return;
            }
            countUp[0] = id == R.id.mode_count_up;
            applyMode.run();
        });

        // Validate before closing: the dialog stays open while input is wrong.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText() == null ? "" : etTitle.getText().toString().trim();
            LocalDate date = DateInput.parseDate(etDate.getText());
            boolean timeSet = cbTime.isChecked() && etTime.getText() != null
                    && !etTime.getText().toString().trim().isEmpty();
            LocalTime time = timeSet ? DateInput.parseTime(etTime.getText()) : DateInput.DEFAULT_TIME;
            tilTitle.setError(title.isEmpty() ? getString(R.string.countdown_title_missing) : null);
            tilDate.setError(date == null ? getString(R.string.countdown_date_invalid) : null);
            tilTime.setError(time == null ? getString(R.string.countdown_time_invalid) : null);
            boolean startSet = !countUp[0] && cbStart.isChecked(); // a count-up has no separate start
            LocalDate startDate = startSet ? parseDateOrToday(etStartDate.getText()) : now().toLocalDate();
            LocalTime startTime = startSet ? DateInput.parseTime(etStartTime.getText()) : DateInput.DEFAULT_TIME;
            tilStartDate.setError(startDate == null ? getString(R.string.countdown_date_invalid) : null);
            tilStartTime.setError(startTime == null ? getString(R.string.countdown_time_invalid) : null);
            if (title.isEmpty() || date == null || time == null || startDate == null || startTime == null) {
                return;
            }
            LocalDateTime target = LocalDateTime.of(date, time);
            LocalDateTime now = now();
            long id = existing != null ? existing.getId() : store.newId();
            if (countUp[0]) {
                // Counts from the past or from now; noon today that is still to come means now.
                if (target.isAfter(now)) {
                    if (date.isAfter(now.toLocalDate())) {
                        tilDate.setError(getString(R.string.countdown_start_in_future));
                        return;
                    } else if (timeSet) {
                        tilTime.setError(getString(R.string.countdown_start_in_future));
                        return;
                    }
                    target = now;
                    timeSet = true;
                }
                store.save(new CountdownModel(id, title, target, target, timeSet, color[0], true));
                reload();
                dialog.dismiss();
                return;
            }
            LocalDateTime created = LocalDateTime.of(startDate, startTime);
            if (created.isAfter(now)) {
                boolean timeGiven = startSet && etStartTime.getText() != null
                        && !etStartTime.getText().toString().trim().isEmpty();
                if (startDate.isAfter(now.toLocalDate())) {
                    tilStartDate.setError(getString(R.string.countdown_start_in_future));
                    return;
                } else if (timeGiven) {
                    tilStartTime.setError(getString(R.string.countdown_start_in_future));
                    return;
                }
                created = now; // noon by default, but before noon that is still to come
            }
            // Only a start the user gave must lie before the target; the default one may not.
            if (startSet && !created.isBefore(target)) {
                tilStartDate.setError(getString(R.string.countdown_start_after_target));
                return;
            }
            store.save(new CountdownModel(id, title, target, created, timeSet, color[0]));
            reload();
            dialog.dismiss();
        });
        return dialog;
    }

    private static void clearErrorOnEdit(TextInputLayout layout, TextInputEditText field) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                layout.setError(null);
            }
        });
    }

    private static int editorTitle(@Nullable CountdownModel existing, boolean countUp) {
        if (countUp) {
            return existing == null ? R.string.count_up_new : R.string.count_up_edit;
        }
        return existing == null ? R.string.countdown_new : R.string.countdown_edit;
    }

    private static boolean isEmpty(TextInputEditText field) {
        return field.getText() == null || field.getText().toString().trim().isEmpty();
    }

    /** An empty date means today; returns null only for invalid input. */
    @Nullable
    private static LocalDate parseDateOrToday(@Nullable CharSequence text) {
        if (text == null || text.toString().trim().isEmpty()) {
            return now().toLocalDate();
        }
        return DateInput.parseDate(text);
    }

    /** Draws each color as a dot; the chosen one gets a ring around it. */
    private void updateSwatches(LinearLayout swatches, CountdownColor selected) {
        int onSurface = MaterialColors.getColor(swatches, com.google.android.material.R.attr.colorOnSurface);
        for (int i = 0; i < swatches.getChildCount(); i++) {
            View swatch = swatches.getChildAt(i);
            CountdownColor c = (CountdownColor) swatch.getTag();
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            if (c == CountdownColor.DEFAULT) {
                dot.setColor(MaterialColors.getColor(swatches, com.google.android.material.R.attr.colorSurface));
                dot.setStroke(dp(1), ColorUtils.setAlphaComponent(onSurface, 0x60));
            } else {
                dot.setColor(ContextCompat.getColor(requireContext(), c.color));
            }
            boolean isSelected = c == selected;
            swatch.setSelected(isSelected);
            if (isSelected) {
                GradientDrawable ring = new GradientDrawable();
                ring.setShape(GradientDrawable.OVAL);
                ring.setStroke(dp(2), onSurface);
                LayerDrawable layers = new LayerDrawable(new Drawable[]{ring, dot});
                layers.setLayerInset(1, dp(5), dp(5), dp(5), dp(5));
                swatch.setBackground(layers);
            } else {
                swatch.setBackground(dot);
            }
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /**
     * Says above the list when a countdown would go unnoticed: without notifications nobody is
     * told, and without exact alarms the notification may come late.
     */
    private void updateNotificationHint() {
        if (notificationHint == null) {
            return;
        }
        Context context = requireContext();
        if (!CountdownAlarms.notificationsAllowed(context)) {
            notificationHintText.setText(R.string.countdown_notifications_off);
            notificationHint.setVisibility(View.VISIBLE);
        } else if (anyUpcoming && !CountdownAlarms.exactAlarmsAllowed(context)) {
            notificationHintText.setText(R.string.countdown_exact_alarms_off);
            notificationHint.setVisibility(View.VISIBLE);
        } else {
            notificationHint.setVisibility(View.GONE);
        }
    }

    private void onHintAction() {
        if (!CountdownAlarms.notificationsAllowed(requireContext())) {
            allowNotifications();
        } else {
            startActivity(CountdownAlarms.exactAlarmSettings(requireContext()));
        }
    }

    private void allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            openNotificationSettings(); // allowed, but switched off by the user
        }
    }

    private void openNotificationSettings() {
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName()));
    }

    /**
     * Shares a picture of the countdown as it looks in the list right now, with a short text
     * ("„Urlaub" noch bis 14.07.2027"). The picture is written in the background.
     */
    @VisibleForTesting
    void share(CountdownModel countdown) {
        Context context = requireContext();
        LocalDateTime now = now();
        Bitmap picture = RecyclerViewCountdownAdapter.renderShareImage(context, countdown, now,
                adapter.isCollapsed(countdown.getId()), dp(SHARE_WIDTH_DP));
        boolean past = countdown.isCountUp() || DateDiff.between(now, countdown.getTarget()).past;
        String text = getString(R.string.countdown_share_text, countdown.getTitle(),
                getString(past ? R.string.countdown_since : R.string.countdown_until,
                        RecyclerViewCountdownAdapter.formatTarget(countdown)));
        File file = new File(context.getCacheDir(), SHARE_FILE);
        Handler main = new Handler(Looper.getMainLooper());
        shareExecutor.execute(() -> {
            try (OutputStream out = new FileOutputStream(file)) {
                picture.compress(Bitmap.CompressFormat.PNG, 100, out);
            } catch (IOException e) {
                Log.e("CountdownFragment", "Could not write the picture to share", e);
                return;
            }
            main.post(() -> {
                if (!isAdded()) {
                    return;
                }
                Uri uri = FileProvider.getUriForFile(context, context.getPackageName(), file);
                Intent send = new Intent(Intent.ACTION_SEND)
                        .setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .putExtra(Intent.EXTRA_TEXT, text)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(send, getString(R.string.share_with)));
            });
        });
    }

    /** Asks before deleting; the countdown is only removed after the user confirms. */
    @VisibleForTesting
    AlertDialog confirmDelete(CountdownModel countdown) {
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.countdown_delete_title)
                .setMessage(getString(R.string.countdown_delete_message, countdown.getTitle()))
                .setPositiveButton(R.string.countdown_delete, (d, w) -> delete(countdown))
                .setNegativeButton(R.string.countdown_cancel, null)
                .show();
    }

    private void delete(CountdownModel countdown) {
        boolean wasCollapsed = store.collapsed().contains(countdown.getId());
        store.delete(countdown.getId());
        reload();
        Snackbar.make(root, R.string.countdown_deleted, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    // Brings the card back as it was, collapsed or not.
                    store.save(countdown);
                    store.setCollapsed(countdown.getId(), wasCollapsed);
                    reload();
                })
                .show();
    }

    /** {@code untilToday}: only today and earlier days can be picked, as for the start. */
    private void pickDate(TextInputEditText field, boolean untilToday) {
        LocalDate today = now().toLocalDate();
        LocalDate current = DateInput.parseDate(field.getText());
        if (current == null || (untilToday && current.isAfter(today))) {
            current = today;
        }
        MaterialDatePicker.Builder<Long> builder = MaterialDatePicker.Builder.datePicker()
                .setSelection(current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli());
        if (untilToday) {
            long todayMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
            builder.setCalendarConstraints(new CalendarConstraints.Builder()
                    .setEnd(todayMillis)
                    .setValidator(DateValidatorPointBackward.before(todayMillis))
                    .build());
        }
        MaterialDatePicker<Long> picker = builder.build();
        picker.addOnPositiveButtonClickListener(selection -> field.setText(DateInput.DATE.format(
                Instant.ofEpochMilli(selection).atZone(ZoneOffset.UTC).toLocalDate())));
        picker.show(getChildFragmentManager(), "countdown_date");
    }

    /**
     * Opens on the clock dial; keyboard input is one tap away. Without the explicit mode a
     * 24-hour picker opens in keyboard input. The seconds entered are kept.
     */
    @VisibleForTesting
    MaterialTimePicker pickTime(TextInputEditText field) {
        LocalTime current = DateInput.parseTime(field.getText());
        if (current == null) {
            current = DateInput.DEFAULT_TIME;
        }
        final int second = current.getSecond();
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setInputMode(MaterialTimePicker.INPUT_MODE_CLOCK)
                .setHour(current.getHour())
                .setMinute(current.getMinute())
                .build();
        picker.addOnPositiveButtonClickListener(v -> field.setText(DateInput.formatTime(
                LocalTime.of(picker.getHour(), picker.getMinute(), second))));
        picker.show(getChildFragmentManager(), "countdown_time");
        return picker;
    }
}
