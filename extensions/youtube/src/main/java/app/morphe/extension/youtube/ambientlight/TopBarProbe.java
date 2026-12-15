package app.morphe.extension.youtube.ambientlight;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.youtube.shared.NavigationBar;

/**
 * TEMPORARY diagnostic: logs the views drawn over the top bar of a glowing feed when they change.
 */
final class TopBarProbe {
    private static final long INTERVAL_MS = 400;
    private static final int MAX_DEPTH = 25;
    private static long lastTime;
    private static String lastSignature = "";

    private TopBarProbe() {
    }

    static void check(View root, String state) {
        final long now = SystemClock.uptimeMillis();
        if (now - lastTime < INTERVAL_MS) return;
        lastTime = now;
        try {
            View toolbar = NavigationBar.getToolbarLayout();
            if (toolbar == null || !toolbar.isShown()) return;
            int[] location = new int[2];
            toolbar.getLocationInWindow(location);
            final int top = location[1];
            final int bottom = top + toolbar.getHeight();
            if (bottom <= 0) return;
            StringBuilder builder = new StringBuilder();
            builder.append(state).append(" toolbar=").append(top).append("..").append(bottom).append('\n');
            dump(root.getRootView(), top, bottom, 0, builder, location);
            String signature = builder.toString();
            if (signature.equals(lastSignature)) return;
            lastSignature = signature;
            Logger.printDebug(() -> "TopBarProbe:\n" + signature);
        } catch (Exception ex) {
            Logger.printException(() -> "TopBarProbe failure", ex);
        }
    }

    private static void dump(View view, int top, int bottom, int depth, StringBuilder builder, int[] location) {
        if (depth > MAX_DEPTH || view.getVisibility() != View.VISIBLE || view.getAlpha() == 0f) return;
        view.getLocationInWindow(location);
        if (location[1] >= bottom || location[1] + view.getHeight() <= top || view.getHeight() == 0) return;
        String background = describe(view.getBackground());
        String foreground = describe(view.getForeground());
        String fields = view instanceof ViewGroup ? drawableFields(view) : "";
        if (!background.isEmpty() || !foreground.isEmpty() || !fields.isEmpty()) {
            builder.append(depth).append(' ').append(view.getClass().getName());
            if (view.getId() != View.NO_ID) {
                try {
                    builder.append('#').append(view.getResources().getResourceEntryName(view.getId()));
                } catch (Exception ignored) {
                    builder.append("#?");
                }
            }
            builder.append(" y=").append(location[1]).append(" h=").append(view.getHeight())
                    .append(" w=").append(view.getWidth());
            if (view.getAlpha() != 1f) builder.append(" a=").append(view.getAlpha());
            if (!background.isEmpty()) builder.append(" bg=").append(background);
            if (!foreground.isEmpty()) builder.append(" fg=").append(foreground);
            builder.append(fields).append('\n');
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0, count = group.getChildCount(); i < count; i++) {
                dump(group.getChildAt(i), top, bottom, depth + 1, builder, location);
            }
        }
    }

    private static String drawableFields(View view) {
        StringBuilder builder = new StringBuilder();
        try {
            for (Class<?> type = view.getClass(); type != null && type != ViewGroup.class && type != View.class;
                 type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())
                            || !Drawable.class.isAssignableFrom(field.getType())) continue;
                    field.setAccessible(true);
                    Object value = field.get(view);
                    if (!(value instanceof Drawable drawable) || drawable == view.getBackground()) continue;
                    String text = describe(drawable);
                    if (!text.isEmpty()) builder.append(" field ").append(field.getName()).append('=').append(text);
                }
            }
        } catch (Exception ex) {
            builder.append(" fields failure ").append(ex);
        }
        return builder.toString();
    }

    private static String describe(@Nullable Drawable drawable) {
        String text = describeOne(drawable);
        // The wrapped drawables, as the original of a light.
        for (int i = 0; i < 4 && drawable != null; i++) {
            Drawable inner = null;
            for (Class<?> type = drawable.getClass(); type != null && inner == null; type = type.getSuperclass()) {
                try {
                    Field field = type.getDeclaredField("original");
                    field.setAccessible(true);
                    if (field.get(drawable) instanceof Drawable found) inner = found;
                } catch (Exception ignored) {
                }
            }
            if (inner == null) break;
            text += ">" + describeOne(inner);
            drawable = inner;
        }
        return text;
    }

    private static String describeOne(@Nullable Drawable drawable) {
        if (drawable == null) return "";
        String name = drawable.getClass().getSimpleName();
        if (name.isEmpty()) name = drawable.getClass().getName();
        if (drawable instanceof ColorDrawable color) {
            final int value = color.getColor();
            final int alpha = Color.alpha(value) * color.getAlpha() / 255;
            if (alpha == 0) return "";
            return name + String.format("(#%08X a=%d)", value, alpha);
        }
        if (drawable instanceof GradientDrawable gradient) {
            return name + "(" + (gradient.getColor() == null ? "null"
                    : String.format("#%08X", gradient.getColor().getDefaultColor())) + " a=" + gradient.getAlpha() + ")";
        }
        if (drawable.getAlpha() == 0) return "";
        return name + "(a=" + drawable.getAlpha() + ")";
    }
}
