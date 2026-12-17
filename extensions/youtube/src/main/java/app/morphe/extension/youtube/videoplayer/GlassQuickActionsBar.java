/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.videoplayer;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.ResourceType;
import app.morphe.extension.shared.ResourceUtils;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.youtube.shared.LithoDrawables;

/**
 * Glass for the bar of actions below the video in fullscreen: the pill of the like, dislike, comment,
 * save, share and more buttons, and the pill of more videos.
 * <p>
 * The bar is drawn by Litho, so the glass is drawn as the background of the bar, below the buttons, behind
 * each group of buttons that sit side by side, and the dark fill Litho draws for each pill is left out.
 * The pills then have the same glass as the player control buttons.
 */
@RequiresApi(Build.VERSION_CODES.S)
public final class GlassQuickActionsBar {

    /** Buttons further apart than this are in separate pills. */
    private static final int GROUP_GAP_DP = 6;
    /** How far up from a drawable of a pill the bar is looked for. */
    private static final int MAX_PILL_DEPTH = 6;
    /** A fill this much of the height of the pills is the fill of a pill, not of a thumbnail in it. */
    private static final float PILL_FILL_MIN_HEIGHT = 0.9f;
    /** Height of the fill of a pill before the pills are laid out. */
    private static final int PILL_FILL_MIN_HEIGHT_DP = 40;

    private static volatile boolean enabled;
    private static int containerId;
    private static int tintColor;
    private static boolean loggedPillFill;

    private static WeakReference<View> hostRef = new WeakReference<>(null);
    @Nullable
    private static PillsBackground background;
    private static boolean loggedOwnBackground;

    /**
     * Styles the bar on each frame, as the bar is inflated after the player controls and its
     * buttons can change.
     */
    public static void attach(View controlsView, int tint) {
        final int id = ResourceUtils.getIdentifier(ResourceType.ID, "quick_actions_element_container");
        if (id == 0) {
            Logger.printDebug(() -> "Quick actions element container not found");
            return;
        }
        containerId = id;
        tintColor = tint;
        enabled = true;

        controlsView.getViewTreeObserver().addOnPreDrawListener(() -> {
            try {
                update(controlsView.getRootView(), id);
            } catch (Exception ex) {
                Logger.printException(() -> "Could not style the quick actions bar", ex);
            }
            return true;
        });
    }

    /**
     * Injection point.
     * <p>
     * Called when a Litho background drawable gets its bounds. The fill of a pill of the bar is left out,
     * as the glass below it draws the pill.
     */
    public static int getLithoColor(Drawable drawable, int color) {
        if (!enabled || Color.alpha(color) == 0) return color;
        try {
            View view = LithoDrawables.getDrawableView(drawable);
            if (view == null) return color;
            View current = view;
            for (int i = 0; i <= MAX_PILL_DEPTH; i++) {
                if (!(current.getParent() instanceof View parent)) return color;
                if (parent.getId() == containerId) {
                    // The current view is the bar, and each of its views is a pill.
                    if (!isPillFill(drawable, current)) return color;
                    if (!loggedPillFill) {
                        loggedPillFill = true;
                        Logger.printDebug(() -> "Quick actions pill fill: " + Integer.toHexString(color)
                                + " " + drawable.getBounds() + " " + view.getClass().getSimpleName());
                    }
                    // A color without opacity is kept as it is, so the lowest bit of blue is set.
                    return (color & 0x00FFFFFF) | 1;
                }
                current = parent;
            }
        } catch (Exception ex) {
            Logger.printException(() -> "getLithoColor failure", ex);
        }
        return color;
    }

