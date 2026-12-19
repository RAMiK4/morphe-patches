/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.viewcount

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

/**
 * Mounts a Litho list, such as the list of the player action bar, and sets its padding.
 */
internal object LithoRecyclerMountFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall(name = "setPaddingRelative", parameters = listOf("I", "I", "I", "I")),
        string("RecyclerView not found, it should not be removed from SwipeRefreshLayout")
    )
)
