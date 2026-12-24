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
import com.shawon.focuslock.core.designsystem.AppIcons
import com.shawon.focuslock.core.designsystem.EmptyStateView
import com.shawon.focuslock.core.designsystem.FocusChip
import com.shawon.focuslock.core.designsystem.FocusDivider
import com.shawon.focuslock.core.designsystem.FocusMotion
import com.shawon.focuslock.core.designsystem.FocusRadius
import com.shawon.focuslock.core.designsystem.FocusSpacing
import com.shawon.focuslock.core.designsystem.FocusTheme
import com.shawon.focuslock.core.designsystem.FocusTopBar
import com.shawon.focuslock.core.designsystem.StatusPill
import com.shawon.focuslock.core.guidance.HelpIconButton
import com.shawon.focuslock.core.guidance.LocalTourController
import com.shawon.focuslock.core.guidance.TourId
import com.shawon.focuslock.core.guidance.tourTarget
import com.shawon.focuslock.data.cache.AppCategory
import com.shawon.focuslock.data.cache.InstalledAppInfo
import com.shawon.focuslock.data.cache.InstalledAppsRepository

@Composable
fun AppPickerScreen(
    title: String,
    subtitle: String,
    initialSelected: Set<String>,
    installedAppsRepository: InstalledAppsRepository,
    allowAddingNew: Boolean = true,
    onSave: (Set<String>) -> Unit,
    onBack: () -> Unit,
) {
    val tour = LocalTourController.current
    BackHandler(onBack = onBack)

    val allApps by installedAppsRepository.apps.collectAsState()
    val isLoading by installedAppsRepository.isLoading.collectAsState()

    var selected by remember(initialSelected) { mutableStateOf(initialSelected) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    LaunchedEffect(Unit) {
        installedAppsRepository.loadApps(forceRefresh = false)
    }

    val filteredApps = remember(allApps, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        allApps.filter { app ->
            val catMatch = selectedCategory == null || app.category == selectedCategory
            val queryMatch = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            catMatch && queryMatch
        }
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
                            if (!allowAddingNew) {
                                StatusPill(
                                    label = "Locked",
                                    tint = FocusTheme.palette.accent,
                                    background = FocusTheme.palette.accentSoft,
                                    icon = AppIcons.Lock,
                                )
                            } else {
                                Text(
                                    text = "${selected.size} selected",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FocusTheme.palette.accent,
                                )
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
                        text = "${selected.size} app${if (selected.size == 1) "" else "s"} selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = FocusTheme.palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Button(
                        onClick = {
                            val finalSet = if (allowAddingNew) selected else selected.intersect(initialSelected)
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
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FocusSpacing.screenHorizontal)
                    .tourTarget(tour, "picker_search"),
                placeholder = { Text("Search apps...") },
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
                                contentDescription = "Clear search",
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

            Spacer(Modifier.height(10.dp))

            if (availableCategories.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = FocusSpacing.screenHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "all") {
                        FocusChip(
                            label = "All",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                        )
                    }
                    items(availableCategories, key = { it.name }) { category ->
                        FocusChip(
                            label = category.label,
                            selected = selectedCategory == category,
                            onClick = {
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
                    text = if (allowAddingNew) "${filteredApps.size} apps" else "Adding new apps locked",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allowAddingNew) FocusTheme.palette.textMuted else FocusTheme.palette.accent,
                )
                Row {
                    if (allowAddingNew) {
                        TextButton(
                            onClick = { selected = selected + filteredApps.map { it.packageName } },
                            enabled = filteredApps.isNotEmpty(),
                        ) {
                            Text("Select all", color = FocusTheme.palette.accent)
                        }
                    }
                    TextButton(
                        onClick = { selected = emptySet() },
                        enabled = selected.isNotEmpty(),
                    ) {
                        Text("Clear", color = FocusTheme.palette.textSecondary)
                    }
                }
            }

            FocusDivider()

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
                                text = "Loading apps...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FocusTheme.palette.textSecondary,
                            )
                        }
                    }
                }
                filteredApps.isEmpty() -> {
                    EmptyStateView(
                        icon = AppIcons.Search,
                        title = "No matching apps",
                        subtitle = "Try another keyword or clear filters.",
                        actionText = if (searchQuery.isNotEmpty() || selectedCategory != null) "Reset filters" else null,
                        onAction = {
                            searchQuery = ""
                            selectedCategory = null
                        },
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .tourTarget(tour, "picker_list"),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    ) {
                        items(filteredApps, key = { it.packageName }, contentType = { "app_row" }) { app ->
                            val isSelected = app.packageName in selected
                            val canToggle = isSelected || (allowAddingNew || app.packageName in initialSelected)
                            AppRowItem(
                                app = app,
                                isSelected = isSelected,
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

@Composable
private fun AppRowItem(
    app: InstalledAppInfo,
    isSelected: Boolean,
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
    val rowBg by animateColorAsState(
        targetValue = if (isSelected) FocusTheme.palette.accentSoft.copy(alpha = 0.45f) else FocusTheme.palette.background,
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
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            color = FocusTheme.palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(checkShape)
                .background(if (isSelected) FocusTheme.palette.accent else FocusTheme.palette.surface)
                .border(
                    BorderStroke(
                        width = 1.25.dp,
                        color = if (isSelected) FocusTheme.palette.accent else FocusTheme.palette.surfaceStroke,
                    ),
                    shape = checkShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = "Selected",
                    tint = FocusTheme.palette.onAccent,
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
