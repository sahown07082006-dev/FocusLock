package com.shawon.focuslock.features.share

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.FocusCard
import com.shawon.focuslock.core.designsystem.FocusChip
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusSwitch
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.PrimaryActionButton
import com.shawon.focuslock.core.designsystem.SecondaryActionButton
import com.shawon.focuslock.core.share.CommunityLinks
import com.shawon.focuslock.core.share.ShareCardMode
import com.shawon.focuslock.core.share.ShareCardRenderer
import com.shawon.focuslock.core.share.ShareCardTheme
import com.shawon.focuslock.domain.model.SessionRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardSheet(
    sessions: List<SessionRecord>,
    dailyGoalMinutes: Int,
    qualifyingMinutesPerDay: Int,
    initialMode: ShareCardMode = ShareCardMode.TODAY,
    initialNote: String = "",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = FocusTheme.strings.isBangla
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    val isDark = FocusTheme.palette.isDark
    var cardTheme by remember(isDark) {
        mutableStateOf(if (isDark) ShareCardTheme.DARK_SAGE else ShareCardTheme.LIGHT_EDITORIAL)
    }
    var customNote by remember(initialNote) { mutableStateOf(initialNote.take(60)) }
    var showBlocked by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    val cardData = remember(mode, sessions, dailyGoalMinutes, qualifyingMinutesPerDay, isBn) {
        ShareCardRenderer.buildData(
            mode = mode,
            sessions = sessions,
            dailyGoalMinutes = dailyGoalMinutes,
            qualifyingMinutesPerDay = qualifyingMinutesPerDay,
            isBangla = isBn,
        )
    }

    val previewBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = cardData,
        key2 = cardTheme,
        key3 = Triple(customNote, showBlocked, isBn),
    ) {
        if (value != null && customNote.isNotEmpty()) {
            delay(180L)
        }
        value = withContext(Dispatchers.Default) {
            ShareCardRenderer.render(
                context = context,
                data = cardData,
                theme = cardTheme,
                isBangla = isBn,
                customNote = customNote,
                showBlockedCount = showBlocked,
            )
        }
    }

    val modes = remember { ShareCardMode.entries }
    val modeLabels = listOf(
        ShareCardMode.TODAY to (if (isBn) "আজ" else "Today"),
        ShareCardMode.WEEK to (if (isBn) "7 দিন" else "7 Days"),
        ShareCardMode.MONTH to (if (isBn) "30 দিন" else "30 Days"),
        ShareCardMode.ALL_TIME to (if (isBn) "সর্বমোট" else "All Time"),
        ShareCardMode.PROMO to (if (isBn) "অ্যাপ কার্ড" else "App Card"),
    ).toMap()

    val themeOptions = listOf(
        if (isBn) "ডার্ক" else "Dark",
        if (isBn) "লাইট" else "Light",
        if (isBn) "চারকোল" else "Charcoal",
    )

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
            Text(
                text = if (isBn) "ফটো কার্ড শেয়ার করুন" else "Share photo card",
                style = MaterialTheme.typography.titleLarge,
                color = FocusTheme.palette.textPrimary,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modes, key = { it.name }) { item ->
                    FocusChip(
                        label = modeLabels[item] ?: item.name,
                        selected = mode == item,
                        onClick = { mode = item },
                    )
                }
            }

            // Live 1080x1350 (4:5) preview
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .align(Alignment.CenterHorizontally)
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(FocusRadius.card))
                    .background(FocusTheme.palette.surfaceElevated)
                    .border(BorderStroke(0.8.dp, FocusTheme.palette.surfaceStroke), RoundedCornerShape(FocusRadius.card)),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Share card preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CircularProgressIndicator(
                        color = FocusTheme.palette.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            if (!cardData.hasRealData) {
                FocusCard(
                    padding = 12.dp,
                    containerColor = FocusTheme.palette.warningSoft,
                    strokeColor = FocusTheme.palette.warning.copy(alpha = 0.4f),
                ) {
                    Text(
                        text = if (isBn) {
                            "এই সময়ে এখনো কোনো ফোকাস সেশন নেই। আগে একটি সেশন সম্পন্ন করুন অথবা 'সর্বমোট' / 'অ্যাপ কার্ড' বেছে নিন।"
                        } else {
                            "No focus sessions recorded for this period yet. Complete a session first, or switch to All Time / App Card."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textSecondary,
                    )
                }
            }

            FocusSegmentedControl(
                options = themeOptions,
                selectedIndex = ShareCardTheme.entries.indexOf(cardTheme).coerceAtLeast(0),
                onSelected = { idx ->
                    cardTheme = ShareCardTheme.entries.getOrElse(idx) { ShareCardTheme.DARK_SAGE }
                },
            )

            if (mode != ShareCardMode.PROMO) {
                OutlinedTextField(
                    value = customNote,
                    onValueChange = { if (it.length <= 60) customNote = it },
                    singleLine = true,
                    shape = RoundedCornerShape(FocusRadius.md),
                    label = {
                        Text(if (isBn) "ছোট নোট (ঐচ্ছিক)" else "Short note (optional)")
                    },
                    placeholder = {
                        Text(if (isBn) "যেমন: HSC ফিজিক্স শেষ!" else "e.g., 2h deep study done!")
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FocusTheme.palette.accent,
                        unfocusedBorderColor = FocusTheme.palette.surfaceStroke,
                        focusedLabelColor = FocusTheme.palette.accent,
                        unfocusedLabelColor = FocusTheme.palette.textMuted,
                        focusedTextColor = FocusTheme.palette.textPrimary,
                        unfocusedTextColor = FocusTheme.palette.textPrimary,
                        cursorColor = FocusTheme.palette.accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isBn) "আটকানো বিভ্রান্তির সংখ্যা দেখান" else "Show blocked count",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FocusTheme.palette.textPrimary,
                    )
                    FocusSwitch(checked = showBlocked, onCheckedChange = { showBlocked = it })
                }
            }

            val canExport = cardData.hasRealData && previewBitmap != null && !isBusy

            PrimaryActionButton(
                text = if (isBn) "কার্ড শেয়ার করুন" else "Share card",
                icon = AppIcons.Share,
                enabled = canExport,
                onClick = {
                    val bmp = previewBitmap ?: return@PrimaryActionButton
                    isBusy = true
                    scope.launch {
                        val fileResult = withContext(Dispatchers.IO) {
                            runCatching { ShareCardRenderer.writeToCachePng(context, bmp) }
                        }
                        isBusy = false
                        fileResult.onSuccess { file ->
                            val caption = ShareCardRenderer.buildCaption(cardData, isBn)
                            ShareCardRenderer.copyCaption(context, caption)
                            ShareCardRenderer.sharePng(context, file, caption)
                        }.onFailure {
                            val err = if (isBn) "ছবি তৈরি করা যায়নি।" else "Could not prepare share image."
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )

            SecondaryActionButton(
                text = if (isBn) "সেভ করে Facebook গ্রুপ খুলুন" else "Save & open Facebook group",
                icon = AppIcons.Community,
                enabled = canExport,
                onClick = {
                    val bmp = previewBitmap ?: return@SecondaryActionButton
                    isBusy = true
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) { ShareCardRenderer.saveToGallery(context, bmp) }
                        val caption = ShareCardRenderer.buildCaption(cardData, isBn)
                        ShareCardRenderer.copyCaption(context, caption)
                        isBusy = false
                        val msg = if (saved) {
                            if (isBn) "ছবি গ্যালারিতে সেভ ও ক্যাপশন কপি হয়েছে—গ্রুপে পোস্ট করুন!" else "Saved to Gallery & caption copied — paste in group!"
                        } else {
                            if (isBn) "ক্যাপশন কপি হয়েছে। Share বাটন দিয়ে ছবি পোস্ট করুন।" else "Caption copied. Use Share card to post image."
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        CommunityLinks.openUrl(context, CommunityLinks.FACEBOOK_GROUP)
                    }
                },
            )

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(
                    enabled = canExport,
                    onClick = {
                        val bmp = previewBitmap ?: return@TextButton
                        isBusy = true
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) { ShareCardRenderer.saveToGallery(context, bmp) }
                            isBusy = false
                            val msg = if (saved) {
                                if (isBn) "গ্যালারিতে সেভ হয়েছে (Pictures/FocusLock)" else "Saved to Pictures/FocusLock"
                            } else {
                                if (isBn) "সেভ করা যায়নি" else "Could not save image"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(
                        text = if (isBn) "শুধু গ্যালারিতে সেভ করুন" else "Save to gallery only",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canExport) FocusTheme.palette.textSecondary else FocusTheme.palette.textMuted,
                    )
                }
            }

            Spacer(Modifier.height(FocusSpacing.xs))
        }
    }
}
