package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MotionQuality
import com.example.domain.model.SessionFilter
import com.example.ui.components.CefrBadge
import com.example.ui.components.GameConfigureDialog
import com.example.ui.components.PosBadge
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayEmptyState
import com.example.ui.components.clay.ClayGameHeader
import com.example.ui.components.clay.ClayIconButton
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStageCard
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.darkenColor
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayElevation
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit,
    equippedCosmetics: Map<EquipmentSlot, CosmeticItem> = emptyMap(),
    motionQuality: MotionQuality = MotionQuality.NORMAL,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    BackHandler(onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ClayGameHeader(
                centerLabel = if (state.questions.isEmpty()) {
                    s.get("quiz_title")
                } else {
                    s.format(
                        "quiz_question_progress",
                        "current" to (state.currentIndex + 1),
                        "total" to state.questions.size
                    )
                },
                xpEarned = state.xpEarned,
                onClose = onBack,
                hasActiveConfig = state.activeFilter.hasAnyFilter,
                onOpenConfig = { viewModel.setFilterSheetVisible(true) },
                configTestTag = "quiz_filter_button",
                closeContentDescription = s.get("common_close")
            )

            // Arcade Clay Progress + Combo Streak Pill
            if (state.questions.isNotEmpty() && !state.isComplete) {
                val targetProgress = ((state.currentIndex + if (state.isAnswerSubmitted) 1 else 0).toFloat() /
                    state.questions.size.toFloat()).coerceIn(0f, 1f)
                val comboScale by animateFloatAsState(
                    targetValue = if (state.comboCount >= 2) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "comboScale"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ClayProgressBar(
                        progress = targetProgress,
                        height = 12.dp,
                        fillColor = c.success,
                        modifier = Modifier.weight(1f)
                    )

                    if (state.comboCount >= 2) {
                        ClayStatPill(
                            text = s.format("quiz_combo", "count" to state.comboCount),
                            accentColor = c.primary,
                            containerColor = c.primaryContainer,
                            modifier = Modifier.graphicsLayer {
                                scaleX = comboScale
                                scaleY = comboScale
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = c.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    VocabloomAnimatedMascot(
                        animationState = MascotAnimationState.IDLE,
                        equippedCosmetics = equippedCosmetics,
                        motionQuality = motionQuality,
                        size = 42.dp,
                        listenToReactionBus = true,
                        modifier = Modifier.testTag("quiz_mascot_buddy")
                    )
                }
            }

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.primary)
                    }
                }
                state.questions.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ClayEmptyState(
                            title = s.get("quiz_no_questions"),
                            subtitle = s.get("quiz_no_questions_sub"),
                            iconBadge = {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = c.secondary,
                                    modifier = Modifier.size(34.dp)
                                )
                            },
                            primaryActionLabel = s.get("quiz_reset_filters"),
                            onPrimaryAction = { viewModel.startQuizWithFilter(SessionFilter()) }
                        )
                    }
                }
                state.isComplete -> {
                    val accuracy = if (state.questions.isNotEmpty()) {
                        (state.correctCount * 100) / state.questions.size
                    } else 0
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ClayElevatedCard(
                            borderColor = c.warning.copy(alpha = 0.50f),
                            contentPadding = PaddingValues(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.warningContainer,
                                    border = BorderStroke(2.dp, c.warning.copy(alpha = 0.55f)),
                                    modifier = Modifier.size(136.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_celebration_trophy),
                                        contentDescription = stringResource(id = R.string.cd_trophy),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Text(
                                    text = s.get("quiz_finished"),
                                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = c.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = s.format(
                                            "quiz_score_summary",
                                            "correct" to state.correctCount,
                                            "total" to state.questions.size,
                                            "accuracy" to accuracy,
                                            "xp" to state.xpEarned
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = c.onPrimaryContainer,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        ClayButton(
                            text = s.get("quiz_play_new"),
                            style = ClayButtonStyle.PRIMARY,
                            onClick = { viewModel.replayCurrentFilter() },
                            modifier = Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ClayButton(
                            text = s.get("quiz_back_menu"),
                            style = ClayButtonStyle.OUTLINE,
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                state.currentQuestion != null -> {
                    val q = state.currentQuestion!!
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Soft 3D Clay Question Stage Card
                        ClayStageCard(
                            accentColor = c.primary,
                            containerColor = c.surfaceElevated,
                            borderColor = c.primary.copy(alpha = 0.35f),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = c.secondaryContainer,
                                            border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = q.type.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = c.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        q.wordEntry.cefrLevel?.let { CefrBadge(level = it) }
                                    }
                                    ClayIconButton(
                                        onClick = { viewModel.speakPromptWord() },
                                        containerColor = c.primaryContainer,
                                        borderColor = c.primary.copy(alpha = 0.40f),
                                        cornerRadius = 50.dp,
                                        size = 44.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = s.get("pron_hear_sentence"),
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = q.prompt,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.textPrimary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val hintText = q.subtitleHint ?: s.get("quiz_tap_to_answer")
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PosBadge(pos = q.wordEntry.partOfSpeech)
                                }
                            }
                        }

                        // Tactile 3D Clay Option Tiles (A / B / C / D)
                        val keyLetters = listOf("A", "B", "C", "D")
                        val idleKeyPairs = listOf(
                            c.primaryContainer to c.onPrimaryContainer,
                            c.successContainer to c.onSuccessContainer,
                            c.warningContainer to c.onWarningContainer,
                            c.secondaryContainer to c.onSecondaryContainer
                        )
                        q.options.forEachIndexed { idx, optionText ->
                            val isSelected = state.selectedOptionIndex == idx
                            val isCorrectOption = idx == q.correctOptionIndex
                            val isWrongSelected = state.isAnswerSubmitted && isSelected && !isCorrectOption

                            ClayQuizOptionTile(
                                keyLetter = keyLetters.getOrElse(idx) { "${idx + 1}" },
                                optionText = optionText,
                                isSubmitted = state.isAnswerSubmitted,
                                isSelected = isSelected,
                                isCorrectOption = isCorrectOption,
                                isWrongSelected = isWrongSelected,
                                idleBadgeContainer = idleKeyPairs.getOrElse(idx) { c.primaryContainer to c.onPrimaryContainer }.first,
                                idleBadgeContent = idleKeyPairs.getOrElse(idx) { c.primaryContainer to c.onPrimaryContainer }.second,
                                onClick = { viewModel.submitAnswer(idx) },
                                modifier = Modifier.testTag("quiz_option_$idx")
                            )
                        }

                        AnimatedVisibility(
                            visible = state.isAnswerSubmitted,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            val gotItRight = state.selectedOptionIndex == q.correctOptionIndex
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ClayCard(
                                    containerColor = if (gotItRight) c.successContainer else c.errorContainer,
                                    borderColor = if (gotItRight) c.success.copy(alpha = 0.50f) else c.error.copy(alpha = 0.50f),
                                    lipColor = if (gotItRight) c.success.copy(alpha = 0.28f) else c.error.copy(alpha = 0.28f),
                                    contentPadding = PaddingValues(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (gotItRight) s.get("quiz_correct_title") else s.get("quiz_wrong_title"),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (gotItRight) c.onSuccessContainer else c.onErrorContainer
                                        )
                                        Text(
                                            text = q.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.textPrimary
                                        )
                                    }
                                }
                                ClayButton(
                                    text = if (state.currentIndex + 1 < state.questions.size) {
                                        s.get("quiz_next_question")
                                    } else {
                                        s.get("quiz_see_results")
                                    },
                                    style = ClayButtonStyle.PRIMARY,
                                    onClick = { viewModel.nextQuestion() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_next_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showFilterSheet) {
        val selectedBook = state.activeFilter.effectiveWordbooks.firstOrNull()
        GameConfigureDialog(
            testTagPrefix = "quiz",
            selectedCefr = state.activeFilter.cefrLevel,
            hasMultipleCefr = state.activeFilter.effectiveCefrLevels.size > 1,
            selectedPos = state.activeFilter.partOfSpeech,
            hasMultiplePos = state.activeFilter.effectivePartsOfSpeech.size > 1,
            selectedWordbookId = selectedBook,
            onSelectCefr = { lvl -> viewModel.updateFilterQuick(cefr = lvl) },
            onSelectPos = { pos -> viewModel.updateFilterQuick(pos = pos) },
            onSelectWordbook = { bookId ->
                viewModel.updateFilterQuick(
                    oxfordOnly = bookId == "oxford",
                    wordbookId = bookId
                )
            },
            onResetAll = { viewModel.startQuizWithFilter(SessionFilter()) },
            onDismiss = { viewModel.setFilterSheetVisible(false) }
        )
    }
}

@Composable
private fun ClayQuizOptionTile(
    keyLetter: String,
    optionText: String,
    isSubmitted: Boolean,
    isSelected: Boolean,
    isCorrectOption: Boolean,
    isWrongSelected: Boolean,
    idleBadgeContainer: Color,
    idleBadgeContent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetBorderColor = when {
        !isSubmitted -> c.border
        isCorrectOption -> c.success
        isWrongSelected -> c.error
        else -> c.border.copy(alpha = 0.55f)
    }
    val targetLipColor = when {
        !isSubmitted -> c.surfaceLip
        isCorrectOption -> darkenColor(c.success, 0.20f)
        isWrongSelected -> darkenColor(c.error, 0.20f)
        else -> c.surfaceLip.copy(alpha = 0.50f)
    }
    val targetBgColor = when {
        !isSubmitted -> c.surface
        isCorrectOption -> c.successContainer
        isWrongSelected -> c.errorContainer
        else -> c.surfaceSecondary.copy(alpha = 0.72f)
    }

    val borderColor by animateColorAsState(targetBorderColor, label = "optBorder")
    val lipColor by animateColorAsState(targetLipColor, label = "optLip")
    val bgColor by animateColorAsState(targetBgColor, label = "optBg")
    val lipHeight by animateDpAsState(
        targetValue = when {
            !isSubmitted && isPressed -> 0.dp
            isSubmitted && !isSelected && !isCorrectOption -> 1.dp
            else -> ClayElevation.lipMd
        },
        label = "optLipHeight"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            !isSubmitted && isPressed -> 0.985f
            isSubmitted && (isSelected || isCorrectOption) -> 1.012f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "optScale"
    )

    val badgeContainer = when {
        isSubmitted && isCorrectOption -> c.success
        isWrongSelected -> c.error
        else -> idleBadgeContainer
    }
    val badgeFg = when {
        isSubmitted && isCorrectOption -> c.onSuccess
        isWrongSelected -> c.onError
        else -> idleBadgeContent
    }
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (!isSubmitted && isPressed) 1.dp else ClayElevation.shadowSm,
                shape = shape,
                ambientColor = c.ambientShadow,
                spotColor = c.ambientShadow
            )
            .clip(shape)
            .background(lipColor, shape)
            .padding(bottom = lipHeight)
    ) {
        Surface(
            shape = shape,
            color = bgColor,
            border = BorderStroke(
                width = if (isSubmitted && (isCorrectOption || isWrongSelected)) 1.8.dp else 1.2.dp,
                color = borderColor
            ),
            modifier = modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = !isSubmitted,
                    onClick = onClick
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeContainer,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.25f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = keyLetter,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = badgeFg
                        )
                    }
                }
                Text(
                    text = optionText,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isSubmitted && isCorrectOption) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Correct",
                        tint = c.success
                    )
                } else if (isWrongSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = "Incorrect",
                        tint = c.error
                    )
                }
            }
        }
    }
}
