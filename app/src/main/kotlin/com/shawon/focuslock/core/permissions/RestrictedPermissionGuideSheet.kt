package com.shawon.focuslock.core.permissions

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.designsystem.StatusPill

enum class RestrictedGuideTarget {
    ACCESSIBILITY,
    OVERLAY,
    DEVICE_ADMIN,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestrictedPermissionGuideSheet(
    target: RestrictedGuideTarget,
    isDisconnected: Boolean = false,
    onOpenTargetSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val strings = FocusTheme.strings
    val isBn = strings.isBangla
    val isAndroid13Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val oemGuidance = remember(isBn) { OemGuidanceProvider.getGuidance(isBangla = isBn) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val title = when {
        isDisconnected && target == RestrictedGuideTarget.ACCESSIBILITY ->
            if (isBn) "অ্যাক্সেসিবিলিটি রিকানেক্ট করুন" else "Reconnect Accessibility"
        target == RestrictedGuideTarget.ACCESSIBILITY ->
            if (isBn) "অ্যাক্সেসিবিলিটি চালু করার গাইড" else "How to enable Accessibility"
        target == RestrictedGuideTarget.OVERLAY ->
            if (isBn) "ওভারলে অনুমতি চালু করুন" else "How to enable Overlay"
        else ->
            if (isBn) "ডিভাইস অ্যাডমিন চালু করার গাইড" else "How to enable Device Admin"
    }

    val openTargetLabel = when (target) {
        RestrictedGuideTarget.ACCESSIBILITY -> if (isBn) "অ্যাক্সেসিবিলিটি খুলুন" else "Open Accessibility"
        RestrictedGuideTarget.OVERLAY -> if (isBn) "ওভারলে সেটিংস খুলুন" else "Open Overlay Settings"
        RestrictedGuideTarget.DEVICE_ADMIN -> if (isBn) "সিকিউরিটি সেটিংস খুলুন" else "Open Security Settings"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FocusTheme.palette.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(FocusRadius.sm))
                        .background(FocusTheme.palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDisconnected) AppIcons.Warning else AppIcons.ShieldCheck,
                        contentDescription = null,
                        tint = if (isDisconnected) FocusTheme.palette.warning else FocusTheme.palette.accent,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = FocusTheme.palette.textPrimary,
                    )
                    if (isAndroid13Plus && !isDisconnected) {
                        StatusPill(
                            label = if (isBn) "Android 13+ সাইডলোড গাইড" else "Android 13+ sideload guide",
                            tint = FocusTheme.palette.warning,
                            background = FocusTheme.palette.warningSoft,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            if (isDisconnected && target == RestrictedGuideTarget.ACCESSIBILITY) {
                FocusCard(
                    padding = 14.dp,
                    containerColor = FocusTheme.palette.warningSoft,
                    strokeColor = FocusTheme.palette.warning.copy(alpha = 0.35f),
                ) {
                    Text(
                        text = if (isBn) {
                            "${oemGuidance.manufacturerName}-এর ব্যাকগ্রাউন্ড সিস্টেম FocusLock-কে থামিয়ে দিয়েছে, যদিও সেটিংসে সুইচটি এখনো ON দেখাচ্ছে।\n\n১) নিচে 'অ্যাক্সেসিবিলিটি খুলুন' ট্যাপ করে FocusLock একবার OFF করুন, 2 সেকেন্ড পর আবার ON করুন।\n২) বারবার বন্ধ হওয়া ঠেকাতে 'অটো-স্টার্ট / ব্যাটারি' থেকে ব্যাটারি No restrictions ও Autostart চালু করুন।"
                        } else {
                            "${oemGuidance.manufacturerName} paused FocusLock's background service, even though the toggle still looks ON in Settings.\n\n1) Tap Open Accessibility -> find FocusLock -> turn it OFF, wait 2 seconds, and turn it back ON.\n2) Tap Autostart / Battery below to set Battery to No restrictions and enable Autostart so it doesn't pause again."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                }
                PrimaryActionButton(
                    text = openTargetLabel,
                    icon = AppIcons.ShieldCheck,
                    onClick = {
                        onDismiss()
                        onOpenTargetSettings()
                    },
                )
                SecondaryActionButton(
                    text = if (isBn) "অটো-স্টার্ট / ব্যাটারি সেটিংস" else "Autostart / Battery settings",
                    onClick = {
                        onDismiss()
                        PermissionManager.openOemAutostartSettings(context)
                    },
                )
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = {
                        onDismiss()
                        PermissionManager.openAppInfoSettings(context)
                    }) {
                        Text(
                            text = if (isBn) "App Info খুলুন" else "Open App Info",
                            style = MaterialTheme.typography.labelMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
            } else if (isAndroid13Plus) {
                Text(
                    text = if (isBn) {
                        "Play Store-এর বাইরে ইনস্টল করা অ্যাপে Android 'Allow restricted settings' অপশনটি প্রথমে লুকানো রাখে। নিচের ৩টি ধাপ অনুসরণ করুন:"
                    } else {
                        "For apps installed outside Play Store, Android hides 'Allow restricted settings' until you tap the toggle once. Follow these 3 quick steps:"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )

                GuideStepCard(
                    number = "1",
                    title = if (isBn) "আগে একবার চালু করার চেষ্টা করুন" else "Try turning it ON first",
                    body = when (target) {
                        RestrictedGuideTarget.ACCESSIBILITY ->
                            if (isBn) "নিচের বাটনে গিয়ে FocusLock চালু করতে ট্যাপ করুন, যাতে 'Restricted setting' পপআপটি আসে।"
                            else "Open Accessibility and tap FocusLock to trigger Android's 'Restricted setting' popup."
                        RestrictedGuideTarget.OVERLAY ->
                            if (isBn) "ওভারলে সেটিংস খুলে FocusLock চালু করতে ট্যাপ করুন (লক থাকলে পপআপ দেখাবে)।"
                            else "Open Overlay settings and try toggling FocusLock ON (if blocked, the popup appears)."
                        RestrictedGuideTarget.DEVICE_ADMIN ->
                            if (isBn) "Security সেটিংসের Device admin apps-এ FocusLock চালুর চেষ্টা করুন (বা আগে Accessibility ধাপটি সম্পন্ন করুন)।"
                            else "Open Security > Device admin apps and try enabling FocusLock once."
                    },
                )

                GuideStepCard(
                    number = "2",
                    title = if (isBn) "Allow restricted settings চালু করুন" else "Allow restricted settings",
                    body = if (isBn) {
                        "App Info খুলে উপরের ডানদিকের ⋮ মেনু (কিছু Xiaomi ফোনে নিচে) > 'Allow restricted settings' ট্যাপ করে PIN/ফিঙ্গারপ্রিন্ট দিয়ে নিশ্চিত করুন।"
                    } else {
                        "Open App Info, tap the top-right ⋮ menu (or bottom on some Xiaomi phones) > 'Allow restricted settings', and confirm with PIN/fingerprint."
                    },
                    actionLabel = if (isBn) "App Info খুলুন" else "Open App Info",
                    onAction = { PermissionManager.openAppInfoSettings(context) },
                )

                GuideStepCard(
                    number = "3",
                    title = if (isBn) "ফিরে এসে FocusLock ON করুন" else "Return & enable FocusLock",
                    body = when (target) {
                        RestrictedGuideTarget.ACCESSIBILITY ->
                            if (isBn) "এবার আবার Accessibility খুলে Downloaded/Installed apps > FocusLock অন করুন।"
                            else "Return to Accessibility > Downloaded/Installed apps and switch FocusLock ON."
                        RestrictedGuideTarget.OVERLAY ->
                            if (isBn) "এবার আবার Overlay সেটিংসে ফিরে এসে FocusLock অনুমতি দিন।"
                            else "Return to Overlay settings and switch FocusLock ON."
                        RestrictedGuideTarget.DEVICE_ADMIN ->
                            if (isBn) "এবার আবার Security > Device admin apps-এ ফিরে গিয়ে FocusLock অ্যাক্টিভেট করুন।"
                            else "Return to Security > Device admin apps and activate FocusLock."
                    },
                )

                FocusCard(
                    padding = 12.dp,
                    containerColor = FocusTheme.palette.surfaceElevated,
                    strokeColor = null,
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = AppIcons.Info,
                            contentDescription = null,
                            tint = FocusTheme.palette.accent,
                            modifier = Modifier.padding(top = 2.dp).size(15.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) {
                                "${oemGuidance.manufacturerName} টিপস: App Info-তে 'Pause app activity if unused' বন্ধ রাখুন এবং Battery Unrestricted করুন।"
                            } else {
                                "${oemGuidance.manufacturerName} tip: turn off 'Pause app activity if unused' in App Info and set Battery to Unrestricted."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }

                PrimaryActionButton(
                    text = openTargetLabel,
                    icon = AppIcons.ShieldCheck,
                    onClick = {
                        onDismiss()
                        onOpenTargetSettings()
                    },
                )

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenTargetSettings()
                        },
                    ) {
                        Text(
                            text = if (isBn) "আগেই চালু করেছি — সরাসরি খুলুন" else "Already allowed — open directly",
                            style = MaterialTheme.typography.labelMedium,
                            color = FocusTheme.palette.textSecondary,
                        )
                    }
                }
            } else {
                Text(
                    text = if (isBn) {
                        "অ্যাপ ব্লকিং সচল রাখতে নিচের বাটন থেকে FocusLock খুঁজে অনুমতি চালু করুন।"
                    } else {
                        "Open system settings below, locate FocusLock, and switch the permission ON."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
                PrimaryActionButton(
                    text = openTargetLabel,
                    icon = AppIcons.ShieldCheck,
                    onClick = {
                        onDismiss()
                        onOpenTargetSettings()
                    },
                )
            }

            Spacer(Modifier.height(FocusSpacing.xs))
        }
    }
}

@Composable
private fun GuideStepCard(
    number: String,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    FocusCard(
        padding = 12.dp,
        containerColor = FocusTheme.palette.surfaceElevated,
        strokeColor = FocusTheme.palette.surfaceStroke.copy(alpha = 0.6f),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(FocusTheme.palette.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = FocusTheme.palette.onAccent,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = FocusTheme.palette.textPrimary,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(4.dp))
                    SecondaryActionButton(
                        text = actionLabel,
                        onClick = onAction,
                    )
                }
            }
        }
    }
}
