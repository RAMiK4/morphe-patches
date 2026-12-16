/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.videoplayer;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.lang.ref.WeakReference;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.patches.glassmenus.BlurRegion;
import app.morphe.extension.shared.ui.Dim;

/**
 * One glass shape over the video, with the look of the glass thumbnail badges: the window blur of the video
 * behind it, an optional dark tint, a sheen at the top and a light rim. If the window blur is off,
 * such as with battery saver, only the tint, the sheen and the rim are drawn.
 * <p>
 * The window blur is not faded with the views, so it follows the opacity of its view and the parents
 * of the view before each frame, which is how the player fades its controls in and out.
 */
@RequiresApi(Build.VERSION_CODES.S)
final class GlassSurface {

    interface Owner {
        /**
         * @return If the view still shows this glass.
         */
        boolean showsGlass(View view);
    }

    private static final float BLUR_RADIUS_DP = 8;
    private static final int SHEEN_TOP_COLOR = 0x14FFFFFF;
    private static final int RIM_COLOR = 0x33FFFFFF;
    private static final float RIM_WIDTH_DP = 0.7f;
    private static final int PRESSED_COLOR = 0x26FFFFFF;

    private final Owner owner;
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int tintColor;
    private final RectF shape = new RectF();
    private float sheenTop = Float.NaN;
    private float sheenBottom = Float.NaN;

    @Nullable
    private Drawable windowBlur;
    private WeakReference<View> blurViewRef = new WeakReference<>(null);
    private final Rect blurBounds = new Rect();
    private float blurCornerRadius = -1;
    private int blurAlpha = -1;
    /** Opacity of the drawable that draws this glass. */
    private int drawableAlpha = 255;
    @Nullable
    private ViewTreeObserver alphaObserver;
    private final ViewTreeObserver.OnPreDrawListener alphaListener = this::updateBlurAlpha;

    /**
     * @param tintColor Color over the blurred video, or transparent if the app draws its own.
     */
    GlassSurface(Owner owner, int tintColor) {
        this.owner = owner;
        this.tintColor = tintColor;
        tintPaint.setColor(tintColor);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setColor(RIM_COLOR);
        rimPaint.setStrokeWidth(RIM_WIDTH_DP * Resources.getSystem().getDisplayMetrics().density);
        pressedPaint.setColor(PRESSED_COLOR);
    }

    /**
     * @param view   The view the glass is drawn on, or null if it is not known.
     * @param bounds The shape, in the coordinates of the canvas.
     * @param alpha  Opacity of the drawable, from 0 to 255.
     */
    void draw(Canvas canvas, @Nullable View view, Rect bounds, float cornerRadius, int alpha, boolean pressed) {
        shape.set(bounds);
        if (shape.isEmpty()) return;
        drawableAlpha = alpha;

        drawWindowBlur(canvas, view, bounds, cornerRadius);

        if (shape.top != sheenTop || shape.bottom != sheenBottom) {
            sheenTop = shape.top;
            sheenBottom = shape.bottom;
            sheenPaint.setShader(new LinearGradient(0, shape.top, 0, shape.centerY(),
                    SHEEN_TOP_COLOR, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        }
        sheenPaint.setAlpha(alpha);
        rimPaint.setAlpha(Color.alpha(RIM_COLOR) * alpha / 255);

        if (Color.alpha(tintColor) > 0) {
            tintPaint.setAlpha(Color.alpha(tintColor) * alpha / 255);
            canvas.drawRoundRect(shape, cornerRadius, cornerRadius, tintPaint);
        }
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
    }

    private void drawWindowBlur(Canvas canvas, @Nullable View view, Rect bounds, float cornerRadius) {
        if (!canvas.isHardwareAccelerated()) return;
        if (view == null || !view.isAttachedToWindow()) return;
        if (!isWindowBlurEnabled(view)) return;

        Drawable blur = windowBlur;
        if (blur == null || blurViewRef.get() != view) {
            release();
            blur = BlurRegion.create(view);
            if (blur == null) return;
            BlurRegion.setBlurRadius(blur, Dim.dp(BLUR_RADIUS_DP));
            windowBlur = blur;
            blurViewRef = new WeakReference<>(view);
            ViewTreeObserver observer = view.getViewTreeObserver();
            observer.addOnPreDrawListener(alphaListener);
            alphaObserver = observer;
            blurAlpha = shownAlpha(view);
            blur.setAlpha(blurAlpha);
        }

        if (blurCornerRadius != cornerRadius) {
            blurCornerRadius = cornerRadius;
            BlurRegion.setCornerRadii(blur, cornerRadius, cornerRadius, cornerRadius, cornerRadius);
        }
        if (!blurBounds.equals(bounds)) {
            blurBounds.set(bounds);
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
     * @return The opacity the glass is shown with, from 0 to 255: of the drawable, the view and its parents.
     */
    private int shownAlpha(View view) {
        float alpha = drawableAlpha / 255f;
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
            View view = blurViewRef.get();
            Drawable blur = windowBlur;
            if (view == null || blur == null || !view.isAttachedToWindow() || !owner.showsGlass(view)) {
                release();
                return true;
            }
            final int alpha = shownAlpha(view);
            if (alpha != blurAlpha) {
                blurAlpha = alpha;
                blur.setAlpha(alpha);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "updateBlurAlpha failure", ex);
        }
        return true;
    }

    void release() {
        ViewTreeObserver observer = alphaObserver;
        alphaObserver = null;
        if (observer != null && observer.isAlive()) {
            observer.removeOnPreDrawListener(alphaListener);
        }
        windowBlur = null;
        blurViewRef = new WeakReference<>(null);
        blurBounds.setEmpty();
        blurCornerRadius = -1;
        blurAlpha = -1;
    }
}
