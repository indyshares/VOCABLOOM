package com.example.domain.logic

import com.example.domain.model.AnchorBindPose
import com.example.domain.model.AnchorTransform
import com.example.domain.model.CharacterAnchorId
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotExpression
import com.example.domain.model.MotionQuality
import com.example.domain.model.RigTransformState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hierarchical 2D Character Rig solver for VOCABLOOM_MASCOT_001.
 * Calculates all 14 attachment anchors in world canvas coordinates from bone transforms
 * so equipped headwear, glasses, scarves, backpacks, outfits, and handheld props
 * move seamlessly with breathing, walking, jumping, dancing, and celebrating.
 */
object CharacterRig {

    val defaultBindPoses: Map<CharacterAnchorId, AnchorBindPose> = mapOf(
        CharacterAnchorId.GROUND_ANCHOR to AnchorBindPose(CharacterAnchorId.GROUND_ANCHOR, 0.50f, 0.89f, 1.00f),
        CharacterAnchorId.AURA_ANCHOR to AnchorBindPose(CharacterAnchorId.AURA_ANCHOR, 0.50f, 0.54f, 1.06f),
        CharacterAnchorId.BACK_ANCHOR to AnchorBindPose(CharacterAnchorId.BACK_ANCHOR, 0.30f, 0.57f, 0.46f),
        CharacterAnchorId.BODY_ANCHOR to AnchorBindPose(CharacterAnchorId.BODY_ANCHOR, 0.50f, 0.67f, 0.64f),
        CharacterAnchorId.NECK_ANCHOR to AnchorBindPose(CharacterAnchorId.NECK_ANCHOR, 0.51f, 0.56f, 0.40f),
        CharacterAnchorId.LEFT_WING_ANCHOR to AnchorBindPose(CharacterAnchorId.LEFT_WING_ANCHOR, 0.25f, 0.65f, 0.30f),
        CharacterAnchorId.RIGHT_WING_ANCHOR to AnchorBindPose(CharacterAnchorId.RIGHT_WING_ANCHOR, 0.76f, 0.63f, 0.30f),
        CharacterAnchorId.LEFT_HAND_ANCHOR to AnchorBindPose(CharacterAnchorId.LEFT_HAND_ANCHOR, 0.21f, 0.68f, 0.32f),
        CharacterAnchorId.RIGHT_HAND_ANCHOR to AnchorBindPose(CharacterAnchorId.RIGHT_HAND_ANCHOR, 0.78f, 0.64f, 0.34f),
        CharacterAnchorId.FACE_ANCHOR to AnchorBindPose(CharacterAnchorId.FACE_ANCHOR, 0.52f, 0.40f, 0.38f),
        CharacterAnchorId.FOREHEAD_ANCHOR to AnchorBindPose(CharacterAnchorId.FOREHEAD_ANCHOR, 0.51f, 0.27f, 0.40f),
        CharacterAnchorId.HEAD_ANCHOR to AnchorBindPose(CharacterAnchorId.HEAD_ANCHOR, 0.50f, 0.17f, 0.46f),
        CharacterAnchorId.LEAF_ANCHOR to AnchorBindPose(CharacterAnchorId.LEAF_ANCHOR, 0.45f, 0.13f, 0.22f),
        CharacterAnchorId.EMOTE_ANCHOR to AnchorBindPose(CharacterAnchorId.EMOTE_ANCHOR, 0.79f, 0.18f, 0.28f)
    )

