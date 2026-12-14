package com.git.amarradi.palatschinkencounter.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.TypefaceSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.PluralsRes;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.models.CountdownColor;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;
import com.git.amarradi.palatschinkencounter.util.DateDiff;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Cards for the saved countdowns; {@link #tick()} refreshes the numbers without rebinding. */
public class RecyclerViewCountdownAdapter extends RecyclerView.Adapter<RecyclerViewCountdownAdapter.ViewHolder> {

    private static final Object TICK = new Object();
    private static final DateTimeFormatter WITH_SECONDS =
            DateTimeFormatter.ofPattern("dd.MM.uuuu, HH:mm:ss", Locale.GERMAN);
    private static final DateTimeFormatter DATE_ONLY =
            DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.GERMAN);
    private static final DateTimeFormatter WITHOUT_SECONDS =
            DateTimeFormatter.ofPattern("dd.MM.uuuu, HH:mm", Locale.GERMAN);

    private final List<CountdownModel> items = new ArrayList<>();
    private final Supplier<LocalDateTime> now;
    private final Consumer<CountdownModel> onClick;
    private final Consumer<CountdownModel> onShare;
    private final BiConsumer<Long, Boolean> onCollapsedChanged;
    private final Set<Long> collapsed = new HashSet<>();

    /**
     * @param onShare            called with the countdown whose share button was tapped
     * @param onCollapsedChanged told the id and the new state when a card is collapsed or expanded,
     *                           so it can be remembered
     */
    public RecyclerViewCountdownAdapter(Supplier<LocalDateTime> now, Consumer<CountdownModel> onClick,
                                        Consumer<CountdownModel> onShare,
                                        BiConsumer<Long, Boolean> onCollapsedChanged) {
        this.now = now;
        this.onClick = onClick;
        this.onShare = onShare;
        this.onCollapsedChanged = onCollapsedChanged;
    }

    public void setItems(List<CountdownModel> countdowns, Set<Long> collapsedIds) {
        items.clear();
        items.addAll(countdowns);
        collapsed.clear();
        collapsed.addAll(collapsedIds);
        notifyDataSetChanged();
    }

    public void tick() {
        notifyItemRangeChanged(0, items.size(), TICK);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_countdown, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CountdownModel item = items.get(position);
        holder.applyColor(item.getColor());
        holder.itemView.setOnClickListener(v -> onClick.accept(item));
        holder.share.setOnClickListener(v -> onShare.accept(item));
        holder.expand.setOnClickListener(v -> {
            boolean collapse = !collapsed.contains(item.getId());
            if (collapse) {
                collapsed.add(item.getId());
            } else {
                collapsed.remove(item.getId());
            }
            onCollapsedChanged.accept(item.getId(), collapse);
            holder.setCollapsed(collapse);
            holder.bindTitle(item);
            holder.update(item, now.get());
        });
        holder.setCollapsed(collapsed.contains(item.getId()));
        holder.bindTitle(item);
        holder.update(item, now.get());
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(TICK)) {
            holder.update(items.get(position), now.get());
        } else {
            onBindViewHolder(holder, position);
        }
    }

    public static String formatTarget(CountdownModel item) {
        LocalDateTime target = item.getTarget();
        if (!item.isTimeSet()) {
            return DATE_ONLY.format(target);
        }
        return (target.getSecond() == 0 ? WITHOUT_SECONDS : WITH_SECONDS).format(target);
    }

    public boolean isCollapsed(long id) {
        return collapsed.contains(id);
    }

    /**
     * Draws the countdown as a picture to share: the card as it looks in the list (collapsed or
     * not), without its buttons, on the screen background with the app name below.
     *
     * @param widthPx width of the picture; the height follows from the content
     */
    public static Bitmap renderShareImage(Context context, CountdownModel item, LocalDateTime now,
                                          boolean collapsed, int widthPx) {
        float density = context.getResources().getDisplayMetrics().density;
        int padding = Math.round(12 * density);
        LinearLayout frame = new LinearLayout(context);
        frame.setOrientation(LinearLayout.VERTICAL);
        frame.setPadding(0, padding, 0, padding);
        frame.setBackgroundColor(MaterialColors.getColor(context,
                com.google.android.material.R.attr.colorSurface, 0));

        View card = LayoutInflater.from(context).inflate(R.layout.item_countdown, frame, false);
        ViewHolder holder = new ViewHolder(card);
        holder.applyColor(item.getColor());
        holder.setCollapsed(collapsed);
        holder.bindTitle(item);
        holder.update(item, now);
        holder.share.setVisibility(View.GONE);
        holder.expand.setVisibility(View.GONE);
        // The progress indicator draws nothing outside a window, so the picture gets a plain bar.
        LinearProgressIndicator progress = holder.progress;
        if (progress.getVisibility() == View.VISIBLE) {
            View bar = new View(context);
            bar.setBackground(new ProgressBarDrawable(progress.getTrackColor(), progress.getIndicatorColor()[0],
                    (float) progress.getProgress() / progress.getMax()));
            ViewGroup parent = (ViewGroup) progress.getParent();
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, progress.getTrackThickness());
            barParams.topMargin = ((ViewGroup.MarginLayoutParams) progress.getLayoutParams()).topMargin;
            parent.addView(bar, parent.indexOfChild(progress), barParams);
            progress.setVisibility(View.GONE);
        }
        frame.addView(card);

        TextView footer = new TextView(context);
        footer.setText(R.string.app_name);
        footer.setGravity(Gravity.CENTER);
        footer.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelMedium);
        footer.setTextColor(MaterialColors.getColor(context,
                com.google.android.material.R.attr.colorOnSurfaceVariant, 0));
        footer.setPadding(0, Math.round(4 * density), 0, 0);
        frame.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        frame.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        frame.layout(0, 0, frame.getMeasuredWidth(), frame.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(frame.getMeasuredWidth(), frame.getMeasuredHeight(),
                Bitmap.Config.ARGB_8888);
        frame.draw(new Canvas(bitmap));
        return bitmap;
    }

    /** A rounded track with the done part on top; used where the progress indicator cannot draw. */
    static final class ProgressBarDrawable extends Drawable {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint indicator = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float done;

        ProgressBarDrawable(int trackColor, int indicatorColor, float done) {
            track.setColor(trackColor);
            indicator.setColor(indicatorColor);
            this.done = Math.max(0, Math.min(1, done));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            RectF r = new RectF(getBounds());
            float radius = r.height() / 2;
            canvas.drawRoundRect(r, radius, radius, track);
            if (done > 0) {
                r.right = r.left + Math.max(r.height(), r.width() * done);
                canvas.drawRoundRect(r, radius, radius, indicator);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            track.setAlpha(alpha);
            indicator.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter filter) {
            track.setColorFilter(filter);
            indicator.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final ImageView icon;
        final ImageView expand;
        final ImageView share;
        final View details;
        final View dateUnits;
        final LinearProgressIndicator progress;
        final TextView status;
        final View years, months, weeks, days, hours, minutes, seconds;
        /** 0 until the first update, so the icon is only swapped when the state changes. */
        private int shownIcon;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.countdown_title);
            subtitle = itemView.findViewById(R.id.countdown_subtitle);
            icon = itemView.findViewById(R.id.countdown_icon);
            expand = itemView.findViewById(R.id.countdown_expand);
            share = itemView.findViewById(R.id.countdown_share);
            details = itemView.findViewById(R.id.countdown_details);
            dateUnits = itemView.findViewById(R.id.countdown_date_units);
            progress = itemView.findViewById(R.id.countdown_progress);
            status = itemView.findViewById(R.id.countdown_status);
            years = itemView.findViewById(R.id.unit_years);
            months = itemView.findViewById(R.id.unit_months);
            weeks = itemView.findViewById(R.id.unit_weeks);
            days = itemView.findViewById(R.id.unit_days);
            hours = itemView.findViewById(R.id.unit_hours);
            minutes = itemView.findViewById(R.id.unit_minutes);
            seconds = itemView.findViewById(R.id.unit_seconds);
        }

        /**
         * Tints the card, the icon badge, the clock tiles and the progress bar in the countdown's
         * color; DEFAULT uses the theme's primary color on the neutral card surface.
         */
        void applyColor(CountdownColor color) {
            Context context = itemView.getContext();
            MaterialCardView card = (MaterialCardView) itemView;
            int surface = MaterialColors.getColor(card, com.google.android.material.R.attr.colorSurfaceContainerLow);
            boolean neutral = color == CountdownColor.DEFAULT;
            int accent = neutral
                    ? MaterialColors.getColor(card, androidx.appcompat.R.attr.colorPrimary)
                    : ContextCompat.getColor(context, color.color);
            // The neutral card a step darker than the screen, so it doesn't melt into it.
            int background = neutral
                    ? MaterialColors.getColor(card, com.google.android.material.R.attr.colorSurfaceContainer)
                    : ColorUtils.blendARGB(surface, accent, 0.12f);
            int tile = ColorUtils.blendARGB(background, accent, neutral ? 0.10f : 0.14f);

            card.setStrokeWidth(0);
            card.setCardBackgroundColor(background);
            icon.setBackground(shape(GradientDrawable.OVAL, ColorUtils.blendARGB(background, accent, 0.22f), 0));
            icon.setImageTintList(ColorStateList.valueOf(accent));
            float radius = 14 * context.getResources().getDisplayMetrics().density;
            for (View unit : new View[]{hours, minutes, seconds}) {
                unit.findViewById(R.id.unit_value).setBackground(shape(GradientDrawable.RECTANGLE, tile, radius));
            }
            progress.setIndicatorColor(accent);
            progress.setTrackColor(ColorUtils.blendARGB(background, accent, 0.22f));
        }

        private static GradientDrawable shape(int shape, int color, float radius) {
            GradientDrawable d = new GradientDrawable();
            d.setShape(shape);
            d.setColor(color);
            d.setCornerRadius(radius);
            return d;
        }

        /**
         * Collapsed, the card shows the title with the target date after it, and the
         * remaining time below and the progress bar under it. Expanded, it shows all units, the
         * progress bar and the progress in words.
         */
        void setCollapsed(boolean collapsed) {
            details.setVisibility(collapsed ? View.GONE : View.VISIBLE);
            status.setVisibility(collapsed ? View.GONE : View.VISIBLE);
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) progress.getLayoutParams();
            params.topMargin = Math.round((collapsed ? 12 : 20) * itemView.getResources().getDisplayMetrics().density);
            progress.setLayoutParams(params);
            expand.setRotation(collapsed ? 180 : 0);
            expand.setContentDescription(itemView.getResources().getString(
                    collapsed ? R.string.countdown_expand : R.string.countdown_collapse));
        }

        boolean isCollapsed() {
            return details.getVisibility() == View.GONE;
        }

        /**
         * The title wraps and is never cut. Collapsed, the target date follows it, smaller and in
         * the secondary color, so a short title has the date next to it and a long one uses the
         * full width.
         */
        void bindTitle(CountdownModel item) {
            if (!isCollapsed()) {
                title.setText(item.getTitle());
                return;
            }
            // Non-breaking spaces keep the date in one piece when the line wraps.
            String date = formatTarget(item).replace(' ', '\u00A0');
            SpannableStringBuilder text = new SpannableStringBuilder(item.getTitle()).append("\u2002");
            int start = text.length();
            text.append(date);
            int end = text.length();
            text.setSpan(new RelativeSizeSpan(0.75f), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new ForegroundColorSpan(MaterialColors.getColor(title,
                    com.google.android.material.R.attr.colorOnSurfaceVariant)), start, end,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            Typeface regular = ResourcesCompat.getFont(title.getContext(), R.font.opensans_regular);
            if (regular != null) {
                text.setSpan(new TypefaceSpan(regular), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            title.setText(text);
        }

        void update(CountdownModel item, LocalDateTime now) {
            DateDiff diff = DateDiff.between(now, item.getTarget());
            Resources res = itemView.getResources();
            if (isCollapsed()) {
                setTextIfChanged(subtitle, formatCompact(res, diff));
            } else {
                setTextIfChanged(subtitle, res.getString(
                        diff.past || item.isCountUp() ? R.string.countdown_since : R.string.countdown_until,
                        formatTarget(item)));
            }
            setUnit(years, R.plurals.countdown_unit_years, diff.years, false);
            setUnit(months, R.plurals.countdown_unit_months, diff.months, false);
            setUnit(weeks, R.plurals.countdown_unit_weeks, diff.weeks, false);
            setUnit(days, R.plurals.countdown_unit_days, diff.days, false);
            setUnit(hours, R.plurals.countdown_unit_hours, diff.hours, true);
            setUnit(minutes, R.plurals.countdown_unit_minutes, diff.minutes, true);
            setUnit(seconds, R.plurals.countdown_unit_seconds, diff.seconds, true);
            // "0 years 0 months" says nothing: start with the first unit that is not zero.
            boolean leading = true;
            long[] values = {diff.years, diff.months, diff.weeks, diff.days};
            View[] units = {years, months, weeks, days};
            for (int i = 0; i < units.length; i++) {
                leading &= values[i] == 0;
                units[i].setVisibility(leading ? View.GONE : View.VISIBLE);
            }
            dateUnits.setVisibility(leading ? View.GONE : View.VISIBLE);

            if (item.isCountUp()) {
                // Counts on and on: there is no progress to show.
                setVisibilityIfChanged(progress, View.GONE);
                setVisibilityIfChanged(status, View.GONE);
                setIcon(R.drawable.outline_schedule_24);
                return;
            }
            setVisibilityIfChanged(progress, View.VISIBLE);
            setVisibilityIfChanged(status, isCollapsed() ? View.GONE : View.VISIBLE);
            double done = DateDiff.progress(item.getCreated(), item.getTarget(), now);
            int value = (int) Math.floor(done * progress.getMax());
            if (progress.getProgress() != value) {
                progress.setProgressCompat(value, false);
            }
            boolean reached = done >= 1;
            setIcon(reached ? R.drawable.outline_task_alt_24 : R.drawable.outline_hourglass_24);
            setTextIfChanged(status, reached
                    ? res.getString(R.string.countdown_reached)
                    : res.getString(R.string.countdown_progress, formatPercent(done),
                            DATE_ONLY.format(item.getCreated())));
        }

        private void setIcon(int drawable) {
            if (shownIcon != drawable) {
                shownIcon = drawable;
                icon.setImageResource(drawable);
            }
        }

        private static void setVisibilityIfChanged(View view, int visibility) {
            if (view.getVisibility() != visibility) {
                view.setVisibility(visibility);
            }
        }

        /**
         * The remaining time in one line: years, months and days written out, each left out when
         * it is zero, then the clock – "1 year 2 days 08:48:53". Weeks count as days.
         */
        static String formatCompact(Resources res, DateDiff diff) {
            StringBuilder text = new StringBuilder();
            appendUnit(text, res, R.plurals.countdown_unit_years, diff.years);
            appendUnit(text, res, R.plurals.countdown_unit_months, diff.months);
            appendUnit(text, res, R.plurals.countdown_unit_days, diff.weeks * 7 + diff.days);
            return text.append(String.format(Locale.ROOT, "%02d:%02d:%02d",
                    diff.hours, diff.minutes, diff.seconds)).toString();
        }

        private static void appendUnit(StringBuilder text, Resources res, @PluralsRes int label, long value) {
            if (value != 0) {
                int quantity = (int) Math.min(value, Integer.MAX_VALUE);
                text.append(value).append(' ').append(res.getQuantityString(label, quantity)).append(' ');
            }
        }

        /** One decimal and rounded down, so long countdowns visibly move and never show 100 early. */
        static String formatPercent(double done) {
            return String.format(Locale.getDefault(), "%.1f", Math.floor(done * 1000) / 10);
        }

        private static void setUnit(View unit, @PluralsRes int label, long value, boolean twoDigits) {
            int quantity = (int) Math.min(value, Integer.MAX_VALUE);
            setTextIfChanged(unit.findViewById(R.id.unit_value),
                    twoDigits ? String.format(Locale.ROOT, "%02d", value) : String.valueOf(value));
            setTextIfChanged(unit.findViewById(R.id.unit_label),
                    unit.getResources().getQuantityString(label, quantity));
        }

        /**
         * The cards are updated every second, but mostly only the seconds change. Setting the
         * same text again would still lay out and redraw the whole list, so unchanged text is
         * left alone.
         */
        static void setTextIfChanged(TextView view, String text) {
            if (!text.contentEquals(view.getText())) {
                view.setText(text);
            }
        }
    }
}
