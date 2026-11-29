package com.hammoudalouai.coolraybattle.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hammoudalouai.coolraybattle.R
import com.hammoudalouai.coolraybattle.launcher.InstalledAppInfo
import com.hammoudalouai.coolraybattle.ui.components.AutomotiveCard
import com.hammoudalouai.coolraybattle.ui.theme.battleColors
import com.hammoudalouai.coolraybattle.ui.theme.rememberBattleHapticTrigger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppsDrawerScreen(
    apps: List<InstalledAppInfo>,
    drawerColumns: Int = 5,
    pinnedPackages: List<String> = emptyList(),
    recentPackages: List<String> = emptyList(),
    hiddenPackages: Set<String> = emptySet(),
    onLaunchApp: (String) -> Unit,
    onRefreshApps: () -> Unit,
    onTogglePinApp: (String) -> Unit = {},
    onToggleHideApp: (String) -> Unit = {},
    onSetDrawerColumns: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptic = rememberBattleHapticTrigger()
    val colors = MaterialTheme.battleColors

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showHiddenDialog by rememberSaveable { mutableStateOf(false) }

    val openAppInfo: (String) -> Unit = { pkg ->
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", pkg, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    val visibleApps = remember(apps, hiddenPackages) {
        apps.filterNot { it.packageName in hiddenPackages }
    }
    val filteredApps = remember(visibleApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) visibleApps
        else visibleApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }
    val pinnedApps = remember(visibleApps, pinnedPackages) {
        val byPkg = visibleApps.associateBy { it.packageName }
        pinnedPackages.mapNotNull { byPkg[it] }
    }
    val recentApps = remember(visibleApps, recentPackages) {
        val byPkg = visibleApps.associateBy { it.packageName }
        recentPackages.mapNotNull { byPkg[it] }.take(8)
    }
    val hiddenApps = remember(apps, hiddenPackages) {
        apps.filter { it.packageName in hiddenPackages }
    }
    val safeColumns = drawerColumns.coerceIn(3, 6)

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("apps_drawer_screen")
    ) {
        AutomotiveCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.apps_drawer_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${visibleApps.size} apps • Long-press any icon to Pin, Inspect, or Hide",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.slateTelemetry
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hiddenApps.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showHiddenDialog = true },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hidden (${hiddenApps.size})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(
                        onClick = { haptic(true); onRefreshApps() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload installed apps",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.apps_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focusManager.clearFocus()
                        filteredApps.firstOrNull()?.let { onLaunchApp(it.packageName) }
                    })
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(3, 4, 5, 6).forEach { cols ->
                        FilterChip(
                            selected = safeColumns == cols,
                            onClick = { haptic(true); onSetDrawerColumns(cols) },
                            label = { Text("${cols}c", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (apps.isEmpty()) "Loading installed Android apps..." else "No matching apps found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.slateTelemetry
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(safeColumns),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (searchQuery.isBlank() && pinnedApps.isNotEmpty()) {
                    item(span = { GridItemSpan(safeColumns) }) {
                        Text(
                            text = "PINNED FAVORITES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(pinnedApps, key = { "pinned_${it.packageName}" }) { app ->
                        AppLauncherTile(
                            app = app,
                            isPinned = true,
                            onClick = { haptic(true); onLaunchApp(app.packageName) },
                            onTogglePin = { haptic(false); onTogglePinApp(app.packageName) },
                            onAppInfo = { openAppInfo(app.packageName) },
                            onToggleHide = { haptic(false); onToggleHideApp(app.packageName) }
                        )
                    }
                }

                if (searchQuery.isBlank() && recentApps.isNotEmpty()) {
                    item(span = { GridItemSpan(safeColumns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "RECENT APPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.slateTelemetry
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(recentApps, key = { "recent_${it.packageName}" }) { recent ->
                                    Box(modifier = Modifier.width(104.dp)) {
                                        AppLauncherTile(
                                            app = recent,
                                            isPinned = recent.packageName in pinnedPackages,
                                            onClick = { haptic(true); onLaunchApp(recent.packageName) },
                                            onTogglePin = { haptic(false); onTogglePinApp(recent.packageName) },
                                            onAppInfo = { openAppInfo(recent.packageName) },
                                            onToggleHide = { haptic(false); onToggleHideApp(recent.packageName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(safeColumns) }) {
                    Text(
                        text = if (searchQuery.isBlank()) "ALL APPS (A-Z)" else "MATCHING APPS (${filteredApps.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.slateTelemetry
                    )
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    AppLauncherTile(
                        app = app,
                        isPinned = app.packageName in pinnedPackages,
                        onClick = { haptic(true); onLaunchApp(app.packageName) },
                        onTogglePin = { haptic(false); onTogglePinApp(app.packageName) },
                        onAppInfo = { openAppInfo(app.packageName) },
                        onToggleHide = { haptic(false); onToggleHideApp(app.packageName) }
                    )
                }
            }
        }
    }

    if (showHiddenDialog) {
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            containerColor = colors.graphite,
            title = { Text("Hidden Apps", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hiddenApps.isEmpty()) {
                        Text("No apps are currently hidden.", style = MaterialTheme.typography.bodySmall, color = colors.slateTelemetry)
                    } else {
                        hiddenApps.forEach { hidden ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(hidden.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onToggleHideApp(hidden.packageName) }) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenDialog = false }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLauncherTile(
    app: InstalledAppInfo,
    isPinned: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onAppInfo: () -> Unit,
    onToggleHide: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.battleColors
    var iconBitmap by remember(app.packageName) { mutableStateOf<ImageBitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(app.packageName) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(app.packageName)
                drawable.toSafeBitmap()?.asImageBitmap()
            }.getOrNull()
        }
        iconBitmap = loaded
    }

    Box {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
                .testTag("drawer_app_${app.packageName}"),
            shape = RoundedCornerShape(16.dp),
            color = colors.graphite,
            border = BorderStroke(
                width = 1.dp,
                color = if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else colors.borderHairline
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(13.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap!!,
                            contentDescription = app.label,
                            modifier = Modifier.size(44.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(colors.elevatedSurface, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = app.label,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Open ${app.label}") },
                onClick = { menuExpanded = false; onClick() }
            )
            DropdownMenuItem(
                text = { Text(if (isPinned) "Unpin from Favorites" else "Pin to Favorites") },
                onClick = { menuExpanded = false; onTogglePin() }
            )
            DropdownMenuItem(
                text = { Text("App Info & Permissions") },
                onClick = { menuExpanded = false; onAppInfo() }
            )
            DropdownMenuItem(
                text = { Text("Hide from Drawer") },
                onClick = { menuExpanded = false; onToggleHide() }
            )
        }
    }
}

private fun Drawable.toSafeBitmap(): Bitmap? {
    return try {
        if (this is BitmapDrawable && bitmap != null) {
            bitmap
        } else {
            val w = intrinsicWidth.coerceIn(48, 128)
            val h = intrinsicHeight.coerceIn(48, 128)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            bmp
        }
    } catch (_: Exception) {
        null
    }
}
