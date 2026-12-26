package com.shawon.focuslock.core.share

import android.content.Context
import android.content.Intent
import android.net.Uri

object CommunityLinks {
    const val GITHUB_REPO = "https://github.com/sahown07082006-dev/FocusLock"
    const val GITHUB_DISPLAY = "github.com/sahown07082006-dev/FocusLock"
    const val GITHUB_RELEASE_LATEST = "https://github.com/sahown07082006-dev/FocusLock/releases/latest"
    const val GITHUB_APK_DIRECT = "https://github.com/sahown07082006-dev/FocusLock/releases/latest/download/app-release.apk"
    const val GITHUB_ISSUES = "https://github.com/sahown07082006-dev/FocusLock/issues"

    const val FACEBOOK_PAGE = "https://www.facebook.com/profile.php?id=61598242373830"
    const val FACEBOOK_GROUP = "https://www.facebook.com/groups/1974866320539596/"
    const val TELEGRAM_CHANNEL = "https://t.me/FocusLock786"
    const val TELEGRAM_GROUP = "https://t.me/FocusLockCommunity"

    fun openUrl(context: Context, url: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
