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
import android.os.SystemClock;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.patches.glassmenus.BlurRegion;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.youtube.ambientlight.LightSurface;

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
    /**
     * How often a shown blur is made again. Some devices stop blurring a window, as after the video
     * surface changes, and only a new blur region brings it back.
     */
    private static final long BLUR_RENEW_MILLIS = 2000;

    /** The video surface below the window, which the blur blurs. */
    private static WeakReference<SurfaceView> videoSurfaceRef = new WeakReference<>(null);
    private static final int[] videoLocation = new int[2];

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
    private final Rect blurBounds = new Rect();
    private float blurCornerRadius = -1;
    private int blurAlpha = -1;
    /** The glass that shows a blur now. Main thread. */
    private static final Set<GlassSurface> shownSurfaces = Collections.newSetFromMap(new WeakHashMap<>());
    /** Opacity of the drawable that draws this glass. */
    private int drawableAlpha = 255;

    /** The view the glass is drawn on, watched before each frame while it shows the glass. */
    private WeakReference<View> viewRef = new WeakReference<>(null);
    @Nullable
    private ViewTreeObserver observer;
    private final ViewTreeObserver.OnPreDrawListener preDrawListener = this::onPreDraw;
    /** If the window blur was on when the glass was last drawn. */
    private boolean blurEnabled;
    /** Size of the window the blur was made in. */
    private int blurWindowWidth;
    private int blurWindowHeight;
    /** Place and size of the video surface when the blur was made. */
    private long blurVideoKey;
    private long blurMadeAt;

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

        if (view != null && view.isAttachedToWindow()) {
            watch(view);
            drawWindowBlur(canvas, view, bounds, cornerRadius);
        }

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

    private void drawWindowBlur(Canvas canvas, View view, Rect bounds, float cornerRadius) {
        blurEnabled = isWindowBlurEnabled(view);
        if (!canvas.isHardwareAccelerated() || !blurEnabled) return;

        Drawable blur = windowBlur;
        if (blur == null) {
            blur = BlurRegion.create(view);
            if (blur == null) return;
            BlurRegion.setBlurRadius(blur, Dim.dp(BLUR_RADIUS_DP));
            windowBlur = blur;
            View root = view.getRootView();
            blurWindowWidth = root.getWidth();
            blurWindowHeight = root.getHeight();
            blurVideoKey = videoKey(root);
            blurMadeAt = SystemClock.uptimeMillis();
            blurCornerRadius = -1;
            blurBounds.setEmpty();
        }

        // The blur is drawn only while it is shown, so the view is drawn again when it shows,
        // see onPreDraw().
        setBlurAlpha(shownAlpha(view));
        blur.setAlpha(blurAlpha);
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

    private void watch(View view) {
        if (viewRef.get() == view && observer != null && observer.isAlive()) return;
        release();
        viewRef = new WeakReference<>(view);
        ViewTreeObserver treeObserver = view.getViewTreeObserver();
        treeObserver.addOnPreDrawListener(preDrawListener);
        observer = treeObserver;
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

    /**
     * The window blur does not follow the fading of the views, and a blur drawn while hidden is not
     * drawn at all. So before each frame, the blur follows the opacity of the view, and the view is drawn
     * again when the blur shows or hides, or when the system turns the window blur on or off.
     */
    private boolean onPreDraw() {
        try {
            View view = viewRef.get();
            if (view == null || !view.isAttachedToWindow() || !owner.showsGlass(view)) {
                release();
                return true;
            }

            final boolean enabled = isWindowBlurEnabled(view);
            if (enabled != blurEnabled) {
                blurEnabled = enabled;
                Logger.printDebug(() -> "Player glass window blur " + (enabled ? "on" : "off"));
                view.invalidate();
                return true;
            }

            Drawable blur = windowBlur;
            if (blur == null || blurAlpha < 0) return true;
            final int alpha = shownAlpha(view);

            // A window of another size, as after a rotation, a video surface that moved or changed
            // its size, and controls that show again get a new blur, so that the window does not
            // keep a blur region from before. A blur that shows is also made again now and then.
            View root = view.getRootView();
            final boolean windowChanged = root.getWidth() != blurWindowWidth
                    || root.getHeight() != blurWindowHeight;
            final boolean shows = alpha > 0 && blurAlpha == 0;
            final boolean videoChanged = alpha > 0 && videoKey(root) != blurVideoKey;
            final boolean renew = alpha > 0
                    && SystemClock.uptimeMillis() - blurMadeAt >= BLUR_RENEW_MILLIS;
            if (videoChanged) {
                GlassControlsProbe.videoChanged(root);
            }
            if (windowChanged || shows || videoChanged || renew) {
                windowBlur = null;
                setBlurAlpha(alpha);
                if (alpha > 0) GlassControlsProbe.window(view, blurEnabled);
                view.invalidate();
                return true;
            }

            if (alpha == blurAlpha) return true;
            final boolean hides = alpha == 0;
            setBlurAlpha(alpha);
            blur.setAlpha(alpha);
            if (hides) {
                view.invalidate();
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onPreDraw failure", ex);
        }
        return true;
    }

    /**
     * @return The place and size of the video surface, or 0 if there is none.
     */
    private static long videoKey(View root) {
        SurfaceView video = videoSurfaceRef.get();
        if (video == null || !video.isAttachedToWindow() || video.getRootView() != root) {
            video = findVideoSurface(root);
            videoSurfaceRef = new WeakReference<>(video);
        }
        if (video == null) return 0;
        video.getLocationInWindow(videoLocation);
        return ((long) videoLocation[0] & 0xFFFF)
                | (((long) videoLocation[1] & 0xFFFF) << 16)
                | (((long) video.getWidth() & 0xFFFF) << 32)
                | (((long) video.getHeight() & 0xFFFF) << 48);
    }

    @Nullable
    private static SurfaceView findVideoSurface(View view) {
        if (view.getVisibility() != View.VISIBLE) return null;
        if (view instanceof SurfaceView surface && !(view instanceof LightSurface)) return surface;
        if (view instanceof ViewGroup group) {
            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                SurfaceView found = findVideoSurface(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    void release() {
        ViewTreeObserver treeObserver = observer;
        observer = null;
        if (treeObserver != null && treeObserver.isAlive()) {
            treeObserver.removeOnPreDrawListener(preDrawListener);
        }
        viewRef = new WeakReference<>(null);
        windowBlur = null;
        blurBounds.setEmpty();
        blurCornerRadius = -1;
        setBlurAlpha(-1);
    }

    private void setBlurAlpha(int alpha) {
        blurAlpha = alpha;
        if (alpha > 0) {
            shownSurfaces.add(this);
        } else {
            shownSurfaces.remove(this);
        }
    }

    /**
     * @return If a glass of the player shows a blur of the video now.
     */
    static boolean isAnyBlurShown() {
        for (GlassSurface surface : shownSurfaces) {
            View view = surface.viewRef.get();
            if (view != null && view.isAttachedToWindow() && view.isShown()) return true;
        }
        return false;
    }
}
