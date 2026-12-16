/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.videoplayer;

import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.patches.glassmenus.BlurRegion;
import app.morphe.extension.shared.ui.Dim;

/**
 * Background of a player control button or pill, drawn as frosted glass like the glass navigation bar,
 * the glass menus and the glass thumbnail badges.
 * <p>
 * The video is a surface below the window, so the window blur of Android blurs the video behind the button,
 * within its shape. Over the blur are a dark tint, a sheen at the top and a light rim. If the window blur
 * is off, such as with battery saver, only the tint, the sheen and the rim are drawn.
 * <p>
 * The background of the app is kept only for its shape and padding, and is not drawn. The window blur
 * is not faded with the views, so it follows the opacity of the button and its parents before each frame,
 * which is how the player fades its controls in and out.
 */
@RequiresApi(Build.VERSION_CODES.S)
public final class GlassButtonBackground extends DrawableWrapper {

    private static final float BLUR_RADIUS_DP = 8;
    private static final int SHEEN_TOP_COLOR = 0x14FFFFFF;
    private static final int RIM_COLOR = 0x33FFFFFF;
    private static final float RIM_WIDTH_DP = 0.7f;
    /** Shown over the glass while the button is pressed, instead of the ripple of the app. */
    private static final int PRESSED_COLOR = 0x26FFFFFF;

    /**
     * @param background The background of the app, which gives the shape.
     * @param tintColor  Color over the blurred video.
     * @return The glass background, or the background unchanged if it is glass already.
     */
    public static Drawable wrap(Drawable background, int tintColor) {
        if (background instanceof GlassButtonBackground || !hasFill(background)) return background;
        return new GlassButtonBackground(background, tintColor);
    }

    /**
     * @return If the background fills its shape, such as the circle of a button. A background that only
     *         shows the touch feedback, such as a ripple with a mask, stays as it is.
     */
    private static boolean hasFill(@Nullable Drawable drawable) {
        if (drawable instanceof GradientDrawable gradient) {
            ColorStateList color = gradient.getColor();
            return color != null && Color.alpha(color.getDefaultColor()) > 0;
        }
        if (drawable instanceof LayerDrawable layers) {
            for (int i = 0, count = layers.getNumberOfLayers(); i < count; i++) {
                if (layers.getId(i) != android.R.id.mask && hasFill(layers.getDrawable(i))) return true;
            }
            return false;
        }
        if (drawable instanceof DrawableWrapper wrapper) {
            return hasFill(wrapper.getDrawable());
        }
        return false;
    }

    private final GlassState state;
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Outline outline = new Outline();
    private final Rect shapeBounds = new Rect();
    private final RectF shape = new RectF();
    private float cornerRadius;
    private float sheenTop = Float.NaN;
    private float sheenBottom = Float.NaN;
    private boolean pressed;

    /** Window blur behind the shape, created for the view the drawable is the background of. */
    @Nullable
    private Drawable windowBlur;
    private WeakReference<View> blurOwnerRef = new WeakReference<>(null);
    private final Rect blurBounds = new Rect();
    private float blurCornerRadius = -1;
    private int blurAlpha = -1;
    @Nullable
    private ViewTreeObserver alphaObserver;
    private final ViewTreeObserver.OnPreDrawListener alphaListener = this::updateBlurAlpha;

    private GlassButtonBackground(@Nullable Drawable background, int tintColor) {
        super(background);
        state = new GlassState(background == null ? null : background.getConstantState(), tintColor);
        tintPaint.setColor(tintColor);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setColor(RIM_COLOR);
        rimPaint.setStrokeWidth(RIM_WIDTH_DP * Resources.getSystem().getDisplayMetrics().density);
        pressedPaint.setColor(PRESSED_COLOR);
    }

