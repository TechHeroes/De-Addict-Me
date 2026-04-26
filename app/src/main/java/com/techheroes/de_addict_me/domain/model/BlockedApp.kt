package com.techheroes.de_addict_me.domain.model

import android.graphics.drawable.Drawable

/**
 * A user-installed app that the user can choose to disrupt.
 * Held in-memory only — we persist just the package names.
 */
data class BlockedApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystemApp: Boolean,
    val isSelected: Boolean,
)

/** Curated default suggestions (the usual suspects). Used to pre-check the App Picker. */
object DefaultBlockSuggestions {
    val packageNames: Set<String> = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",          // TikTok
        "com.ss.android.ugc.trill",          // TikTok (intl)
        "com.google.android.youtube",
        "com.twitter.android",
        "com.x.android",                     // current X package on some builds
        "com.facebook.katana",
        "com.facebook.lite",
        "com.reddit.frontpage",
        "com.snapchat.android",
        "com.instagram.barcelona",           // Threads
    )
}