    /**
     * @return If the drawable fills a pill of the bar, and not a thumbnail or a button in a pill.
     */
    private static boolean isPillFill(Drawable drawable, View bar) {
        int pillHeight = 0;
        if (bar instanceof ViewGroup group) {
            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                pillHeight = Math.max(pillHeight, group.getChildAt(i).getHeight());
            }
        }
        final int height = drawable.getBounds().height();
        return pillHeight > 0
                ? height >= pillHeight * PILL_FILL_MIN_HEIGHT && height <= pillHeight
                : height >= Dim.dp(PILL_FILL_MIN_HEIGHT_DP);
    }

    private static void update(View rootView, int id) {
        View container = rootView.findViewById(id);
        if (!(container instanceof ViewGroup group) || !container.isShown()
                || group.getChildCount() == 0 || !(group.getChildAt(0) instanceof ViewGroup host)) {
            return;
        }

        PillsBackground pills = background;
        if (pills == null || hostRef.get() != host) {
            if (pills != null) pills.detach();
            Drawable current = host.getBackground();
            if (current != null && !(current instanceof PillsBackground)) {
                if (!loggedOwnBackground) {
                    loggedOwnBackground = true;
                    Logger.printDebug(() -> "Quick actions bar has a background: " + current);
                }
                return;
            }
            pills = new PillsBackground(host);
            host.setBackground(pills);
            background = pills;
            hostRef = new WeakReference<>(host);
        } else if (host.getBackground() != pills) {
            // The background was replaced.
            if (host.getBackground() != null) return;
            host.setBackground(pills);
        }
        pills.update();
    }

    private static final class PillsBackground extends Drawable {
        private final WeakReference<ViewGroup> hostRef;
        private final List<Rect> pills = new ArrayList<>();
        private final List<GlassSurface> surfaces = new ArrayList<>();
        private final List<Rect> scratch = new ArrayList<>();
        private int alpha = 255;

        PillsBackground(ViewGroup host) {
            hostRef = new WeakReference<>(host);
        }

        void update() {
            ViewGroup host = hostRef.get();
            if (host == null) return;

            final int gap = Dim.dp(GROUP_GAP_DP);
            int count = 0;
            Rect current = null;
            for (int i = 0, children = host.getChildCount(); i < children; i++) {
                View child = host.getChildAt(i);
                if (child.getVisibility() != View.VISIBLE || child.getWidth() == 0 || child.getHeight() == 0) {
                    continue;
                }
                final int left = Math.round(child.getX());
                final int top = Math.round(child.getY());
                final int right = left + child.getWidth();
                final int bottom = top + child.getHeight();

                if (current != null && left - current.right <= gap && left >= current.left
                        && Math.abs(top - current.top) <= gap) {
                    current.union(left, top, right, bottom);
                    continue;
                }
                if (scratch.size() <= count) scratch.add(new Rect());
                current = scratch.get(count++);
                current.set(left, top, right, bottom);
            }

            boolean changed = count != pills.size();
            for (int i = 0; !changed && i < count; i++) {
                changed = !pills.get(i).equals(scratch.get(i));
            }
            if (!changed) return;

            while (pills.size() < count) pills.add(new Rect());
            while (pills.size() > count) pills.remove(pills.size() - 1);
            for (int i = 0; i < count; i++) pills.get(i).set(scratch.get(i));
            while (surfaces.size() < count) {
                surfaces.add(new GlassSurface(view -> view.getBackground() == this, tintColor));
            }
            while (surfaces.size() > count) surfaces.remove(surfaces.size() - 1).release();

            invalidateSelf();
        }

        void detach() {
            for (GlassSurface surface : surfaces) surface.release();
            surfaces.clear();
            ViewGroup host = hostRef.get();
            if (host != null && host.getBackground() == this) host.setBackground(null);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            try {
                View host = hostRef.get();
                for (int i = 0, count = pills.size(); i < count; i++) {
                    Rect pill = pills.get(i);
                    surfaces.get(i).draw(canvas, host, pill, pill.height() / 2f, alpha, false);
                }
            } catch (Exception ex) {
                Logger.printException(() -> "draw failure", ex);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            this.alpha = alpha;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
