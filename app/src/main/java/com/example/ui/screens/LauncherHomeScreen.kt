package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppFolderEntity
import com.example.data.InstalledApp
import com.example.ui.LauncherUiModel
import com.example.ui.components.AppIconTile
import com.example.ui.components.FolderIconTile
import com.example.ui.components.WallpaperBackground
import com.example.ui.components.isWallpaperDark
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherHomeScreen(
    model: LauncherUiModel,
    onOpenCalculator: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenPrivateSpace: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongPress: (InstalledApp) -> Unit,
    onOpenFolder: (AppFolderEntity) -> Unit,
    onCreateFolder: () -> Unit,
    onReconfigureDefaultLauncher: () -> Unit
) {
    val prefs = model.prefs
    val darkWall = isWallpaperDark(prefs.wallpaperId)
    val fgColor = if (darkWall) Color.White else Color(0xFF141821)
    val mutedFg = if (darkWall) Color.White.copy(alpha = 0.78f) else Color(0xFF424B5C)
    val glassBg = if (darkWall) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, d 'de' MMMM", Locale.forLanguageTag("es-ES"))
            .format(Date(nowMillis))
            .replaceFirstChar { it.uppercase() }
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -120f) onOpenDrawer()
                        dragAccum = 0f
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                    }
                )
            }
    ) {
        WallpaperBackground(
            wallpaperId = prefs.wallpaperId,
            customWallpaperUri = prefs.customWallpaperUri,
            scrimAlpha = 0.14f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Top subtle launcher actions
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = glassBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenCalculator)
                        .testTag("home_calculator_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = "Abrir calculadora",
                            tint = fgColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Calculadora",
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onCreateFolder,
                        modifier = Modifier.testTag("home_new_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = "Nueva carpeta",
                            tint = fgColor
                        )
                    }
                    IconButton(
                        onClick = onOpenPrivateSpace,
                        modifier = Modifier.testTag("home_private_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Espacio privado",
                            tint = fgColor
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Ajustes",
                            tint = fgColor
                        )
                    }
                }
            }

            // Clock & Spanish Date Widget
            Spacer(modifier = Modifier.height(26.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = fgColor
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = mutedFg
                )
            }

            // Frosted Search Pill
            Spacer(modifier = Modifier.height(22.dp))
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = glassBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onOpenDrawer)
                    .testTag("home_search_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = mutedFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Buscar aplicaciones",
                        style = MaterialTheme.typography.bodyLarge,
                        color = mutedFg
                    )
                }
            }

            // Recovery banner shown only if Android changed the default Home away from Calculadora
            if (prefs.wasDefaultLauncher && !model.isDefaultLauncher) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = glassBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onReconfigureDefaultLauncher)
                        .testTag("home_restore_default_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Inicio predeterminado desactivado",
                                style = MaterialTheme.typography.titleSmall,
                                color = fgColor
                            )
                            Text(
                                text = "Toca para establecer Calculadora de nuevo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = mutedFg
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Activar",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Home Grid (Folders + Pinned Apps)
            LazyVerticalGrid(
                columns = GridCells.Fixed(prefs.gridColumns),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(model.folders, key = { "folder_${it.id}" }) { folder ->
                    FolderIconTile(
                        folder = folder,
                        apps = model.folderApps[folder.id].orEmpty(),
                        iconShapeMode = prefs.iconShape,
                        labelColor = fgColor,
                        onClick = { onOpenFolder(folder) },
                        onLongClick = { onOpenFolder(folder) }
                    )
                }
                items(model.homePinnedApps, key = { "app_${it.packageName}" }) { app ->
                    AppIconTile(
                        app = app,
                        iconShapeMode = prefs.iconShape,
                        showLabel = prefs.showLabels,
                        labelColor = fgColor,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onAppLongPress(app) }
                    )
                }
            }

            // Swipe indicator hint
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDrawer)
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(fgColor.copy(alpha = 0.4f))
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Bottom Frosted Dock
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = glassBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    model.dockApps.take(3).forEach { app ->
                        AppIconTile(
                            app = app,
                            iconShapeMode = prefs.iconShape,
                            showLabel = false,
                            labelColor = fgColor,
                            iconSize = 50.dp,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onAppLongPress(app) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Built-in Calculator Dock Shortcut
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenCalculator)
                            .padding(vertical = 8.dp)
                            .testTag("dock_calculator_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = "Calculadora",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    // App Drawer Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenDrawer)
                            .padding(vertical = 8.dp)
                            .testTag("dock_drawer_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Abrir menú de aplicaciones",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
