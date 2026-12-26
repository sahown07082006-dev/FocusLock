package com.shawon.focuslock.features.apps

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.EmptyStateView
import com.shawon.focuslock.core.designsystem.FocusChip
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusSegmentedControl
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.FocusTopBar
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.AutoStartTourEffect
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.core.i18n.PickerStrings
import com.shawon.focuslock.data.cache.AppCategory
import com.shawon.focuslock.data.cache.InstalledAppInfo
import com.shawon.focuslock.data.cache.InstalledAppsRepository
import com.shawon.focuslock.domain.model.BlockingMode

@Composable
fun AppPickerScreen(
    title: String,
    subtitle: String,
    initialSelected: Set<String>,
    installedAppsRepository: InstalledAppsRepository,
    allowAddingNew: Boolean = true,
    allowRemovingExisting: Boolean = true,
    blockingMode: BlockingMode = BlockingMode.ALLOWLIST,
    modeToggleVisible: Boolean = false,
    modeSwitchLocked: Boolean = false,
    onModeChange: ((BlockingMode) -> Unit)? = null,
    onSave: (Set<String>) -> Unit,
    onBack: () -> Unit,
) {
    val tour = LocalTourController.current
    val strings = FocusTheme.strings
    val pk = strings.picker
    val c = strings.common
    val isBlocklist = blockingMode == BlockingMode.BLOCKLIST
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    val allApps by installedAppsRepository.apps.collectAsState()
    val isLoading by installedAppsRepository.isLoading.collectAsState()

    var selected by remember(initialSelected, blockingMode) { mutableStateOf(initialSelected) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var showSelectedOnly by remember { mutableStateOf(false) }
    AutoStartTourEffect(TourId.APP_PICKER, enabled = !isLoading || allApps.isNotEmpty())

    LaunchedEffect(Unit) {
        installedAppsRepository.loadApps(forceRefresh = false)
    }

    val filteredApps = remember(allApps, searchQuery, selectedCategory, showSelectedOnly, selected) {
        val q = searchQuery.trim().lowercase()
        allApps.filter { app ->
            val selMatch = !showSelectedOnly || app.packageName in selected
            val catMatch = showSelectedOnly || selectedCategory == null || app.category == selectedCategory
            val queryMatch = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            selMatch && catMatch && queryMatch
        }
    }

    val duplicateLabels = remember(allApps) {
        allApps.groupingBy { it.label.lowercase() }.eachCount().filterValues { it > 1 }.keys
    }
    val availableCategories = remember(allApps) {
        AppCategory.entries.filter { cat -> allApps.any { it.category == cat } }
    }

    Scaffold(
        containerColor = FocusTheme.palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FocusTheme.palette.background)
                    .statusBarsPadding(),
            ) {
                FocusTopBar(
                    title = title,
                    onBack = onBack,
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            if (!allowAddingNew || !allowRemovingExisting) {
                                StatusPill(
                                    label = c.locked,
                                    tint = FocusTheme.palette.accent,
                                    background = FocusTheme.palette.accentSoft,
                                    icon = AppIcons.Lock,
                                )
                            } else {
                                Text(
                                    text = "${selected.size} ${pk.selectedSuffix}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FocusTheme.palette.accent,
                                )
                            }
                            IconButton(
                                onClick = { scope.launch { installedAppsRepository.loadApps(forceRefresh = true) } },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(AppIcons.Refresh, contentDescription = "Refresh", tint = FocusTheme.palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            HelpIconButton(onClick = { tour?.openHelpMenu(TourId.APP_PICKER) })
                        }
                    },
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FocusTheme.palette.background)
                    .navigationBarsPadding()
                    .padding(horizontal = FocusSpacing.screenHorizontal, vertical = FocusSpacing.md)
                    .tourTarget(tour, "picker_done_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(FocusRadius.card))
                        .background(FocusTheme.palette.accentSoft)
                        .border(
                            BorderStroke(0.75.dp, FocusTheme.palette.accent.copy(alpha = 0.25f)),
                            RoundedCornerShape(FocusRadius.card),
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${selected.size} ${if (selected.size == 1) pk.appSelectedOne else pk.appSelectedMany}",
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Button(
                        onClick = {
                            var finalSet = selected
                            if (!allowAddingNew) finalSet = finalSet.intersect(initialSelected)
                            if (!allowRemovingExisting) finalSet = finalSet.union(initialSelected)
                            onSave(finalSet)
                        },
                        shape = RoundedCornerShape(FocusRadius.md),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FocusTheme.palette.accent,
                            contentColor = FocusTheme.palette.onAccent,
                        ),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = c.done,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (modeToggleVisible && onModeChange != null) {
                FocusSegmentedControl(
                    options = listOf(
                        if (strings.isBangla) "অনুমোদিত" else "Allowlist",
                        if (strings.isBangla) "ব্লক তালিকা" else "Blocklist",
                    ),
                    selectedIndex = if (isBlocklist) 1 else 0,
                    onSelected = { idx ->
                        if (!modeSwitchLocked) {
                            onModeChange(if (idx == 1) BlockingMode.BLOCKLIST else BlockingMode.ALLOWLIST)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FocusSpacing.screenHorizontal)
                        .alpha(if (modeSwitchLocked) 0.55f else 1f),
                )
                Spacer(Modifier.height(6.dp))
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FocusTheme.palette.textSecondary,
                    modifier = Modifier.padding(horizontal = FocusSpacing.screenHorizontal),
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                text = if (isBlocklist) {
                    if (strings.isBangla) "টিপস: ওয়েবে ব্লক সাইট এড়াতে ব্রাউজারও ব্লক করুন • কল/কিবোর্ড/ঘড়ি সবসময় খোলা।"
                    else "Tip: Block browsers too for web sites • Calls, keyboard & clock stay exempt."
                } else {
                    if (strings.isBangla) "সবসময় অনুমোদিত: কল, কিবোর্ড, ঘড়ি ও ক্যালকুলেটর।"
                    else "Always allowed: Calls, keyboard, clock & calculator."
                },
                style = MaterialTheme.typography.labelSmall,
                color = FocusTheme.palette.textMuted,
                modifier = Modifier.padding(horizontal = FocusSpacing.screenHorizontal),
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FocusSpacing.screenHorizontal)
                    .tourTarget(tour, "picker_search"),
                placeholder = { Text(pk.searchPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(FocusRadius.md),
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = FocusTheme.palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = pk.clearSearchCd,
                                tint = FocusTheme.palette.textMuted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FocusTheme.palette.accent,
                    unfocusedBorderColor = FocusTheme.palette.surfaceStroke,
                    focusedContainerColor = FocusTheme.palette.surface,
                    unfocusedContainerColor = FocusTheme.palette.surface,
                    focusedTextColor = FocusTheme.palette.textPrimary,
                    unfocusedTextColor = FocusTheme.palette.textPrimary,
                    focusedPlaceholderColor = FocusTheme.palette.textMuted,
                    unfocusedPlaceholderColor = FocusTheme.palette.textMuted,
                    cursorColor = FocusTheme.palette.accent,
                ),
            )

            Spacer(Modifier.height(6.dp))

            Column(modifier = Modifier.fillMaxWidth().tourTarget(tour, "picker_categories")) {
            if (availableCategories.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = FocusSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "all") {
                        FocusChip(
                            label = pk.allCategory,
                            selected = !showSelectedOnly && selectedCategory == null,
                            onClick = {
                                showSelectedOnly = false
                                selectedCategory = null
                            },
                        )
                    }
                    item(key = "selected_only") {
                        FocusChip(
                            label = if (strings.isBangla) "নির্বাচিত (${selected.size})" else "Selected (${selected.size})",
                            selected = showSelectedOnly,
                            onClick = {
                                showSelectedOnly = !showSelectedOnly
                                if (showSelectedOnly) selectedCategory = null
                            },
                        )
                    }
                    items(availableCategories, key = { it.name }) { category ->
                        FocusChip(
                            label = category.localizedLabel(pk),
                            selected = !showSelectedOnly && selectedCategory == category,
                            onClick = {
                                showSelectedOnly = false
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FocusSpacing.screenHorizontal),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        !allowAddingNew -> pk.addingLocked
                        !allowRemovingExisting -> if (strings.isBangla) "ব্লক করা অ্যাপ বাদ দেওয়া লক" else "Removing blocked apps locked"
                        else -> "${filteredApps.size} ${pk.appsCountSuffix}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allowAddingNew && allowRemovingExisting) FocusTheme.palette.textMuted else FocusTheme.palette.accent,
                )
                Row {
                    if (allowAddingNew) {
                        TextButton(
                            onClick = { selected = selected + filteredApps.map { it.packageName } },
                            enabled = filteredApps.isNotEmpty(),
                        ) {
                            Text(pk.selectAll, color = FocusTheme.palette.accent)
                        }
                    }
                    TextButton(
                        onClick = { selected = if (allowRemovingExisting) emptySet() else selected.intersect(initialSelected) },
                        enabled = selected.isNotEmpty() && allowRemovingExisting,
                    ) {
                        Text(pk.clear, color = FocusTheme.palette.textSecondary)
                    }
                }
            }

            }

            FocusDivider()

            Box(modifier = Modifier.weight(1f).fillMaxWidth().tourTarget(tour, "picker_list")) {
            when {
                isLoading && allApps.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = FocusTheme.palette.accent,
                                strokeWidth = 2.5.dp,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = pk.loadingApps,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FocusTheme.palette.textSecondary,
                            )
                        }
                    }
                }
                filteredApps.isEmpty() -> {
                    EmptyStateView(
                        icon = AppIcons.Search,
                        title = pk.noMatchingTitle,
                        subtitle = pk.noMatchingSub,
                        actionText = if (searchQuery.isNotEmpty() || selectedCategory != null || showSelectedOnly) pk.resetFilters else null,
                        onAction = {
                            searchQuery = ""
                            selectedCategory = null
                            showSelectedOnly = false
                        },
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    ) {
                        items(filteredApps, key = { it.packageName }, contentType = { "app_row" }) { app ->
                            val isSelected = app.packageName in selected
                            val canToggle = if (isSelected) (allowRemovingExisting || app.packageName !in initialSelected) else (allowAddingNew || app.packageName in initialSelected)
                            AppRowItem(
                                app = app,
                                isSelected = isSelected,
                                isBlocklist = isBlocklist,
                                showPackageName = app.label.lowercase() in duplicateLabels,
                                canToggle = canToggle,
                                installedAppsRepository = installedAppsRepository,
                                onToggle = {
                                    if (canToggle) {
                                        selected = if (isSelected) selected - app.packageName else selected + app.packageName
                                    }
                                },
                            )
                            FocusDivider(horizontalPadding = FocusSpacing.screenHorizontal)
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun AppRowItem(
    app: InstalledAppInfo,
    isSelected: Boolean,
    isBlocklist: Boolean = false,
    showPackageName: Boolean = false,
    canToggle: Boolean,
    installedAppsRepository: InstalledAppsRepository,
    onToggle: () -> Unit,
) {
    var iconBitmap by remember(app.packageName) {
        mutableStateOf<ImageBitmap?>(installedAppsRepository.getCachedIcon(app.packageName))
    }
    if (iconBitmap == null) {
        LaunchedEffect(app.packageName) {
            iconBitmap = installedAppsRepository.loadIcon(app.packageName)
        }
    }

    val animate = FocusTheme.animationsEnabled
    val duration = FocusMotion.duration(FocusMotion.FAST_MS, animate)
    val activeBg = if (isBlocklist) FocusTheme.palette.dangerSoft.copy(alpha = 0.55f) else FocusTheme.palette.accentSoft.copy(alpha = 0.45f)
    val activeAccent = if (isBlocklist) FocusTheme.palette.danger else FocusTheme.palette.accent
    val rowBg by animateColorAsState(
        targetValue = if (isSelected) activeBg else FocusTheme.palette.background,
        animationSpec = tween(duration, easing = FocusMotion.Easing),
        label = "appRowBg",
    )
    val checkScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.72f,
        animationSpec = tween(duration, easing = FocusMotion.Easing),
        label = "checkScale",
    )
    val checkShape = RoundedCornerShape(6.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .alpha(if (canToggle) 1f else 0.52f)
            .clickable(enabled = canToggle, onClick = onToggle)
            .padding(horizontal = FocusSpacing.screenHorizontal, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(FocusTheme.palette.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = FocusTheme.palette.textSecondary,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = FocusTheme.palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showPackageName) {
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = FocusTheme.palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(checkShape)
                .background(if (isSelected) activeAccent else FocusTheme.palette.surface)
                .border(
                    BorderStroke(
                        width = 1.25.dp,
                        color = if (isSelected) activeAccent else FocusTheme.palette.surfaceStroke,
                    ),
                    shape = checkShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = if (isBlocklist) AppIcons.Close else AppIcons.Check,
                    contentDescription = FocusTheme.strings.picker.selectedCd,
                    tint = if (isBlocklist) FocusTheme.palette.textPrimary else FocusTheme.palette.onAccent,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            scaleX = checkScale
                            scaleY = checkScale
                        },
                )
            }
        }
    }
}

private fun AppCategory.localizedLabel(pk: PickerStrings): String = when (this) {
    AppCategory.SOCIAL -> pk.catSocial
    AppCategory.VIDEO -> pk.catVideo
    AppCategory.GAMES -> pk.catGames
    AppCategory.AUDIO -> pk.catAudio
    AppCategory.PRODUCTIVITY -> pk.catProductivity
    AppCategory.OTHER -> pk.catOther
}
