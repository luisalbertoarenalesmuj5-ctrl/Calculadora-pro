package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.IconShapeMode
import com.example.data.ThemeMode
import com.example.ui.LauncherUiModel

@Composable
fun SettingsScreen(
    model: LauncherUiModel,
    onBack: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenSystemHomeSettings: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetWallpaper: (String, String?) -> Unit,
    onSetIconShape: (IconShapeMode) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetShowLabels: (Boolean) -> Unit,
    onSetOpenHomeOnLaunch: (Boolean) -> Unit,
    onSetSecretPinInCalc: (Boolean) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetupOrChangePin: () -> Unit,
    onOpenPrivateSpace: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenManageApps: () -> Unit,
    onRequestReset: () -> Unit
) {
    val prefs = model.prefs
    var confirmReset by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onSetWallpaper("custom", it.toString()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Regresar")
            }
            Text(
                text = "Ajustes",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. General & Default Launcher
            item {
                SettingsGroupCard(title = "Configuración general") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (model.isDefaultLauncher) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Home,
                                    contentDescription = null,
                                    tint = if (model.isDefaultLauncher) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val currentLabel = model.currentDefaultLauncherLabel
                            Text(
                                text = when {
                                    model.isDefaultLauncher -> "Inicio predeterminado activo"
                                    prefs.wasDefaultLauncher -> "Inicio cambiado por el sistema"
                                    else -> "Inicio predeterminado"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = when {
                                    model.isDefaultLauncher ->
                                        "Permanece activo al presionar Inicio, desbloquear o reiniciar el teléfono hasta que decidas cambiarlo."
                                    !currentLabel.isNullOrBlank() ->
                                        "Activo actualmente: $currentLabel. Puedes establecer Calculadora mediante las opciones oficiales de Android."
                                    else ->
                                        "Usa las opciones oficiales de Android para establecer Calculadora o volver al inicio original. No requiere permisos de administrador ni accesibilidad."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp)
                    ) {
                        Button(
                            onClick = onSetDefaultLauncher,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("set_default_launcher_button")
                        ) {
                            Text(
                                text = if (model.isDefaultLauncher) "Cambiar inicio" else "Establecer inicio",
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenSystemHomeSettings,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("restore_system_launcher_button")
                        ) {
                            Text("Volver al original", maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        icon = Icons.Rounded.Smartphone,
                        title = "Abrir pantalla de inicio al iniciar",
                        subtitle = if (prefs.openHomeOnAppLaunch) "Abre el lanzador primero" else "Abre la calculadora primero",
                        checked = prefs.openHomeOnAppLaunch,
                        onCheckedChange = onSetOpenHomeOnLaunch
                    )
                }
            }

            // 2. Appearance & Customization
            item {
                SettingsGroupCard(title = "Apariencia") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Tema", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectableChip(
                                label = "Sistema",
                                icon = Icons.Rounded.Smartphone,
                                selected = prefs.themeMode == ThemeMode.SYSTEM,
                                modifier = Modifier.weight(1f),
                                onClick = { onSetThemeMode(ThemeMode.SYSTEM) }
                            )
                            SelectableChip(
                                label = "Claro",
                                icon = Icons.Rounded.LightMode,
                                selected = prefs.themeMode == ThemeMode.LIGHT,
                                modifier = Modifier.weight(1f),
                                onClick = { onSetThemeMode(ThemeMode.LIGHT) }
                            )
                            SelectableChip(
                                label = "Oscuro",
                                icon = Icons.Rounded.DarkMode,
                                selected = prefs.themeMode == ThemeMode.DARK,
                                modifier = Modifier.weight(1f),
                                onClick = { onSetThemeMode(ThemeMode.DARK) }
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Fondo de pantalla", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val wallpapers = listOf(
                            WallpaperOption("cobalt", "Cobalto", R.drawable.img_wall_cobalt),
                            WallpaperOption("aurora", "Aurora", R.drawable.img_wall_aurora),
                            WallpaperOption("obsidian", "Obsidiana", R.drawable.img_wall_obsidian),
                            WallpaperOption("emerald_mist", "Esmeralda", null),
                            WallpaperOption("minimal_light", "Claro suave", null)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(wallpapers, key = { it.id }) { option ->
                                val selected = prefs.wallpaperId == option.id
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 92.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable { onSetWallpaper(option.id, null) }
                                    ) {
                                        if (option.resId != null) {
                                            val preview = if (LocalInspectionMode.current) painterResource(option.resId) else null
                                            AsyncImage(
                                                model = option.resId,
                                                contentDescription = option.label,
                                                placeholder = preview,
                                                error = preview,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            val brush = if (option.id == "emerald_mist") {
                                                Brush.linearGradient(listOf(Color(0xFF0C2A2A), Color(0xFF103F3A)))
                                            } else {
                                                Brush.verticalGradient(listOf(Color(0xFFEEF3FA), Color(0xFFE1E8F5)))
                                            }
                                            Box(modifier = Modifier.fillMaxSize().background(brush))
                                        }
                                        if (selected) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(option.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            item {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 92.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .border(
                                                width = if (prefs.wallpaperId == "custom") 3.dp else 1.dp,
                                                color = if (prefs.wallpaperId == "custom") MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("pick_custom_wallpaper_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = "Elegir foto de galería",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Galería", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Forma de iconos", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectableChip("Suave", null, prefs.iconShape == IconShapeMode.SQUIRCLE, Modifier.weight(1f)) {
                                onSetIconShape(IconShapeMode.SQUIRCLE)
                            }
                            SelectableChip("Círculo", null, prefs.iconShape == IconShapeMode.CIRCLE, Modifier.weight(1f)) {
                                onSetIconShape(IconShapeMode.CIRCLE)
                            }
                            SelectableChip("Cuadro", null, prefs.iconShape == IconShapeMode.ROUNDED, Modifier.weight(1f)) {
                                onSetIconShape(IconShapeMode.ROUNDED)
                            }
                        }

                        Text("Columnas del menú", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SelectableChip("4 columnas", null, prefs.gridColumns == 4, Modifier.weight(1f)) {
                                onSetGridColumns(4)
                            }
                            SelectableChip("5 columnas", null, prefs.gridColumns == 5, Modifier.weight(1f)) {
                                onSetGridColumns(5)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        icon = Icons.Rounded.Apps,
                        title = "Mostrar nombres de aplicaciones",
                        subtitle = "Etiquetas debajo de los iconos en el menú e inicio",
                        checked = prefs.showLabels,
                        onCheckedChange = onSetShowLabels
                    )
                }
            }

            // 3. Security & Privacy
            item {
                SettingsGroupCard(title = "Seguridad y privacidad") {
                    SettingsNavRow(
                        icon = Icons.Rounded.Key,
                        title = if (prefs.isPinConfigured) "Cambiar PIN secreto" else "Crear PIN secreto",
                        subtitle = if (prefs.isPinConfigured) "PIN activo y cifrado localmente" else "Requerido para espacio privado y apps ocultas",
                        onClick = onSetupOrChangePin
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsToggleRow(
                        icon = Icons.Rounded.Lock,
                        title = "Desbloquear escribiendo PIN en Calculadora",
                        subtitle = "Escribe tu PIN y presiona «=» para entrar al espacio privado",
                        checked = prefs.secretPinInCalc,
                        onCheckedChange = onSetSecretPinInCalc
                    )
                    if (model.isBiometricAvailable) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            icon = Icons.Rounded.Fingerprint,
                            title = "Usar huella digital",
                            subtitle = "Alternativa rápida al PIN en áreas protegidas",
                            checked = prefs.biometricEnabled,
                            onCheckedChange = onSetBiometricEnabled
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Rounded.Lock,
                        title = "Abrir espacio privado",
                        subtitle = "${model.privateApps.size} accesos directos",
                        onClick = onOpenPrivateSpace
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Administrar aplicaciones ocultas",
                        subtitle = "${model.hiddenApps.size} aplicaciones ocultas",
                        onClick = onOpenHiddenApps
                    )
                }
            }

            // 4. App Management
            item {
                SettingsGroupCard(title = "Aplicaciones") {
                    SettingsNavRow(
                        icon = Icons.Rounded.Apps,
                        title = "Administrar aplicaciones",
                        subtitle = "${model.allApps.size} aplicaciones detectadas en el dispositivo",
                        onClick = onOpenManageApps
                    )
                }
            }

            // 5. Reset & Transparency
            item {
                SettingsGroupCard(title = "Mantenimiento y permisos") {
                    SettingsNavRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = "Restaurar configuración",
                        subtitle = "Restablece apariencia, carpetas y vuelve a mostrar apps ocultas",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { confirmReset = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Privacidad local: Calculadora lee la lista de aplicaciones únicamente para mostrarlas en tu lanzador. Tus datos, carpetas, historial y PIN cifrado se guardan solo en este dispositivo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("¿Restaurar configuración?") },
            text = {
                Text("Se restablecerá el fondo, los iconos, las carpetas y todas las aplicaciones ocultas volverán a ser visibles. Tu historial de cálculos se conservará.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmReset = false
                        onRequestReset()
                    }
                ) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancelar") }
            }
        )
    }
}

private data class WallpaperOption(val id: String, val label: String, val resId: Int?)

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 10.dp)
        )
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) { content() }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SelectableChip(
    label: String,
    icon: ImageVector?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
