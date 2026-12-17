/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.extension.youtube.videoplayer;

import android.os.Build;

/**
 * The glass of the player controls, for other features that draw over or below the video.
 */
public final class PlayerGlass {

    private PlayerGlass() {
    }

    /**
     * The window blur of the glass blurs what is below the window. Some devices stop blurring the video
     * while another surface lies over the video below the window, so such a surface is kept out of
     * view while the glass shows. Main thread.
     *
     * @return If a glass of the player shows a blur of the video now.
     */
    public static boolean isBlurShown() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && GlassSurface.isAnyBlurShown();
    }
}
