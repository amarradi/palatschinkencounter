package com.git.amarradi.palatschinkencounter.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.PluralsRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.git.amarradi.palatschinkencounter.CountdownColor;
import com.git.amarradi.palatschinkencounter.DateDiff;
import com.git.amarradi.palatschinkencounter.R;
import com.git.amarradi.palatschinkencounter.models.CountdownModel;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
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
    private final BiConsumer<Long, Boolean> onCollapsedChanged;
    private final Set<Long> collapsed = new HashSet<>();

    /**
     * @param onCollapsedChanged told the id and the new state when a card is collapsed or expanded,
     *                           so it can be remembered
     */
    public RecyclerViewCountdownAdapter(Supplier<LocalDateTime> now, Consumer<CountdownModel> onClick,
                                        BiConsumer<Long, Boolean> onCollapsedChanged) {
        this.now = now;
        this.onClick = onClick;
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
        holder.title.setText(item.getTitle());
        holder.applyColor(item.getColor());
        holder.itemView.setOnClickListener(v -> onClick.accept(item));
        holder.expand.setOnClickListener(v -> {
            boolean collapse = !collapsed.contains(item.getId());
            if (collapse) {
                collapsed.add(item.getId());
            } else {
                collapsed.remove(item.getId());
            }
            onCollapsedChanged.accept(item.getId(), collapse);
            holder.setCollapsed(collapse);
            holder.update(item, now.get());
        });
        holder.setCollapsed(collapsed.contains(item.getId()));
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

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        final TextView target;
        final ImageView icon;
        final ImageView expand;
        final View details;
        final View dateUnits;
        final LinearProgressIndicator progress;
        final TextView status;
        final View years, months, weeks, days, hours, minutes, seconds;
        /** Null until the first update, so the icon is only swapped when the state changes. */
        private Boolean shownReached;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.countdown_title);
            subtitle = itemView.findViewById(R.id.countdown_subtitle);
            target = itemView.findViewById(R.id.countdown_target);
            icon = itemView.findViewById(R.id.countdown_icon);
            expand = itemView.findViewById(R.id.countdown_expand);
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
         * Collapsed, the card has two lines: the title with the target date next to it, and the
         * remaining time below. Expanded, it shows all units and the progress.
         */
        void setCollapsed(boolean collapsed) {
            details.setVisibility(collapsed ? View.GONE : View.VISIBLE);
            target.setVisibility(collapsed ? View.VISIBLE : View.GONE);
            title.setMaxLines(collapsed ? 1 : 2);
            expand.setRotation(collapsed ? 180 : 0);
            expand.setContentDescription(itemView.getResources().getString(
                    collapsed ? R.string.countdown_expand : R.string.countdown_collapse));
        }

        boolean isCollapsed() {
            return details.getVisibility() == View.GONE;
        }

        void update(CountdownModel item, LocalDateTime now) {
            DateDiff diff = DateDiff.between(now, item.getTarget());
            Resources res = itemView.getResources();
            if (isCollapsed()) {
                target.setText(formatTarget(item));
                subtitle.setText(formatCompact(res, diff));
            } else {
                subtitle.setText(res.getString(diff.past ? R.string.countdown_since : R.string.countdown_until,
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

            double done = DateDiff.progress(item.getCreated(), item.getTarget(), now);
            progress.setProgressCompat((int) Math.floor(done * progress.getMax()), false);
            boolean reached = done >= 1;
            if (shownReached == null || shownReached != reached) {
                shownReached = reached;
                icon.setImageResource(reached ? R.drawable.outline_task_alt_24 : R.drawable.outline_hourglass_24);
            }
            status.setText(reached
                    ? res.getString(R.string.countdown_reached)
                    : res.getString(R.string.countdown_progress, formatPercent(done),
                            DATE_ONLY.format(item.getCreated())));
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
            ((TextView) unit.findViewById(R.id.unit_value))
                    .setText(twoDigits ? String.format(Locale.ROOT, "%02d", value) : String.valueOf(value));
            ((TextView) unit.findViewById(R.id.unit_label))
                    .setText(unit.getResources().getQuantityString(label, quantity));
        }
    }
}
