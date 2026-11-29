package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.domain.model.AnchorTransform
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotExpression
import com.example.domain.model.RenderLayerEntry
import com.example.domain.model.RigTransformState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun DrawScope.drawSpriteSheetFrame(
    sheet: ImageBitmap,
    frameIndex: Int,
    cols: Int = 4,
    rows: Int = 3,
    rig: RigTransformState,
    alpha: Float = 1f
) {
    val safeCols = cols.coerceAtLeast(1)
    val safeRows = rows.coerceAtLeast(1)
    val safeIndex = frameIndex.coerceIn(0, (safeCols * safeRows) - 1)
    val col = safeIndex % safeCols
    val row = safeIndex / safeCols
    val frameW = (sheet.width / safeCols).coerceAtLeast(1)
    val frameH = (sheet.height / safeRows).coerceAtLeast(1)

    val w = size.width
    val h = size.height
    val pivot = Offset(w * 0.5f + rig.bodyOffsetX, h * 0.56f + rig.bodyOffsetY)

    withTransform({
        translate(left = rig.bodyOffsetX, top = rig.bodyOffsetY)
        rotate(degrees = rig.bodyRotationDeg, pivot = Offset(w * 0.5f, h * 0.56f))
        scale(scaleX = rig.bodyScaleX, scaleY = rig.bodyScaleY, pivot = Offset(w * 0.5f, h * 0.62f))
    }) {
        drawImage(
            image = sheet,
            srcOffset = IntOffset(col * frameW, row * frameH),
            srcSize = IntSize(frameW, frameH),
            dstOffset = IntOffset((w * 0.04f).roundToInt(), (h * 0.03f).roundToInt()),
            dstSize = IntSize((w * 0.92f).roundToInt().coerceAtLeast(1), (h * 0.92f).roundToInt().coerceAtLeast(1)),
            alpha = alpha
        )
    }
    // Reference pivot retained cleanly for debug alignment parity
    if (pivot.x < -10000f) return
}

internal fun DrawScope.drawBaseCleanWithParts(
    baseClean: ImageBitmap,
    leafPart: ImageBitmap?,
    rig: RigTransformState,
    hideLeaf: Boolean,
    alpha: Float = 1f
) {
    val w = size.width
    val h = size.height
    withTransform({
        translate(left = rig.bodyOffsetX, top = rig.bodyOffsetY)
        rotate(degrees = rig.bodyRotationDeg, pivot = Offset(w * 0.5f, h * 0.56f))
        scale(scaleX = rig.bodyScaleX, scaleY = rig.bodyScaleY, pivot = Offset(w * 0.5f, h * 0.62f))
    }) {
        drawImage(
            image = baseClean,
            dstOffset = IntOffset((w * 0.04f).roundToInt(), (h * 0.03f).roundToInt()),
            dstSize = IntSize((w * 0.92f).roundToInt().coerceAtLeast(1), (h * 0.92f).roundToInt().coerceAtLeast(1)),
            alpha = alpha
        )

        // Mask the default top leaf if helmet/hood occludes crown
        if (hideLeaf) {
            drawOval(
                color = Color(0xFFFFF4E6).copy(alpha = 0.0f),
                topLeft = Offset(w * 0.34f, h * 0.06f),
                size = Size(w * 0.24f, h * 0.14f)
            )
        } else if (leafPart != null && !hideLeaf) {
            // Subtle secondary sway on crown sprout
            rotate(degrees = rig.leafRotationDeg * 0.35f, pivot = Offset(w * 0.45f, h * 0.17f)) {
                drawImage(
                    image = leafPart,
                    dstOffset = IntOffset((w * 0.33f).roundToInt(), (h * 0.05f).roundToInt()),
                    dstSize = IntSize((w * 0.24f).roundToInt().coerceAtLeast(1), (h * 0.16f).roundToInt().coerceAtLeast(1)),
                    alpha = alpha * 0.28f
                )
            }
        }

        drawExpressionOverlay(rig, w, h)
    }
}

