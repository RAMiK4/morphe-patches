/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.videoplayer;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import app.morphe.extension.shared.Logger;

/**
 * Background of a player control button or pill, drawn as frosted glass like the glass navigation bar,
 * the glass menus and the glass thumbnail badges.
 * <p>
 * The video is a surface below the window, so the window blur of Android blurs the video behind the button,
 * within its shape. The background of the app is kept only for its shape and padding, and is not drawn.
 */
@RequiresApi(Build.VERSION_CODES.S)
public final class GlassButtonBackground extends DrawableWrapper {

    /**
     * @param background The background of the app, which gives the shape and the color over the blurred video,
     *                   so the buttons have the same color as the pills of the app.
     * @return The glass background, or the background unchanged if it is glass already.
     */
    public static Drawable wrap(Drawable background) {
        if (background instanceof GlassButtonBackground) return background;
        final int fillColor = getFillColor(background);
        if (Color.alpha(fillColor) == 0) return background;
        return new GlassButtonBackground(background, fillColor);
    }

    /**
     * @return The color the background fills its shape with, such as the circle of a button, or transparent.
     *         A background that only shows the touch feedback, such as a ripple with a mask, has no fill.
     */
    private static int getFillColor(@Nullable Drawable drawable) {
        if (drawable instanceof GradientDrawable gradient) {
            ColorStateList color = gradient.getColor();
            return color == null ? Color.TRANSPARENT : color.getDefaultColor();
        }
        if (drawable instanceof LayerDrawable layers) {
            for (int i = 0, count = layers.getNumberOfLayers(); i < count; i++) {
                if (layers.getId(i) == android.R.id.mask) continue;
                final int color = getFillColor(layers.getDrawable(i));
                if (Color.alpha(color) > 0) return color;
            }
            return Color.TRANSPARENT;
        }
        if (drawable instanceof DrawableWrapper wrapper) {
            return getFillColor(wrapper.getDrawable());
        }
        return Color.TRANSPARENT;
    }

    private final GlassState state;
    private final GlassSurface glass;
    private final Outline outline = new Outline();
    private final Rect shapeBounds = new Rect();
    private float cornerRadius;
    private boolean pressed;

    private GlassButtonBackground(@Nullable Drawable background, int tintColor) {
        super(background);
        state = new GlassState(background == null ? null : background.getConstantState(), tintColor);
        glass = new GlassSurface(view -> view.getBackground() == this, tintColor);
    }

    /**
     * Sets {@link #shapeBounds} and {@link #cornerRadius} to the shape of the background of the app:
     * a circle or a pill, inset as the app insets it.
     */
    private void updateShape() {
        Drawable background = getDrawable();
        Drawable innermost = background;
        while (innermost instanceof DrawableWrapper wrapper && wrapper.getDrawable() != null) {
            innermost = wrapper.getDrawable();
        }
        shapeBounds.set(innermost != null ? innermost.getBounds() : getBounds());
        if (shapeBounds.isEmpty()) shapeBounds.set(getBounds());

        outline.setEmpty();
        if (background != null) background.getOutline(outline);
        final float radius = outline.getRadius();
        if (!outline.isEmpty() && radius > 0 && outline.getRect(shapeBounds)) {
            cornerRadius = radius;
        } else {
            cornerRadius = Math.min(shapeBounds.width(), shapeBounds.height()) / 2f;
        }
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        try {
            updateShape();
            View view = getCallback() instanceof View owner ? owner : null;
            glass.draw(canvas, view, shapeBounds, cornerRadius, getAlpha(), pressed);
        } catch (Exception ex) {
            Logger.printException(() -> "draw failure", ex);
        }
    }

    @Override
    protected boolean onStateChange(@NonNull int[] stateSet) {
        final boolean changed = super.onStateChange(stateSet);
        boolean isPressed = false;
        for (int value : stateSet) {
            if (value == android.R.attr.state_pressed) {
                isPressed = true;
                break;
            }
        }
        if (isPressed == pressed) return changed;
        pressed = isPressed;
        invalidateSelf();
        return true;
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Nullable
    @Override
    public ConstantState getConstantState() {
        // The other bottom buttons copy the background of the fullscreen button with its state.
        return state.background == null ? null : state;
    }

    private static final class GlassState extends ConstantState {
        @Nullable
        final ConstantState background;
        final int tintColor;

        GlassState(@Nullable ConstantState background, int tintColor) {
            this.background = background;
            this.tintColor = tintColor;
        }

        @NonNull
        @Override
        public Drawable newDrawable() {
            Drawable copy = background == null ? null : background.newDrawable().mutate();
            return new GlassButtonBackground(copy, tintColor);
        }

        @Override
        public int getChangingConfigurations() {
            return 0;
        }
    }
}
