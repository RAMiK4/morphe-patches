package app.morphe.extension.youtube.videoplayer;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import app.morphe.extension.shared.Logger;
import app.morphe.extension.shared.ResourceType;
import app.morphe.extension.shared.ResourceUtils;

/**
 * Temporary debug probe. Logs the views of the landscape quick actions bar. Not for upstream.
 */
public final class GlassControlsProbe {
    private static int lastSize;

    public static void attach(View controlsView) {
        final int id = ResourceUtils.getIdentifier(ResourceType.ID, "quick_actions_container");
        controlsView.getViewTreeObserver().addOnPreDrawListener(() -> {
            try {
                View root = controlsView.getRootView();
                View bar = id == 0 ? null : root.findViewById(id);
                if (bar == null || bar.getWidth() == 0 || !bar.isShown()) return true;
                final int size = bar.getWidth() * 31 + bar.getHeight() + root.getWidth() * 7;
                if (size == lastSize) return true;
                lastSize = size;
                StringBuilder out = new StringBuilder("GlassProbe quick actions\n");
                View parent = bar.getParent() instanceof View p ? p : null;
                if (parent != null) {
                    out.append("parent ").append(describe(parent)).append('\n');
                }
                dump(bar, 0, out);
                Logger.printDebug(out::toString);
            } catch (Exception ex) {
                Logger.printDebug(() -> "GlassProbe failure", ex);
            }
            return true;
        });
    }

    private static String lastWindow = "";

    /**
     * Logs the window that a player glass shows in, when it differs from the last one.
     */
    public static void window(View view, boolean blurEnabled) {
        try {
            View root = view.getRootView();
            StringBuilder out = new StringBuilder();
            out.append("window ").append(root.getWidth()).append('x').append(root.getHeight())
                    .append(" blur=").append(blurEnabled);
            android.view.Display display = view.getDisplay();
            if (display != null) {
                out.append(" hz=").append(Math.round(display.getRefreshRate()))
                        .append(" hdr=").append(display.isHdr());
            }
            if (view.getContext() instanceof android.app.Activity activity) {
                out.append(" colorMode=").append(activity.getWindow().getColorMode());
            }
            View current = view;
            while (current != null) {
                if (current.getLayerType() != View.LAYER_TYPE_NONE) {
                    out.append(" layer=").append(current.getClass().getSimpleName())
                            .append(':').append(current.getLayerType());
                }
                current = current.getParent() instanceof View parent ? parent : null;
            }
            surfaces(root, out);
            String text = out.toString();
            if (text.equals(lastWindow)) return;
            lastWindow = text;
            Logger.printDebug(() -> "GlassProbe " + text);
        } catch (Exception ex) {
            Logger.printDebug(() -> "GlassProbe window failure", ex);
        }
    }

    private static long lastVideoLog;

    public static void videoChanged(View root) {
        final long now = android.os.SystemClock.uptimeMillis();
        if (now - lastVideoLog < 500) return;
        lastVideoLog = now;
        StringBuilder out = new StringBuilder("GlassProbe video surface changed:");
        surfaces(root, out);
        Logger.printDebug(out::toString);
    }

    private static void surfaces(View view, StringBuilder out) {
        if (view instanceof android.view.SurfaceView || view instanceof android.view.TextureView) {
            int[] at = new int[2];
            view.getLocationInWindow(at);
            out.append(" video=").append(view.getClass().getSimpleName()).append(' ')
                    .append(view.getWidth()).append('x').append(view.getHeight())
                    .append('@').append(at[0]).append(',').append(at[1])
                    .append(" vis=").append(view.isShown());
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                surfaces(group.getChildAt(i), out);
            }
        }
    }

    private static void dump(View view, int depth, StringBuilder out) {
        if (depth > 9 || out.length() > 12000) return;
        out.append("  ".repeat(depth)).append(describe(view)).append('\n');
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                dump(group.getChildAt(i), depth + 1, out);
            }
        }
    }

    private static String describe(View view) {
        String idName = "";
        try {
            if (view.getId() != View.NO_ID) idName = view.getResources().getResourceEntryName(view.getId());
        } catch (Exception ignored) {
        }
        Drawable background = view.getBackground();
        StringBuilder text = new StringBuilder();
        text.append(view.getClass().getName()).append(" id=").append(idName)
                .append(" @").append(Math.round(view.getX())).append(",").append(Math.round(view.getY())).append(" ").append(view.getWidth()).append("x").append(view.getHeight())
                .append(" vis=").append(view.getVisibility()).append(" a=").append(view.getAlpha())
                .append(" bg=").append(background == null ? "null" : background.getClass().getName());
        if (view instanceof TextView textView) text.append(" text=").append(textView.getText());
        CharSequence description = view.getContentDescription();
        if (description != null) text.append(" desc=").append(description);
        return text.toString();
    }
}
