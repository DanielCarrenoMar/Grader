package com.app.grader.ui.pages.config.themePalette

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.grader.R
import com.app.grader.domain.model.AppColorPalette
import com.app.grader.ui.theme.AppIcons
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import android.graphics.Color as AndroidColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerBottomSheet(
    tokenName: String,
    initialArgb: Long,
    defaultArgb: Long,
    onColorChange: (Long) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialArgb.toInt(), it) }
    }
    var hue by remember(initialArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialArgb) { mutableFloatStateOf(initialHsv[2]) }

    val currentColorInt = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    val currentArgb = 0xFF000000L or (currentColorInt.toLong() and 0xFFFFFFL)
    val currentRed = AndroidColor.red(currentColorInt)
    val currentGreen = AndroidColor.green(currentColorInt)
    val currentBlue = AndroidColor.blue(currentColorInt)

    var redText by remember(initialArgb) { mutableStateOf(currentRed.toString()) }
    var greenText by remember(initialArgb) { mutableStateOf(currentGreen.toString()) }
    var blueText by remember(initialArgb) { mutableStateOf(currentBlue.toString()) }
    var hexText by remember(initialArgb) { mutableStateOf(AppColorPalette.formatHex(currentArgb)) }

    val currentOnColorChange by rememberUpdatedState(onColorChange)

    fun emitArgb(argb: Long) {
        currentOnColorChange(argb)
    }

    fun syncTextsFromHsv(h: Float, s: Float, v: Float) {
        val cInt = AndroidColor.HSVToColor(floatArrayOf(h, s, v))
        val argb = 0xFF000000L or (cInt.toLong() and 0xFFFFFFL)
        redText = AndroidColor.red(cInt).toString()
        greenText = AndroidColor.green(cInt).toString()
        blueText = AndroidColor.blue(cInt).toString()
        hexText = AppColorPalette.formatHex(argb)
        emitArgb(argb)
    }

    fun applyRgb(r: Int, g: Int, b: Int) {
        val hsv = FloatArray(3)
        AndroidColor.RGBToHSV(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        val argb = (0xFFL shl 24) or
            (r.coerceIn(0, 255).toLong() shl 16) or
            (g.coerceIn(0, 255).toLong() shl 8) or
            b.coerceIn(0, 255).toLong()
        hexText = AppColorPalette.formatHex(argb)
        emitArgb(argb)
    }

    fun applyArgb(argb: Long) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(argb.toInt(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
        syncTextsFromHsv(hue, saturation, value)
    }

    val copiedTemplate = stringResource(R.string.palette_hex_copied)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = tokenName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
            )

            // Fila superior: vista previa + inputs R, G, B (como la referencia)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(currentArgb))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp),
                        ),
                )
                RgbUnderlineInput(
                    value = redText,
                    label = "R",
                    modifier = Modifier.weight(1f),
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(3)
                        redText = filtered
                        filtered.toIntOrNull()?.takeIf { it in 0..255 }?.let { r ->
                            applyRgb(r, currentGreen, currentBlue)
                        }
                    },
                )
                RgbUnderlineInput(
                    value = greenText,
                    label = "G",
                    modifier = Modifier.weight(1f),
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(3)
                        greenText = filtered
                        filtered.toIntOrNull()?.takeIf { it in 0..255 }?.let { g ->
                            applyRgb(currentRed, g, currentBlue)
                        }
                    },
                )
                RgbUnderlineInput(
                    value = blueText,
                    label = "B",
                    modifier = Modifier.weight(1f),
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() }.take(3)
                        blueText = filtered
                        filtered.toIntOrNull()?.takeIf { it in 0..255 }?.let { b ->
                            applyRgb(currentRed, currentGreen, b)
                        }
                    },
                )
            }

            // Input HEX + botón de copiar HEX
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { input ->
                        hexText = input.uppercase().take(7)
                        AppColorPalette.parseHexOrNull(hexText)?.let { parsed ->
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(parsed.toInt(), hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                            redText = AndroidColor.red(parsed.toInt()).toString()
                            greenText = AndroidColor.green(parsed.toInt()).toString()
                            blueText = AndroidColor.blue(parsed.toInt()).toString()
                            emitArgb(parsed)
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.palette_hex_label),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.labelMedium,
                )
                IconButton(
                    onClick = {
                        val hex = AppColorPalette.formatHex(currentArgb)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("HEX", hex))
                        Toast.makeText(
                            context,
                            copiedTemplate.format(hex),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Icon(
                        imageVector = AppIcons.Copy,
                        contentDescription = stringResource(R.string.palette_copy_hex_cd),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Rueda de color HSV + barra vertical de brillo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HsvColorWheel(
                    hue = hue,
                    saturation = saturation,
                    modifier = Modifier.size(220.dp),
                    onHueSatChange = { newHue, newSat ->
                        hue = newHue
                        saturation = newSat
                        syncTextsFromHsv(hue, saturation, value)
                    },
                )
                Spacer(modifier = Modifier.width(24.dp))
                BrightnessVerticalBar(
                    hue = hue,
                    saturation = saturation,
                    value = value,
                    modifier = Modifier
                        .width(28.dp)
                        .height(220.dp),
                    onValueChange = { newVal ->
                        value = newVal
                        syncTextsFromHsv(hue, saturation, value)
                    },
                )
            }

            HorizontalDivider(modifier = Modifier.alpha(0.4f))

            // Barra inferior: CANCELAR | POR DEFECTO | GUARDAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.action_cancel).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { applyArgb(defaultArgb) }) {
                        Text(
                            text = stringResource(R.string.palette_default_button).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    TextButton(onClick = { onConfirm(currentArgb) }) {
                        Text(
                            text = stringResource(R.string.action_save).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbUnderlineInput(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            thickness = 1.dp,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun HsvColorWheel(
    hue: Float,
    saturation: Float,
    modifier: Modifier = Modifier,
    onHueSatChange: (Float, Float) -> Unit,
) {
    val hueColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        )
    }

    val currentOnHueSatChange by rememberUpdatedState(onHueSatChange)

    fun handlePoint(offset: Offset, size: Size) {
        val radius = minOf(size.width, size.height) / 2f
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val dx = offset.x - centerX
        val dy = offset.y - centerY
        val dist = hypot(dx, dy).coerceAtMost(radius)
        val angleRad = atan2(dy, dx)
        var angleDeg = (angleRad * 180.0 / PI).toFloat()
        if (angleDeg < 0f) angleDeg += 360f
        currentOnHueSatChange(angleDeg, (dist / radius).coerceIn(0f, 1f))
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    handlePoint(offset, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    handlePoint(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                }
            },
    ) {
        val radius = minOf(size.width, size.height) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.sweepGradient(colors = hueColors, center = center),
            radius = radius,
            center = center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )

        val angleRad = hue * PI / 180.0
        val thumbX = center.x + (cos(angleRad) * saturation * radius).toFloat()
        val thumbY = center.y + (sin(angleRad) * saturation * radius).toFloat()
        val thumbCenter = Offset(thumbX, thumbY)
        val thumbColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))

        drawCircle(color = Color.White, radius = 10.dp.toPx(), center = thumbCenter)
        drawCircle(color = thumbColor, radius = 8.dp.toPx(), center = thumbCenter)
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = 10.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun BrightnessVerticalBar(
    hue: Float,
    saturation: Float,
    value: Float,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit,
) {
    val topColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))
    val thumbColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value)))

    val currentOnValueChange by rememberUpdatedState(onValueChange)

    fun handleY(y: Float, height: Float) {
        val v = (1f - (y / height)).coerceIn(0f, 1f)
        currentOnValueChange(v)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    handleY(offset.y, size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    handleY(change.position.y, size.height.toFloat())
                }
            },
    ) {
        val barWidth = 10.dp.toPx()
        val barLeft = (size.width - barWidth) / 2f
        val thumbRadius = 11.dp.toPx()
        val usableHeight = (size.height - thumbRadius * 2f).coerceAtLeast(1f)

        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, Color.Black),
                startY = 0f,
                endY = size.height,
            ),
            topLeft = Offset(barLeft, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
        )

        val thumbY = thumbRadius + (1f - value) * usableHeight
        val thumbCenter = Offset(size.width / 2f, thumbY)

        drawCircle(color = Color.White, radius = thumbRadius, center = thumbCenter)
        drawCircle(color = thumbColor, radius = thumbRadius - 2.dp.toPx(), center = thumbCenter)
        drawCircle(
            color = Color.Black.copy(alpha = 0.2f),
            radius = thumbRadius,
            center = thumbCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}