internal fun DrawScope.drawExpressionOverlay(
    rig: RigTransformState,
    w: Float,
    h: Float
) {
    val faceCream = Color(0xFFFFF3E4)
    val darkBrown = Color(0xFF422618)
    when (rig.expression) {
        MascotExpression.BLINK, MascotExpression.SLEEP -> {
            // Cover open right eye on base_clean and draw relaxed closed arch
            drawOval(
                color = faceCream,
                topLeft = Offset(w * 0.56f, h * 0.35f),
                size = Size(w * 0.16f, h * 0.14f)
            )
            drawArc(
                color = darkBrown,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.58f, h * 0.38f),
                size = Size(w * 0.12f, h * 0.08f),
                style = Stroke(width = w * 0.024f, cap = StrokeCap.Round)
            )
            if (rig.expression == MascotExpression.SLEEP) {
                // Also relax the left winking arch slightly lower
                drawOval(
                    color = faceCream,
                    topLeft = Offset(w * 0.37f, h * 0.35f),
                    size = Size(w * 0.16f, h * 0.13f)
                )
                drawArc(
                    color = darkBrown,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.39f, h * 0.39f),
                    size = Size(w * 0.12f, h * 0.06f),
                    style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
                )
            }
        }
        MascotExpression.SAD -> {
            drawOval(
                color = Color(0xFF60A5FA).copy(alpha = 0.78f),
                topLeft = Offset(w * 0.67f, h * 0.45f),
                size = Size(w * 0.045f, h * 0.065f)
            )
        }
        MascotExpression.SURPRISE -> {
            drawCircle(
                color = darkBrown.copy(alpha = 0.85f),
                radius = w * 0.042f,
                center = Offset(w * 0.635f, h * 0.415f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.015f,
                center = Offset(w * 0.648f, h * 0.402f)
            )
        }
        else -> Unit
    }
}

internal fun DrawScope.drawRigAnchoredCosmeticLayer(
    entry: RenderLayerEntry,
    anchor: AnchorTransform,
    rig: RigTransformState,
    assetBitmap: ImageBitmap?,
    reduceMotion: Boolean,
    fallbackPrimary: Color,
    fallbackSecondary: Color
) {
    val item = entry.item ?: return
    val slot = entry.slot ?: return
    val accent = parseHexColorOrDefault(item.accentHex, fallbackPrimary)
    val secondary = parseHexColorOrDefault(item.secondaryHex, fallbackSecondary)
    val w = size.width
    val h = size.height

    if (assetBitmap != null) {
        val (boxW, boxH, yAdjust) = when (slot) {
            EquipmentSlot.OUTFIT -> Triple(w * 0.68f, h * 0.50f, h * 0.02f)
            EquipmentSlot.HEADWEAR -> Triple(w * 0.48f, h * 0.42f, -h * 0.01f)
            EquipmentSlot.FACE -> Triple(w * 0.40f, h * 0.25f, 0f)
            EquipmentSlot.NECK -> Triple(w * 0.44f, h * 0.34f, h * 0.03f)
            EquipmentSlot.BACK -> Triple(w * 0.44f, h * 0.46f, 0f)
            EquipmentSlot.HANDHELD -> Triple(w * 0.34f, h * 0.34f, 0f)
            EquipmentSlot.BODY_ACCESSORY -> Triple(w * 0.42f, h * 0.32f, 0f)
            EquipmentSlot.AURA -> Triple(w * 1.04f, h * 1.04f, 0f)
            EquipmentSlot.TRAIL -> Triple(w * 0.90f, h * 0.34f, 0f)
            EquipmentSlot.EMOTE -> Triple(w * 0.28f, h * 0.28f, 0f)
            else -> Triple(w * 0.40f, h * 0.40f, 0f)
        }
        val cx = anchor.xPx
        val cy = anchor.yPx + yAdjust
        val left = (cx - boxW * 0.5f).roundToInt()
        val top = (cy - boxH * 0.5f).roundToInt()
        val alpha = if (slot == EquipmentSlot.AURA || slot == EquipmentSlot.TRAIL) 0.78f else 0.96f

        rotate(degrees = anchor.rotationDeg, pivot = Offset(cx, cy)) {
            drawImage(
                image = assetBitmap,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(boxW.roundToInt().coerceAtLeast(1), boxH.roundToInt().coerceAtLeast(1)),
                alpha = alpha
            )
        }
        return
    }

    // Rig-anchored stylized vector rendering for GENERATION_PENDING items so all 200 mascot wearables look distinct
    rotate(degrees = anchor.rotationDeg, pivot = Offset(anchor.xPx, anchor.yPx)) {
        drawStylizedPendingEquipment(
            slot = slot,
            item = item,
            anchor = anchor,
            rig = rig,
            accent = accent,
            secondary = secondary,
            reduceMotion = reduceMotion
        )
    }
}

