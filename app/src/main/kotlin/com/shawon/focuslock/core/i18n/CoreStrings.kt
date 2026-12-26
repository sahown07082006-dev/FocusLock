package com.shawon.focuslock.core.i18n

import androidx.compose.runtime.Immutable

@Immutable
data class CommonStrings(
    val back: String,
    val cancel: String,
    val close: String,
    val done: String,
    val save: String,
    val delete: String,
    val next: String,
    val finish: String,
    val skip: String,
    val enable: String,
    val allow: String,
    val set: String,
    val start: String,
    val locked: String,
    val off: String,
    val active: String,
    val enabled: String,
    val fix: String,
    val none: String,
    val remaining: String,
    val helpCd: String,
)

@Immutable
data class NavStrings(
    val home: String,
    val routines: String,
    val insights: String,
    val progress: String,
    val settings: String,
)

@Immutable
data class TimeStrings(
    val unitDay: String,
    val unitHour: String,
    val unitMin: String,
    val unitSec: String,
    val daysShort: List<String>,
    val daysMed: List<String>,
)

@Immutable
data class ProtectionStrings(
    val checkingHeadline: String,
    val checkingDetail: String,
    val recoveryHeadline: String,
    val recoveryDetail: String,
    val disabledHeadline: String,
    val disabledDisconnectedDetail: String,
    val disabledZombieHeadline: String,
    val disabledMissingDetail: String,
    val limitedHeadline: String,
    val limitedUsageDetail: String,
    val serviceStoppedHeadline: String,
    val serviceStoppedDetail: String,
    val limitedOverlayDetail: String,
    val limitedNotificationDetail: String,
    val activeStealthHeadline: String,
    val activeHeadline: String,
    val readyHeadline: String,
    val activeStealthDetail: String,
    val fullDetail: String,
)