    /**
     * Sets {@link #shape} to the shape of the background of the app: a circle or a pill, inset as the app
     * insets it.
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
        shape.set(shapeBounds);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        try {
            updateShape();
            if (shape.isEmpty()) return;

            final int alpha = getAlpha();
            drawWindowBlur(canvas);

            if (shape.top != sheenTop || shape.bottom != sheenBottom) {
                sheenTop = shape.top;
                sheenBottom = shape.bottom;
                sheenPaint.setShader(new LinearGradient(0, shape.top, 0, shape.centerY(),
                        SHEEN_TOP_COLOR, Color.TRANSPARENT, Shader.TileMode.CLAMP));
            }
            tintPaint.setAlpha(Color.alpha(state.tintColor) * alpha / 255);
            sheenPaint.setAlpha(alpha);
            rimPaint.setAlpha(Color.alpha(RIM_COLOR) * alpha / 255);

            canvas.drawRoundRect(shape, cornerRadius, cornerRadius, tintPaint);
            canvas.drawRoundRect(shape, cornerRadius, cornerRadius, sheenPaint);
            final float rimInset = rimPaint.getStrokeWidth() / 2;
            shape.inset(rimInset, rimInset);
            final float rimRadius = Math.max(0, cornerRadius - rimInset);
            canvas.drawRoundRect(shape, rimRadius, rimRadius, rimPaint);
            shape.inset(-rimInset, -rimInset);

            if (pressed) {
                pressedPaint.setAlpha(Color.alpha(PRESSED_COLOR) * alpha / 255);
                canvas.drawRoundRect(shape, cornerRadius, cornerRadius, pressedPaint);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "draw failure", ex);
        }
    }

    private void drawWindowBlur(Canvas canvas) {
        if (!canvas.isHardwareAccelerated()) return;
        if (!(getCallback() instanceof View owner) || !owner.isAttachedToWindow()) return;
        if (!isWindowBlurEnabled(owner)) return;

        Drawable blur = windowBlur;
        if (blur == null || blurOwnerRef.get() != owner) {
            releaseBlur();
            blur = BlurRegion.create(owner);
            if (blur == null) return;
            BlurRegion.setBlurRadius(blur, Dim.dp(BLUR_RADIUS_DP));
            windowBlur = blur;
            blurOwnerRef = new WeakReference<>(owner);
            ViewTreeObserver observer = owner.getViewTreeObserver();
            observer.addOnPreDrawListener(alphaListener);
            alphaObserver = observer;
            blurAlpha = shownAlpha(owner);
            blur.setAlpha(blurAlpha);
        }

        if (blurCornerRadius != cornerRadius) {
            blurCornerRadius = cornerRadius;
            BlurRegion.setCornerRadii(blur, cornerRadius, cornerRadius, cornerRadius, cornerRadius);
        }
        if (!blurBounds.equals(shapeBounds)) {
            blurBounds.set(shapeBounds);
            blur.setBounds(blurBounds);
        }
        blur.draw(canvas);
    }

    private static boolean isWindowBlurEnabled(View view) {
        if (BlurRegion.isSamsungWindowBlurSupported()) return true;
        WindowManager manager = view.getContext().getSystemService(WindowManager.class);
        return manager != null && manager.isCrossWindowBlurEnabled();
    }

    /**
     * @return The opacity the button is shown with, from 0 to 255: its own and that of its parents,
     *         which the player changes to fade the controls in and out.
     */
    private int shownAlpha(View view) {
        float alpha = getAlpha() / 255f;
        View current = view;
        while (true) {
            if (current.getVisibility() != View.VISIBLE) return 0;
            alpha *= current.getAlpha();
            ViewParent parent = current.getParent();
            if (!(parent instanceof View parentView)) break;
            current = parentView;
        }
        return Math.round(Math.max(0, Math.min(1, alpha)) * 255);
    }

    private boolean updateBlurAlpha() {
        try {
            View owner = blurOwnerRef.get();
            Drawable blur = windowBlur;
            if (owner == null || blur == null || owner.getBackground() != this || !owner.isAttachedToWindow()) {
                releaseBlur();
                return true;
            }
            final int alpha = shownAlpha(owner);
            if (alpha != blurAlpha) {
                blurAlpha = alpha;
                blur.setAlpha(alpha);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "updateBlurAlpha failure", ex);
        }
        return true;
    }

    private void releaseBlur() {
        ViewTreeObserver observer = alphaObserver;
        alphaObserver = null;
        if (observer != null && observer.isAlive()) {
            observer.removeOnPreDrawListener(alphaListener);
        }
        windowBlur = null;
        blurOwnerRef = new WeakReference<>(null);
        blurBounds.setEmpty();
        blurCornerRadius = -1;
        blurAlpha = -1;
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