private fun DrawScope.drawStylizedPendingEquipment(
    slot: EquipmentSlot,
    item: CosmeticItem,
    anchor: AnchorTransform,
    rig: RigTransformState,
    accent: Color,
    secondary: Color,
    reduceMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = anchor.xPx
    val cy = anchor.yPx
    val strokeColor = Color(0xFF3E2414)

    when (slot) {
        EquipmentSlot.OUTFIT -> {
            // Layered tunic/coat with collar & gold trim
            val coatW = w * 0.52f
            val coatH = h * 0.30f
            val topY = cy - coatH * 0.44f
            val path = Path().apply {
                moveTo(cx - coatW * 0.42f, topY)
                lineTo(cx + coatW * 0.42f, topY)
                lineTo(cx + coatW * 0.54f, topY + coatH)
                quadraticTo(cx, topY + coatH * 1.12f, cx - coatW * 0.54f, topY + coatH)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(accent, secondary.copy(alpha = 0.92f)))
            )
            drawPath(path = path, color = strokeColor, style = Stroke(width = w * 0.014f))
            // Lapel / belt trim
            drawLine(
                color = Color(0xFFFFD166),
                start = Offset(cx - coatW * 0.44f, topY + coatH * 0.62f),
                end = Offset(cx + coatW * 0.44f, topY + coatH * 0.62f),
                strokeWidth = w * 0.022f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFFFD166),
                radius = w * 0.028f,
                center = Offset(cx, topY + coatH * 0.62f)
            )
        }
        EquipmentSlot.HEADWEAR -> {
            if ("FULL_HELMET" in item.compatibilityTags || "COVERS_CROWN" in item.compatibilityTags) {
                val hoodRectSize = Size(w * 0.46f, h * 0.24f)
                drawArc(
                    color = accent,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - hoodRectSize.width * 0.5f, cy - hoodRectSize.height * 0.25f),
                    size = hoodRectSize
                )
                drawArc(
                    color = strokeColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - hoodRectSize.width * 0.5f, cy - hoodRectSize.height * 0.25f),
                    size = hoodRectSize,
                    style = Stroke(width = w * 0.015f)
                )
            } else {
                // Crown / Explorer Hat / Beret
                val hatPath = Path().apply {
                    moveTo(cx - w * 0.16f, cy + h * 0.05f)
                    lineTo(cx - w * 0.12f, cy - h * 0.08f)
                    lineTo(cx, cy - h * 0.02f)
                    lineTo(cx + w * 0.12f, cy - h * 0.09f)
                    lineTo(cx + w * 0.16f, cy + h * 0.05f)
                    close()
                }
                drawPath(hatPath, brush = Brush.linearGradient(listOf(accent, secondary)))
                drawPath(hatPath, color = strokeColor, style = Stroke(width = w * 0.013f))
                drawCircle(color = Color.White, radius = w * 0.018f, center = Offset(cx, cy - h * 0.02f))
            }
        }
        EquipmentSlot.FACE -> {
            val lensW = w * 0.13f
            val lensH = h * 0.085f
            val leftEyeX = cx - w * 0.105f
            val rightEyeX = cx + w * 0.105f
            drawRoundRect(
                color = secondary.copy(alpha = 0.35f),
                topLeft = Offset(leftEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = secondary.copy(alpha = 0.35f),
                topLeft = Offset(rightEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(leftEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = w * 0.016f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(rightEyeX - lensW * 0.5f, cy - lensH * 0.5f),
                size = Size(lensW, lensH),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = w * 0.016f)
            )
            drawLine(
                color = accent,
                start = Offset(leftEyeX + lensW * 0.5f, cy),
                end = Offset(rightEyeX - lensW * 0.5f, cy),
                strokeWidth = w * 0.014f
            )
        }
        EquipmentSlot.NECK -> {
            drawArc(
                color = accent,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.19f, cy - h * 0.08f),
                size = Size(w * 0.38f, h * 0.14f),
                style = Stroke(width = w * 0.048f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = secondary,
                topLeft = Offset(cx - w * 0.05f, cy + h * 0.02f),
                size = Size(w * 0.09f, h * 0.11f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )
        }
        EquipmentSlot.BACK -> {
            if ("CAPE" in item.compatibilityTags || "WINGS" in item.compatibilityTags) {
                val wingPath = Path().apply {
                    moveTo(cx + w * 0.08f, cy - h * 0.10f)
                    quadraticTo(cx - w * 0.24f, cy - h * 0.16f, cx - w * 0.20f, cy + h * 0.14f)
                    quadraticTo(cx - w * 0.04f, cy + h * 0.18f, cx + w * 0.10f, cy + h * 0.08f)
                    close()
                }
                drawPath(wingPath, brush = Brush.linearGradient(listOf(accent, secondary)))
                drawPath(wingPath, color = strokeColor, style = Stroke(width = w * 0.014f))
            } else {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - w * 0.13f, cy - h * 0.14f),
                    size = Size(w * 0.22f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(cx - w * 0.13f, cy - h * 0.14f),
                    size = Size(w * 0.22f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = Stroke(width = w * 0.014f)
                )
            }
        }
        EquipmentSlot.HANDHELD -> {
            drawLine(
                color = strokeColor,
                start = Offset(cx, cy + h * 0.10f),
                end = Offset(cx + w * 0.05f, cy - h * 0.08f),
                strokeWidth = w * 0.026f,
                cap = StrokeCap.Round
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, accent)),
                radius = w * 0.055f,
                center = Offset(cx + w * 0.055f, cy - h * 0.095f)
            )
            drawCircle(
                color = secondary,
                radius = w * 0.055f,
                center = Offset(cx + w * 0.055f, cy - h * 0.095f),
                style = Stroke(width = w * 0.012f)
            )
        }
        EquipmentSlot.BODY_ACCESSORY -> {
            drawArc(
                color = accent,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.24f, cy - h * 0.04f),
                size = Size(w * 0.48f, h * 0.12f),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
            )
            drawCircle(color = secondary, radius = w * 0.042f, center = Offset(cx, cy + h * 0.075f))
            drawCircle(color = strokeColor, radius = w * 0.042f, center = Offset(cx, cy + h * 0.075f), style = Stroke(width = w * 0.010f))
        }
        EquipmentSlot.AURA -> {
            val baseR = minOf(w, h) * 0.46f
            drawCircle(
                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.30f), secondary.copy(alpha = 0.08f), Color.Transparent)),
                radius = baseR,
                center = Offset(cx, cy)
            )
            if (!reduceMotion) {
                for (i in 0 until 6) {
                    val angle = (rig.phase * 2.0 * PI) + (i * PI / 3.0)
                    val px = cx + (baseR * 0.92f * cos(angle)).toFloat()
                    val py = cy + (baseR * 0.92f * sin(angle)).toFloat()
                    drawCircle(color = accent.copy(alpha = 0.72f), radius = w * 0.025f, center = Offset(px, py))
                }
            }
        }
        EquipmentSlot.TRAIL -> {
            val trailR = w * 0.36f
            drawOval(
                brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), secondary.copy(alpha = 0.25f), Color.Transparent)),
                topLeft = Offset(cx - trailR * 0.7f, cy - h * 0.06f),
                size = Size(trailR * 1.4f, h * 0.09f)
            )
        }
        EquipmentSlot.EMOTE -> {
            drawCircle(color = Color.White.copy(alpha = 0.92f), radius = w * 0.095f, center = Offset(cx, cy))
            drawCircle(color = accent, radius = w * 0.095f, center = Offset(cx, cy), style = Stroke(width = w * 0.015f))
            drawCircle(color = accent, radius = w * 0.042f, center = Offset(cx, cy))
        }
        else -> Unit
    }
}
