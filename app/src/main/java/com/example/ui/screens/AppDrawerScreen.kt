package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.InstalledApp
import com.example.ui.LauncherUiModel
import com.example.ui.components.AppIconTile
import com.example.ui.components.WallpaperBackground
import com.example.ui.components.isWallpaperDark

@Composable
fun AppDrawerScreen(
    model: LauncherUiModel,
    searchQuery: String,
    isSelectionMode: Boolean,
    selectedPackages: Set<String>,
    onSearchChange: (String) -> Unit,
    onToggleSelectionMode: () -> Unit,
    onToggleAppSelection: (String) -> Unit,
    onHideSelected: () -> Unit,
    onCreateFolder: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongPress: (InstalledApp) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onBack: () -> Unit
) {
    val prefs = model.prefs
    val darkWall = isWallpaperDark(prefs.wallpaperId)
    val fgColor = if (darkWall) Color.White else Color(0xFF141821)
    val mutedFg = if (darkWall) Color.White.copy(alpha = 0.72f) else Color(0xFF5D6677)
    val fieldBg = if (darkWall) Color(0xFF121826).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.88f)

    val filteredApps = remember(model.visibleApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) model.visibleApps
        else model.visibleApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackground(
            wallpaperId = prefs.wallpaperId,
            customWallpaperUri = prefs.customWallpaperUri,
            scrimAlpha = if (darkWall) 0.52f else 0.0f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("drawer_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Regresar",
                        tint = fgColor
                    )
                }
                Text(
                    text = if (isSelectionMode) "${selectedPackages.size} seleccionadas" else "Aplicaciones",
                    style = MaterialTheme.typography.titleLarge,
                    color = fgColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCreateFolder,
                    modifier = Modifier.testTag("drawer_new_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = "Nueva carpeta",
                        tint = fgColor
                    )
                }
                IconButton(
                    onClick = onOpenHiddenApps,
                    modifier = Modifier.testTag("drawer_hidden_apps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Aplicaciones ocultas",
                        tint = fgColor
                    )
                }
                IconButton(
                    onClick = onToggleSelectionMode,
                    modifier = Modifier.testTag("drawer_select_mode_button")
                ) {
                    Icon(
                        imageVector = if (isSelectionMode) Icons.Rounded.Close else Icons.Rounded.CheckBox,
                        contentDescription = if (isSelectionMode) "Salir de selección" else "Seleccionar aplicaciones",
                        tint = fgColor
                    )
                }
            }

            // Search bar
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Buscar aplicaciones", color = mutedFg) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = mutedFg) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = mutedFg)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    focusedTextColor = fgColor,
                    unfocusedTextColor = fgColor,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle helper tip for Selection / Hiding
            if (isSelectionMode) {
                Text(
                    text = "Toca las aplicaciones que deseas ocultar del menú y presiona «Ocultar».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedFg,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            // App Grid
            Box(modifier = Modifier.weight(1f)) {
                when {
                    model.isLoadingApps -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            CircularProgressIndicator(color = fgColor)
                        }
                    }
                    filteredApps.isEmpty() -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = mutedFg,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (searchQuery.isNotEmpty()) "Sin coincidencias" else "No hay aplicaciones visibles",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = fgColor
                                )
                                Text(
                                    text = if (searchQuery.isNotEmpty()) "Prueba con otro nombre." else "Revisa tus aplicaciones ocultas o instala apps.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mutedFg,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(prefs.gridColumns),
                            contentPadding = PaddingValues(top = 6.dp, bottom = if (isSelectionMode) 90.dp else 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconShapeMode = prefs.iconShape,
                                    showLabel = prefs.showLabels,
                                    labelColor = fgColor,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = app.packageName in selectedPackages,
                                    onClick = {
                                        if (isSelectionMode) onToggleAppSelection(app.packageName)
                                        else onLaunchApp(app)
                                    },
                                    onLongClick = {
                                        if (!isSelectionMode) onAppLongPress(app)
                                    }
                                )
                            }
                        }
                    }
                }

                // Bottom Selection Bar with explicit «Ocultar» button
                androidx.compose.animation.AnimatedVisibility(
                    visible = isSelectionMode,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it }),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            TextButton(onClick = onToggleSelectionMode) {
                                Text("Cancelar")
                            }
                            Button(
                                onClick = onHideSelected,
                                enabled = selectedPackages.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.testTag("hide_selected_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ocultar (${selectedPackages.size})")
                            }
                        }
                    }
                }
            }
        }
    }
}
