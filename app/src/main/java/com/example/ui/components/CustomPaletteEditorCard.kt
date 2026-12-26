package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CustomPaletteConfig
import android.graphics.Color as AndroidColor

private enum class PaletteTarget(val label: String) {
    PRIMARY("主強調色"),
    SECONDARY("次強調色"),
    BACKGROUND("背景底色"),
}

@Composable
fun CustomPaletteEditorCard(
    palette: CustomPaletteConfig,
    onPaletteChange: (CustomPaletteConfig) -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    var activeTarget by remember { mutableStateOf(PaletteTarget.PRIMARY) }

    val activeHex = when (activeTarget) {
        PaletteTarget.PRIMARY -> palette.primaryHex
        PaletteTarget.SECONDARY -> palette.secondaryHex
        PaletteTarget.BACKGROUND -> palette.backgroundHex
    }
    val activeColor = when (activeTarget) {
        PaletteTarget.PRIMARY -> palette.primaryColor
        PaletteTarget.SECONDARY -> palette.secondaryColor
        PaletteTarget.BACKGROUND -> palette.backgroundColor
    }
    val activeSwatches = if (activeTarget == PaletteTarget.BACKGROUND) {
        CustomPaletteConfig.BACKGROUND_SWATCHES
    } else {
        CustomPaletteConfig.ACCENT_SWATCHES
    }

    var hexDraft by remember(activeTarget, activeHex) { mutableStateOf(activeHex) }
    val hsvArray = remember { FloatArray(3) }
    var hue by remember { mutableFloatStateOf(220f) }
    var saturation by remember { mutableFloatStateOf(0.5f) }
    var value by remember { mutableFloatStateOf(0.95f) }

    LaunchedEffect(activeTarget, activeHex) {
        AndroidColor.colorToHSV(activeColor.toArgb(), hsvArray)
        hue = hsvArray[0]
        saturation = hsvArray[1]
        value = hsvArray[2]
        hexDraft = activeHex
    }

    fun applyHex(newHex: String) {
        val updated = when (activeTarget) {
            PaletteTarget.PRIMARY -> palette.copy(primaryHex = newHex)
            PaletteTarget.SECONDARY -> palette.copy(secondaryHex = newHex)
            PaletteTarget.BACKGROUND -> palette.copy(backgroundHex = newHex)
        }
        onPaletteChange(updated)
    }

    fun applyFromHsv(newHue: Float, newSat: Float, newVal: Float) {
        val colorInt = AndroidColor.HSVToColor(floatArrayOf(newHue, newSat, newVal))
        val hex = CustomPaletteConfig.colorToHex(Color(colorInt))
        hexDraft = hex
        applyHex(hex)
    }

    val hueGradient = remember {
        Brush.horizontalGradient(
            colors = (0..6).map { i ->
                Color(AndroidColor.HSVToColor(floatArrayOf(i * 60f, 0.85f, 0.95f)))
            },
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "自訂調色盤",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "自由調整底色與強調色，即時套用到全站",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onResetDefault,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("palette_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("重設")
                }
            }

            // Live Mini Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.background,
                border = BorderStroke(1.dp, cs.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "即時預覽",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onBackground,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.secondary.copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = "#標籤預覽",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.secondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.surfaceVariant,
                            ) {
                                Text(
                                    text = activeHex,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.primary,
                    ) {
                        Text(
                            text = "主按鈕",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            // Layer Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaletteTarget.entries.forEach { target ->
                    val selected = target == activeTarget
                    val dotColor = when (target) {
                        PaletteTarget.PRIMARY -> palette.primaryColor
                        PaletteTarget.SECONDARY -> palette.secondaryColor
                        PaletteTarget.BACKGROUND -> palette.backgroundColor
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { activeTarget = target },
                        leadingIcon = {
                            Surface(
                                shape = CircleShape,
                                color = dotColor,
                                border = BorderStroke(1.dp, cs.outline),
                                modifier = Modifier.size(14.dp),
                            ) {}
                        },
                        label = { Text(target.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary.copy(alpha = 0.18f),
                            selectedLabelColor = cs.primary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = cs.outline,
                            selectedBorderColor = cs.primary.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("palette_target_${target.name.lowercase()}"),
                    )
                }
            }

            // Quick Swatch Strip (48dp touch target per swatch)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                activeSwatches.forEach { hex ->
                    val swatchColor = CustomPaletteConfig.parsePaletteColor(hex, cs.primary)
                    val isSelected = hex.equals(activeHex, ignoreCase = true)
                    Surface(
                        onClick = { applyHex(hex) },
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 0.dp,
                            color = if (isSelected) cs.onSurface else Color.Transparent,
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("palette_swatch_${hex.removePrefix("#")}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = swatchColor,
                                border = BorderStroke(1.dp, cs.outline),
                                modifier = Modifier.size(30.dp),
                            ) {
                                if (isSelected) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val checkTint = if (swatchColor.luminanceForCheck() > 0.45f) {
                                            Color(0xFF0B0D11)
                                        } else {
                                            Color.White
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "已選顏色",
                                            tint = checkTint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Hue Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "色相 (Hue)",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(hueGradient),
                    )
                    Slider(
                        value = hue,
                        onValueChange = { newHue ->
                            hue = newHue
                            val safeSat = if (activeTarget == PaletteTarget.BACKGROUND) {
                                saturation.coerceIn(0f, 0.45f)
                            } else {
                                saturation.coerceAtLeast(0.35f)
                            }
                            val safeVal = if (activeTarget == PaletteTarget.BACKGROUND) {
                                value.coerceIn(0.02f, 0.2f)
                            } else {
                                value.coerceAtLeast(0.55f)
                            }
                            saturation = safeSat
                            value = safeVal
                            applyFromHsv(newHue, safeSat, safeVal)
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = activeColor,
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                        modifier = Modifier.testTag("palette_hue_slider"),
                    )
                }
            }

            // Brightness / Lightness Slider
            val maxVal = if (activeTarget == PaletteTarget.BACKGROUND) 0.28f else 1f
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "明暗度",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                )
                Slider(
                    value = value.coerceIn(0f, maxVal),
                    onValueChange = { newVal ->
                        value = newVal
                        applyFromHsv(hue, saturation, newVal)
                    },
                    valueRange = 0f..maxVal,
                    colors = SliderDefaults.colors(
                        thumbColor = activeColor,
                        activeTrackColor = cs.primary,
                        inactiveTrackColor = cs.surfaceVariant,
                    ),
                    modifier = Modifier.testTag("palette_value_slider"),
                )
            }

            // Custom HEX Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        hexDraft = raw.take(7)
                    },
                    label = { Text("色碼 (#RRGGBB)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = {
                        Surface(
                            shape = CircleShape,
                            color = activeColor,
                            border = BorderStroke(1.dp, cs.outline),
                            modifier = Modifier.size(18.dp),
                        ) {}
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedContainerColor = cs.surfaceVariant,
                        unfocusedContainerColor = cs.surfaceVariant,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            CustomPaletteConfig.normalizeHex(hexDraft)?.let { applyHex(it) }
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("palette_hex_input"),
                )
                Button(
                    onClick = {
                        CustomPaletteConfig.normalizeHex(hexDraft)?.let { applyHex(it) }
                    },
                    enabled = CustomPaletteConfig.normalizeHex(hexDraft) != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("palette_hex_apply_button"),
                ) {
                    Text("套用", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun Color.luminanceForCheck(): Float =
    0.299f * red + 0.587f * green + 0.114f * blue
