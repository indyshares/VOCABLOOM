package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.mascot.rememberMascotAssetImage
import com.example.domain.logic.CharacterAnimationEngine
import com.example.domain.logic.CharacterRig
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.logic.MascotReactionBus
import com.example.domain.logic.PooledParticleRingBuffer
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CharacterLayerId
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotMood
import com.example.domain.model.MotionQuality
import com.example.ui.theme.ClayTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun parseHexColorOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun mascotMoodToAnimationState(
    mood: MascotMood,
    customPoseName: String? = null
): MascotAnimationState {
    val poseMatch = customPoseName?.let { raw ->
        MascotAnimationState.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }
    if (poseMatch != null && mood == MascotMood.HAPPY) return poseMatch
    return when (mood) {
        MascotMood.CELEBRATING -> MascotAnimationState.CELEBRATE
        MascotMood.SLEEPY -> MascotAnimationState.SLEEP
        MascotMood.HAPPY -> MascotAnimationState.HAPPY
    }
}

@Composable
fun VocabloomAnimatedMascot(
    animationState: MascotAnimationState = MascotAnimationState.HAPPY,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    size: Dp = 84.dp,
    onTap: (() -> Unit)? = null,
    listenToReactionBus: Boolean = false,
    showStateBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    var tapBounce by remember { mutableStateOf(false) }

    val animEngine = remember { CharacterAnimationEngine(animationState) }
    var activeState by remember(animationState) { mutableStateOf(animationState) }

    LaunchedEffect(animationState) {
        animEngine.setBaseState(animationState)
        activeState = animEngine.tick()
    }

    LaunchedEffect(listenToReactionBus) {
        if (listenToReactionBus) {
            MascotReactionBus.events.collect { event ->
                activeState = animEngine.triggerReaction(event.state, event.timestampMs)
            }
        }
    }

    LaunchedEffect(activeState, listenToReactionBus) {
        if (listenToReactionBus && activeState != animationState) {
            delay(220L)
            activeState = animEngine.tick()
        }
    }

    LaunchedEffect(tapBounce) {
        if (tapBounce) {
            if (listenToReactionBus) {
                activeState = animEngine.triggerReaction(MascotAnimationState.WAVE)
            }
            delay(280L)
            tapBounce = false
        }
    }

    val reduceMotion = motionQuality == MotionQuality.REDUCE_MOTION
    val particleBuffer = remember { PooledParticleRingBuffer(maxCapacity = 24) }

    val infinite = rememberInfiniteTransition(label = "mascotAnim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (activeState) {
                    MascotAnimationState.CELEBRATE,
                    MascotAnimationState.LEVEL_UP,
                    MascotAnimationState.RANK_UP -> 1150
                    MascotAnimationState.WALKING,
                    MascotAnimationState.DANCE -> 950
                    MascotAnimationState.JUMP -> 900
                    MascotAnimationState.SLEEP -> 3200
                    else -> 2200
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val effectivePhase = if (reduceMotion) 0.15f else phase

    val targetScale = when {
        tapBounce && !reduceMotion -> 1.09f
        activeState == MascotAnimationState.LEVEL_UP || activeState == MascotAnimationState.RANK_UP -> 1.06f
        activeState == MascotAnimationState.CORRECT -> 1.04f
        activeState == MascotAnimationState.SAD -> 0.96f
        else -> 1f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tapScale"
    )

    val frameItem = equippedCosmetics[EquipmentSlot.PROFILE_FRAME]
    val auraItem = equippedCosmetics[EquipmentSlot.AURA] ?: equippedCosmetics[EquipmentSlot.TRAIL]
    val outfitItem = equippedCosmetics[EquipmentSlot.OUTFIT]
    val neckItem = equippedCosmetics[EquipmentSlot.NECK]
    val backItem = equippedCosmetics[EquipmentSlot.BACK]

    val isStarterSpriteMode = outfitItem == null &&
        neckItem?.itemId == CharacterIdentity.DEFAULT_NECK_ID &&
        backItem?.itemId == CharacterIdentity.DEFAULT_BACK_ID

    val (sheetId, sheetFrameIndex) = remember(activeState, effectivePhase) {
        CharacterAnimationEngine.resolveSpriteSheetFrame(activeState, effectivePhase)
    }
    val sheetPath = if (sheetId == "anim_reactions_4x3") {
        "character/animations/anim_reactions_4x3.png"
    } else {
        "character/animations/anim_idle_4x3.png"
    }

    // Lazily load only the active base/sheet & equipped PNG assets via LRU cache
    val sheetBitmap = if (isStarterSpriteMode) rememberMascotAssetImage(sheetPath) else null
    val baseCleanBitmap = if (!isStarterSpriteMode) rememberMascotAssetImage("character/base/base_clean.png") else null
    val leafBitmap = if (!isStarterSpriteMode) rememberMascotAssetImage("character/base/part_leaf.png") else null

    val renderStack = remember(equippedCosmetics) {
        EquipmentCompatibilityService.buildSortedRenderStack(equippedCosmetics)
    }
    val hideLeaf = remember(equippedCosmetics) {
        EquipmentCompatibilityService.shouldHideLeafSprout(equippedCosmetics)
    }

    // Load cached bitmaps for any equipped slot with verified raster PNG
    val equippedBitmaps = HashMap<EquipmentSlot, ImageBitmap?>()
    for (entry in renderStack) {
        val slot = entry.slot ?: continue
        val item = entry.item ?: continue
        val resolvedPath = if (item.productionStatus.hasVerifiedRasterAsset()) {
            item.assetReference
        } else null
        equippedBitmaps[slot] = if (resolvedPath != null) rememberMascotAssetImage(resolvedPath) else null
    }

    val ringColor = when {
        frameItem != null -> parseHexColorOrDefault(frameItem.accentHex, c.primary)
        activeState == MascotAnimationState.CELEBRATE ||
            activeState == MascotAnimationState.LEVEL_UP ||
            activeState == MascotAnimationState.RANK_UP -> c.warning
        activeState == MascotAnimationState.CORRECT -> c.success
        activeState == MascotAnimationState.WRONG -> c.error
        activeState == MascotAnimationState.SLEEP -> c.secondary
        else -> c.primary
    }
    val auraColor = parseHexColorOrDefault(auraItem?.accentHex, ringColor)
    val bgTint = outfitItem?.let { parseHexColorOrDefault(it.secondaryHex, c.surfaceElevated).copy(alpha = 0.25f) }
        ?: c.surfaceElevated

    Box(
        modifier = modifier.size(size + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // 1. Outer Aura Glow & Pooled Particle Ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.5f
            val baseR = minOf(this.size.width, this.size.height) * 0.44f

            if (auraItem != null ||
                activeState == MascotAnimationState.LEVEL_UP ||
                activeState == MascotAnimationState.RANK_UP ||
                activeState == MascotAnimationState.CELEBRATE
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraColor.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = baseR * 1.18f
                    ),
                    radius = baseR * 1.18f,
                    center = Offset(cx, cy)
                )
            }

            val requestedParticles = when {
                activeState == MascotAnimationState.RANK_UP -> 12
                activeState == MascotAnimationState.LEVEL_UP -> 10
                activeState == MascotAnimationState.CELEBRATE -> 8
                auraItem != null -> 6
                else -> 0
            }
            if (requestedParticles > 0) {
                val particles = particleBuffer.activeParticlesFor(motionQuality, requestedParticles)
                val rotOffset = effectivePhase * 2.0 * PI
                for (p in particles) {
                    val angle = p.angleRad + rotOffset
                    val px = cx + (baseR * p.radiusScale * cos(angle)).toFloat()
                    val py = cy + (baseR * p.radiusScale * sin(angle)).toFloat()
                    drawCircle(
                        color = auraColor.copy(alpha = p.alpha),
                        radius = this.size.minDimension * p.sizeRatio,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // 2. Main Layered Character Stage
        Surface(
            shape = CircleShape,
            color = bgTint,
            border = BorderStroke(if (frameItem != null) 3.5.dp else 2.5.dp, ringColor.copy(alpha = 0.88f)),
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                }
                .shadow(
                    elevation = 7.dp,
                    shape = CircleShape,
                    ambientColor = c.ambientShadow,
                    spotColor = c.ambientShadow
                )
                .clip(CircleShape)
                .then(
                    if (onTap != null) {
                        Modifier.clickable {
                            tapBounce = true
                            onTap()
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val hasResolvedBase = if (isStarterSpriteMode) sheetBitmap != null else baseCleanBitmap != null
                if (!hasResolvedBase) {
                    Image(
                        painter = painterResource(id = R.drawable.img_game_mascot),
                        contentDescription = stringResource(id = R.string.cd_mascot),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(
                            when (activeState) {
                                MascotAnimationState.SLEEP -> 0.88f
                                MascotAnimationState.SAD -> 0.92f
                                else -> 1f
                            }
                        )
                ) {
                    val w = this.size.width
                    val h = this.size.height
                    val rig = CharacterRig.solve(
                        state = activeState,
                        phase = effectivePhase,
                        canvasWidth = w,
                        canvasHeight = h,
                        motionQuality = motionQuality
                    )

                    // Ground shadow proportional to jump height
                    val shadowW = w * 0.44f * rig.shadowScale
                    val shadowH = h * 0.085f * rig.shadowScale
                    drawOval(
                        color = Color.Black.copy(alpha = 0.14f),
                        topLeft = Offset(w * 0.5f - shadowW * 0.5f, h * 0.88f - shadowH * 0.5f),
                        size = Size(shadowW, shadowH)
                    )

                    if (isStarterSpriteMode && sheetBitmap != null) {
                        // Behind-body layers
                        for (entry in renderStack) {
                            val slot = entry.slot ?: continue
                            if (entry.zOrder < CharacterLayerId.BODY_BASE.zOrder &&
                                slot != EquipmentSlot.BACK
                            ) {
                                drawRigAnchoredCosmeticLayer(
                                    entry = entry,
                                    anchor = rig.anchor(entry.anchorId),
                                    rig = rig,
                                    assetBitmap = equippedBitmaps[slot],
                                    reduceMotion = reduceMotion,
                                    fallbackPrimary = c.primary,
                                    fallbackSecondary = c.secondary
                                )
                            }
                        }

                        // Packed animated sprite sheet frame
                        drawSpriteSheetFrame(
                            sheet = sheetBitmap,
                            frameIndex = sheetFrameIndex,
                            cols = 4,
                            rows = 3,
                            rig = rig,
                            alpha = 1f
                        )

                        // Overlays above canonical starter scarf & backpack
                        for (entry in renderStack) {
                            val slot = entry.slot ?: continue
                            if (slot == EquipmentSlot.HEADWEAR ||
                                slot == EquipmentSlot.FACE ||
                                slot == EquipmentSlot.BODY_ACCESSORY ||
                                slot == EquipmentSlot.HANDHELD ||
                                slot == EquipmentSlot.EMOTE
                            ) {
                                drawRigAnchoredCosmeticLayer(
                                    entry = entry,
                                    anchor = rig.anchor(entry.anchorId),
                                    rig = rig,
                                    assetBitmap = equippedBitmaps[slot],
                                    reduceMotion = reduceMotion,
                                    fallbackPrimary = c.primary,
                                    fallbackSecondary = c.secondary
                                )
                            }
                        }
                    } else if (baseCleanBitmap != null) {
                        // Full modular Z-sorted character composition around base_clean.png
                        for (entry in renderStack) {
                            if (entry.layerId == CharacterLayerId.BODY_BASE) {
                                drawBaseCleanWithParts(
                                    baseClean = baseCleanBitmap,
                                    leafPart = leafBitmap,
                                    rig = rig,
                                    hideLeaf = hideLeaf,
                                    alpha = 1f
                                )
                            } else if (entry.slot != null) {
                                drawRigAnchoredCosmeticLayer(
                                    entry = entry,
                                    anchor = rig.anchor(entry.anchorId),
                                    rig = rig,
                                    assetBitmap = equippedBitmaps[entry.slot],
                                    reduceMotion = reduceMotion,
                                    fallbackPrimary = c.primary,
                                    fallbackSecondary = c.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. State / Mood Indicator Badge
        if (showStateBadge) {
            val stateBadgeIcon = when (activeState) {
                MascotAnimationState.CELEBRATE,
                MascotAnimationState.LEVEL_UP,
                MascotAnimationState.RANK_UP -> Icons.Rounded.EmojiEvents
                MascotAnimationState.SLEEP -> Icons.Rounded.Bedtime
                MascotAnimationState.THINKING -> Icons.Rounded.Psychology
                MascotAnimationState.READING -> Icons.Rounded.MenuBook
                MascotAnimationState.WALKING -> Icons.Rounded.DirectionsWalk
                MascotAnimationState.WAVE -> Icons.Rounded.WavingHand
                MascotAnimationState.DANCE -> Icons.Rounded.MusicNote
                MascotAnimationState.CORRECT -> Icons.Rounded.Check
                MascotAnimationState.WRONG, MascotAnimationState.SAD -> Icons.Rounded.Close
                MascotAnimationState.SURPRISE, MascotAnimationState.JUMP -> Icons.Rounded.AutoAwesome
                else -> Icons.Rounded.Star
            }
            val badgeBg = when (activeState) {
                MascotAnimationState.CORRECT -> c.success
                MascotAnimationState.WRONG, MascotAnimationState.SAD -> c.error
                else -> ringColor
            }
            Surface(
                shape = CircleShape,
                color = badgeBg,
                border = BorderStroke(1.5.dp, c.surfaceElevated),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size((size * 0.28f).coerceIn(20.dp, 28.dp))
                    .shadow(3.dp, CircleShape, ambientColor = c.ambientShadow, spotColor = c.ambientShadow)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = stateBadgeIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size((size * 0.15f).coerceIn(11.dp, 15.dp))
                    )
                }
            }
        }
    }
}
