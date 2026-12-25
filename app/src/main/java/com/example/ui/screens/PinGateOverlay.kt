package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.PinGateState
import com.example.ui.PinMode
import com.example.ui.theme.VaultAccent
import com.example.ui.theme.VaultBackground
import com.example.ui.theme.VaultSurface
import kotlin.math.roundToInt

@Composable
fun PinGateOverlay(
    state: PinGateState,
    showBiometricButton: Boolean,
    onSubmitPin: (String) -> Unit,
    onRequestBiometric: () -> Unit,
    onDismiss: () -> Unit
) {
    val isSetupMode = state.mode == PinMode.SETUP_NEW ||
        state.mode == PinMode.CHANGE_SET_NEW ||
        state.mode == PinMode.VERIFY_HIDE_SETUP

    var entered by remember(state.mode) { mutableStateOf("") }
    var firstSetupPin by remember(state.mode) { mutableStateOf<String?>(null) }
    var localError by remember(state.mode, state.errorText) { mutableStateOf(state.errorText) }

    val shakeOffset = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.errorText) {
        if (state.errorText != null) {
            localError = state.errorText
            entered = ""
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            for (delta in listOf(18f, -18f, 12f, -12f, 6f, 0f)) {
                shakeOffset.animateTo(delta, spring(stiffness = 2200f))
            }
        }
    }

    val effectiveTitle = if (isSetupMode && firstSetupPin != null) {
        "Confirma tu PIN"
    } else {
        state.title
    }
    val effectiveSubtitle = if (isSetupMode && firstSetupPin != null) {
        "Ingresa los mismos 4 dígitos para confirmar"
    } else {
        state.subtitle
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VaultBackground, Color(0xFF0E1728), VaultBackground)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("pin_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Cerrar",
                tint = Color.White.copy(alpha = 0.85f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp, bottom = 12.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = VaultAccent.copy(alpha = 0.16f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = VaultAccent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = effectiveTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = effectiveSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.68f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))

                // Animated 4-dot PIN indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    repeat(4) { index ->
                        val filled = index < entered.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) VaultAccent else Color.Transparent
                                )
                                .border(
                                    width = 2.dp,
                                    color = if (filled) VaultAccent else Color.White.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFF7B89),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.height(22.dp)
                )
            }

            // Keypad
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("BIO", "0", "DEL")
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                keys.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "BIO" -> {
                                    if (showBiometricButton && !isSetupMode) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(CircleShape)
                                                .background(VaultAccent.copy(alpha = 0.16f))
                                                .clickable(onClick = onRequestBiometric)
                                                .testTag("pin_biometric_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = "Desbloquear con huella digital",
                                                tint = VaultAccent,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.size(72.dp))
                                    }
                                }
                                "DEL" -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                if (entered.isNotEmpty()) {
                                                    entered = entered.dropLast(1)
                                                    localError = null
                                                }
                                            }
                                            .testTag("pin_backspace_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Borrar dígito",
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(VaultSurface)
                                            .clickable {
                                                if (entered.length >= 4) return@clickable
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                localError = null
                                                val updated = entered + key
                                                entered = updated
                                                if (updated.length == 4) {
                                                    if (isSetupMode) {
                                                        if (firstSetupPin == null) {
                                                            firstSetupPin = updated
                                                            entered = ""
                                                        } else if (firstSetupPin == updated) {
                                                            onSubmitPin(updated)
                                                        } else {
                                                            localError = "Los PIN no coinciden. Intenta de nuevo."
                                                            firstSetupPin = null
                                                            entered = ""
                                                        }
                                                    } else {
                                                        onSubmitPin(updated)
                                                    }
                                                }
                                            }
                                            .testTag("pin_key_$key")
                                    ) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
