/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.music.patches;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.support.v7.widget.RecyclerView;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import app.morphe.extension.music.shared.PlayerActionBar;
import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.ResourceType;
import app.morphe.extension.shared.ResourceUtils;
import app.morphe.extension.shared.theme.ThemeUtils;
import app.morphe.extension.shared.ui.Dim;
import app.morphe.extension.shared.ui.ViewDirection;

/**
 * Added to the player layout beside the action bar ({@code @id/video_action_bar}), and never shown itself.
 * <p>
 * The action bar is a Litho list, so the view count cannot be one of its items. The action bar is
 * given padding at its start instead, and the count is drawn there in its overlay, as a capsule with
 * the height of the buttons, where the like button starts without the padding.
 */
public final class PlayerViewCountView extends View implements ViewTreeObserver.OnGlobalLayoutListener {

    private static final int ACTION_BAR_ID = ResourceUtils.getIdentifier(ResourceType.ID, "video_action_bar");

    @Nullable
    private CountDrawable countDrawable;

    public PlayerViewCountView(Context context) {
        super(context);
    }

    public PlayerViewCountView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!PlayerViewCountPatch.ENABLED) {
            return;
        }
        try {
            if (!(getParent() instanceof View parent)
                    || !(parent.findViewById(ACTION_BAR_ID) instanceof ViewGroup actionBar)) {
                Logger.printDebug(() -> "Action bar not found");
                return;
            }
            CountDrawable drawable = new CountDrawable(actionBar);
            actionBar.getOverlay().add(drawable);
            countDrawable = drawable;
            getViewTreeObserver().addOnGlobalLayoutListener(this);
            PlayerViewCountPatch.addView(this);
        } catch (Exception ex) {
            Logger.printException(() -> "onAttachedToWindow failure", ex);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        try {
            CountDrawable drawable = countDrawable;
            if (drawable != null) {
                countDrawable = null;
                getViewTreeObserver().removeOnGlobalLayoutListener(this);
                PlayerViewCountPatch.removeView(this);
                drawable.setText(null);
                drawable.layout();
                drawable.actionBar.getOverlay().remove(drawable);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onDetachedFromWindow failure", ex);
        }
        super.onDetachedFromWindow();
    }

    @Override
    public void onGlobalLayout() {
        try {
            CountDrawable drawable = countDrawable;
            if (drawable != null) {
                drawable.layout();
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onGlobalLayout failure", ex);
        }
    }

    /**
     * @param count Formatted view count, or null to show none.
     */
    void setCount(@Nullable String count) {
        CountDrawable drawable = countDrawable;
        if (drawable != null) {
            drawable.setText(count);
            drawable.layout();
        }
    }

    private static final class CountDrawable extends Drawable {

        private static final float TEXT_SIZE_SP = 14;
        private static final Typeface TYPEFACE = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        private static final int HORIZONTAL_PADDING = Dim.dp12;
        private static final int ICON_SIZE = Dim.dp(10);
        private static final int ICON_GAP = Dim.dp6;
        /**
         * Gap between the count and the like button, about as wide as between the buttons.
         */
        private static final int BUTTON_GAP = Dim.dp8;
        private static final int BACKGROUND_ALPHA = 0x1A;

        final ViewGroup actionBar;
        private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint foregroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path icon = new Path();
        private final RectF capsule = new RectF();
        private final Rect buttonBounds = new Rect();

        @Nullable
        private String text;
        private float textWidth;

        /**
         * Start padding of the action bar without the count, and the padding it was last given.
         */
        private int originalPaddingStart;
        private int appliedPaddingStart = -1;

        /**
         * Where the first button starts without the count, from the start of the action bar,
         * and its top and bottom. Measured only while the action bar is not scrolled.
         */
        private int buttonStart = -1;
        private int buttonTop;
        private int buttonBottom;

        CountDrawable(ViewGroup actionBar) {
            this.actionBar = actionBar;
            foregroundPaint.setTypeface(TYPEFACE);
            foregroundPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                    TEXT_SIZE_SP, actionBar.getResources().getDisplayMetrics()));
        }

        void setText(@Nullable String newText) {
            text = newText;
            textWidth = newText == null ? 0 : foregroundPaint.measureText(newText);
        }

        private int capsuleWidth() {
            return HORIZONTAL_PADDING + ICON_SIZE + ICON_GAP + (int) Math.ceil(textWidth) + HORIZONTAL_PADDING;
        }

        /**
         * Measures the first button and gives the action bar room for the count, or takes it back.
         */
        void layout() {
            final int paddingStart = actionBar.getPaddingStart();
            if (paddingStart != appliedPaddingStart) {
                // Not changed yet, or the app set a padding of its own.
                originalPaddingStart = paddingStart;
                appliedPaddingStart = paddingStart;
            }
            measureFirstButton();

            final boolean show = text != null && buttonStart >= 0 && buttonBottom > buttonTop;
            final int width = capsuleWidth();
            final int paddingWithCount = originalPaddingStart + (show ? width + BUTTON_GAP : 0);
            if (paddingWithCount != appliedPaddingStart) {
                appliedPaddingStart = paddingWithCount;
                actionBar.setPaddingRelative(paddingWithCount, actionBar.getPaddingTop(),
                        actionBar.getPaddingEnd(), actionBar.getPaddingBottom());
            }

            setBounds(0, 0, actionBar.getWidth(), actionBar.getHeight());
            if (show) {
                final int left = ViewDirection.isRightToLeft(actionBar)
                        ? actionBar.getWidth() - buttonStart - width
                        : buttonStart;
                capsule.set(left, buttonTop, left + width, buttonBottom);
            } else {
                capsule.setEmpty();
            }
            invalidateSelf();
        }

        private void measureFirstButton() {
            ViewGroup itemsHost = PlayerActionBar.findItemsHost(actionBar);
            if (itemsHost == null || itemsHost.getChildCount() == 0) {
                return;
            }
            if (itemsHost instanceof RecyclerView list && list.computeHorizontalScrollOffset() != 0) {
                return;
            }
            View button = PlayerActionBar.findFirstClickable(itemsHost.getChildAt(0));
            if (button == null || button.getWidth() == 0) {
                return;
            }

            buttonBounds.set(0, 0, button.getWidth(), button.getHeight());
            actionBar.offsetDescendantRectToMyCoords(button, buttonBounds);
            final int startInBar = ViewDirection.isRightToLeft(actionBar)
                    ? actionBar.getWidth() - buttonBounds.right
                    : buttonBounds.left;
            buttonStart = startInBar - (appliedPaddingStart - originalPaddingStart);
            buttonTop = buttonBounds.top;
            buttonBottom = buttonBounds.bottom;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            String drawnText = text;
            if (drawnText == null || capsule.isEmpty()) {
                return;
            }

            final int foreground = ThemeUtils.getAppForegroundColor();
            backgroundPaint.setColor(foreground);
            backgroundPaint.setAlpha(BACKGROUND_ALPHA);
            final float radius = capsule.height() / 2;
            canvas.drawRoundRect(capsule, radius, radius, backgroundPaint);

            // The play icon is not mirrored, as in the playback controls.
            final boolean rightToLeft = ViewDirection.isRightToLeft(actionBar);
            final float centerY = capsule.centerY();
            final float iconLeft = rightToLeft
                    ? capsule.right - HORIZONTAL_PADDING - ICON_SIZE
                    : capsule.left + HORIZONTAL_PADDING;
            icon.rewind();
            icon.moveTo(iconLeft, centerY - ICON_SIZE / 2f);
            icon.lineTo(iconLeft + ICON_SIZE, centerY);
            icon.lineTo(iconLeft, centerY + ICON_SIZE / 2f);
            icon.close();
            foregroundPaint.setColor(foreground);
            canvas.drawPath(icon, foregroundPaint);

            final float textLeft = rightToLeft
                    ? iconLeft - ICON_GAP - textWidth
                    : iconLeft + ICON_SIZE + ICON_GAP;
            Paint.FontMetrics metrics = foregroundPaint.getFontMetrics();
            canvas.drawText(drawnText, textLeft, centerY - (metrics.ascent + metrics.descent) / 2, foregroundPaint);
        }

        @Override
        public void setAlpha(int alpha) {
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