    fun solve(
        state: MascotAnimationState,
        phase: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        motionQuality: MotionQuality,
        bindPoses: Map<CharacterAnchorId, AnchorBindPose> = defaultBindPoses
    ): RigTransformState {
        val reduceMotion = motionQuality == MotionQuality.REDUCE_MOTION
        val lowMotion = motionQuality == MotionQuality.LOW
        val p = phase.coerceIn(0f, 1f)
        val tau = (p * 2.0 * PI)
        val wave = sin(tau).toFloat()
        val doubleWave = sin(tau * 2.0).toFloat()
        val absWave = kotlin.math.abs(wave)

        val motionGain = when {
            reduceMotion -> 0f
            lowMotion -> 0.50f
            else -> 1f
        }

        val normBobY = when (state) {
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                -0.055f * absWave * motionGain
            MascotAnimationState.JUMP ->
                -0.080f * absWave * motionGain
            MascotAnimationState.CORRECT, MascotAnimationState.HAPPY ->
                -0.036f * absWave * motionGain
            MascotAnimationState.WALKING ->
                -0.025f * absWave * motionGain
            MascotAnimationState.DANCE ->
                -0.030f * kotlin.math.abs(doubleWave) * motionGain
            MascotAnimationState.SLEEP ->
                0.008f * wave * motionGain
            else ->
                -0.014f * wave * motionGain
        }

        val normOffsetX = when (state) {
            MascotAnimationState.DANCE -> 0.028f * wave * motionGain
            MascotAnimationState.WALKING -> 0.014f * cos(tau).toFloat() * motionGain
            MascotAnimationState.WRONG, MascotAnimationState.SAD -> 0.012f * doubleWave * motionGain
            else -> 0f
        }

        val bodyRot = when (state) {
            MascotAnimationState.WALKING -> 5.0f * wave * motionGain
            MascotAnimationState.DANCE -> 7.5f * wave * motionGain
            MascotAnimationState.THINKING -> (-5.5f + 2.0f * wave) * motionGain
            MascotAnimationState.WRONG, MascotAnimationState.SAD -> (-4.5f + 3.0f * doubleWave) * motionGain
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                4.5f * wave * motionGain
            MascotAnimationState.WAVE -> 3.0f * wave * motionGain
            else -> 1.2f * wave * motionGain
        }

        val squash = when (state) {
            MascotAnimationState.JUMP, MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP ->
                0.045f * wave * motionGain
            MascotAnimationState.SLEEP -> 0.018f * wave * motionGain
            else -> 0.015f * wave * motionGain
        }
        val baseScale = when {
            state == MascotAnimationState.LEVEL_UP || state == MascotAnimationState.RANK_UP -> 1.05f
            state == MascotAnimationState.CORRECT -> 1.03f
            state == MascotAnimationState.SAD -> 0.96f
            else -> 1f
        }
        val scaleX = baseScale * (1f - squash * 0.55f)
        val scaleY = baseScale * (1f + squash * 0.65f)

        val headRot = when (state) {
            MascotAnimationState.LOOK_AROUND -> 7.0f * wave * motionGain
            MascotAnimationState.THINKING -> -7.0f * motionGain
            MascotAnimationState.READING -> 4.0f * motionGain
            else -> bodyRot * 0.65f
        }
        val leafRot = (bodyRot * 1.25f) + (4.0f * cos(tau).toFloat() * motionGain)

        val expression = when (state) {
            MascotAnimationState.BLINK -> MascotExpression.BLINK
            MascotAnimationState.IDLE -> if (!reduceMotion && p > 0.88f) MascotExpression.BLINK else MascotExpression.NEUTRAL
            MascotAnimationState.HAPPY, MascotAnimationState.WAVE, MascotAnimationState.DANCE,
            MascotAnimationState.CORRECT, MascotAnimationState.JUMP -> MascotExpression.HAPPY
            MascotAnimationState.CELEBRATE, MascotAnimationState.LEVEL_UP, MascotAnimationState.RANK_UP ->
                MascotExpression.CELEBRATE
            MascotAnimationState.THINKING -> MascotExpression.THINKING
            MascotAnimationState.READING -> MascotExpression.READING
            MascotAnimationState.SAD, MascotAnimationState.WRONG -> MascotExpression.SAD
            MascotAnimationState.SLEEP -> MascotExpression.SLEEP
            MascotAnimationState.SURPRISE -> MascotExpression.SURPRISE
            else -> MascotExpression.NEUTRAL
        }

        val torsoPivotX = canvasWidth * 0.50f
        val torsoPivotY = canvasHeight * 0.64f
        val headPivotX = canvasWidth * 0.50f
        val headPivotY = canvasHeight * 0.42f

        val anchors = LinkedHashMap<CharacterAnchorId, AnchorTransform>(CharacterAnchorId.entries.size)
        for (anchorId in CharacterAnchorId.entries) {
            val bp = bindPoses[anchorId] ?: defaultBindPoses.getValue(anchorId)
            val baseX = bp.normX * canvasWidth
            val baseY = bp.normY * canvasHeight

            if (anchorId == CharacterAnchorId.GROUND_ANCHOR || anchorId == CharacterAnchorId.AURA_ANCHOR) {
                anchors[anchorId] = AnchorTransform(
                    anchorId = anchorId,
                    xPx = baseX + (if (anchorId == CharacterAnchorId.AURA_ANCHOR) normOffsetX * canvasWidth * 0.5f else 0f),
                    yPx = baseY + (if (anchorId == CharacterAnchorId.AURA_ANCHOR) normBobY * canvasHeight * 0.5f else 0f),
                    rotationDeg = if (anchorId == CharacterAnchorId.AURA_ANCHOR) bodyRot * 0.25f else 0f,
                    scale = bp.baseScale
                )
                continue
            }

            // Hierarchical bone rotation around torso pivot + head pivot
            val isHeadChild = anchorId.parentBone == "head_bone" || anchorId.parentBone == "leaf_sprout_bone"
            val pivotX = if (isHeadChild) headPivotX else torsoPivotX
            val pivotY = if (isHeadChild) headPivotY else torsoPivotY
            val rotDeg = when (anchorId.parentBone) {
                "leaf_sprout_bone" -> leafRot
                "head_bone" -> headRot
                else -> bodyRot
            }
            val rad = rotDeg * (PI / 180.0)
            val dx = (baseX - pivotX) * scaleX
            val dy = (baseY - pivotY) * scaleY
            val rx = (dx * cos(rad) - dy * sin(rad)).toFloat()
            val ry = (dx * sin(rad) + dy * cos(rad)).toFloat()

            // Secondary hand wave lift
            val extraHandY = if (
                (anchorId == CharacterAnchorId.RIGHT_HAND_ANCHOR || anchorId == CharacterAnchorId.LEFT_HAND_ANCHOR) &&
                (state == MascotAnimationState.WAVE || state == MascotAnimationState.CELEBRATE || state == MascotAnimationState.LEVEL_UP)
            ) {
                -0.065f * canvasHeight * absWave * motionGain
            } else 0f

            anchors[anchorId] = AnchorTransform(
                anchorId = anchorId,
                xPx = pivotX + rx + (normOffsetX * canvasWidth),
                yPx = pivotY + ry + (normBobY * canvasHeight) + extraHandY,
                rotationDeg = rotDeg,
                scale = bp.baseScale * ((scaleX + scaleY) * 0.5f)
            )
        }

        val shadowScale = (1f + normBobY * 1.6f).coerceIn(0.68f, 1.05f)
        return RigTransformState(
            animationState = state,
            phase = p,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            bodyOffsetX = normOffsetX * canvasWidth,
            bodyOffsetY = normBobY * canvasHeight,
            bodyRotationDeg = bodyRot,
            bodyScaleX = scaleX,
            bodyScaleY = scaleY,
            headRotationDeg = headRot,
            leafRotationDeg = leafRot,
            shadowScale = shadowScale,
            expression = expression,
            anchors = anchors
        )
    }
}
