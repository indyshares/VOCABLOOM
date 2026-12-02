package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuestDifficulty
import com.example.ui.components.AchievementEmblem
import com.example.ui.components.VocabloomMascotAvatar
import com.example.ui.components.XpProgressBar
import com.example.ui.components.clay.ClayActionTile
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayProgressBar
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.HomeUiState

@Composable
fun GameMenuScreen(
    state: HomeUiState,
    onPlayFlashcards: () -> Unit,
    onPlayContinue: (String) -> Unit,
    onOpenCustomPlay: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPronunciation: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenProgress: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onClaimDailyReward: () -> Unit,
    onDismissRewardPopup: () -> Unit,
    onDismissLevelUp: () -> Unit,
    onOpenMissionsHub: () -> Unit = {},
    onMascotTap: () -> Unit = {},
    onOpenSoundAcademy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val stats = state.personalStats
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI

    var showXpHistoryDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Header + Coins Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.get("home_tagline"),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ClayStatPill(
                    text = "${profile?.coins ?: 0}",
                    accentColor = c.warning,
                    containerColor = c.warningContainer,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Coins",
                            tint = c.onWarningContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_coins_pill")
                )
            }

            // 1. COMPACT PLAYER HUD BANNER
            ClayCard(
                containerColor = c.surface,
                borderColor = c.border,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_player_profile_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VocabloomMascotAvatar(
                            mood = state.mascotMood,
                            size = 66.dp,
                            equippedCosmetics = state.equippedCosmetics,
                            motionQuality = state.settings.motionQuality,
                            customPose = profile?.activeMascotPose,
                            onClick = {
                                onMascotTap()
                                onOpenProfile()
                            },
                            modifier = Modifier.testTag("home_mascot_avatar")
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val rankTitle = profile?.equippedTitleId
                                ?: "${state.playerRank.symbol} ${if (isThai) state.playerRank.titleTh else state.playerRank.titleEn}"
                            Text(
                                text = "Lv.${state.levelInfo.level} • $rankTitle",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { showXpHistoryDialog = true },
                                    shape = RoundedCornerShape(50),
                                    color = c.primaryContainer,
                                    border = BorderStroke(1.dp, c.primary.copy(alpha = if (c.isDark) 0.28f else 0.42f)),
                                    modifier = Modifier.testTag("home_xp_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "XP History",
                                            tint = c.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${profile?.totalXp ?: 0} XP",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { showStreakDialog = true },
                                    shape = RoundedCornerShape(50),
                                    color = c.warningContainer,
                                    border = BorderStroke(1.dp, c.warning.copy(alpha = if (c.isDark) 0.28f else 0.50f)),
                                    modifier = Modifier.testTag("home_streak_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Streak Calendar",
                                            tint = c.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${profile?.currentStreak ?: 0}d",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.onWarningContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = c.successContainer,
                                    border = BorderStroke(1.dp, c.success.copy(alpha = if (c.isDark) 0.28f else 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoStories,
                                            contentDescription = null,
                                            tint = c.onSuccessContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${stats?.learnedWordsCount ?: 0}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.onSuccessContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    XpProgressBar(
                        level = state.levelInfo.level,
                        title = state.levelInfo.title,
                        currentLevelXp = state.levelInfo.currentLevelXp,
                        nextLevelXp = state.levelInfo.nextLevelRequiredXp,
                        progressFraction = state.levelInfo.progressFraction
                    )
                }
            }

            // 2. CONTINUE LEARNING HERO CLAY CARD (Visible above the fold)
            val isNewUser = (stats?.learnedWordsCount ?: 0) == 0 && (profile?.totalXp ?: 0) == 0
            val todayDone = (stats?.todayLearnedCount ?: 0) >= state.settings.dailyGoalCards
            val continueTargetRoute = when {
                isNewUser -> "flashcards"
                state.dueReviewCount > 0 -> "review"
                todayDone -> "quiz"
                else -> state.continueLearning.modeRoute
            }
            val continueTitle = if (isNewUser) s.get("home_continue_new_title") else s.get("home_continue_title")
            val continueSubtitle = when {
                isNewUser -> s.get("home_continue_new_sub")
                state.dueReviewCount > 0 -> s.format("home_continue_due_sub", "count" to state.dueReviewCount)
                todayDone -> s.get("home_continue_done_sub")
                else -> {
                    val modeLabel = when (state.continueLearning.modeRoute) {
                        "quiz" -> s.get("mode_quiz")
                        "pronunciation" -> s.get("mode_pronunciation")
                        "review" -> s.get("mode_review")
                        else -> s.get("mode_flashcards")
                    }
                    val detail = state.continueLearning.lastWordLemma
                        ?: state.continueLearning.wordbookId
                        ?: s.format("menu_entries_offline", "count" to state.totalWordsCount, "version" to (state.installedDataset?.version ?: "2.2.0"))
                    s.format("home_continue_resume_sub", "mode" to modeLabel, "book" to detail)
                }
            }
            val continueCtaLabel = if (isNewUser) s.get("home_continue_start_cta") else s.get("home_continue_cta")

            ClayElevatedCard(
                containerColor = c.surfaceElevated,
                borderColor = c.primary.copy(alpha = 0.45f),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_continue_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = continueTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = continueSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ClayButton(
                        text = continueCtaLabel,
                        onClick = { onPlayContinue(continueTargetRoute) },
                        style = ClayButtonStyle.PRIMARY,
                        minHeight = 54.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_play_button"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = c.onPrimary
                            )
                        }
                    )
                }
            }

            // 3. DAILY REWARD & QUESTS
            val dailyReward = state.dailyRewardStatus
            if (dailyReward != null) {
                ClayCard(
                    containerColor = c.surface,
                    borderColor = c.warning.copy(alpha = if (dailyReward.isClaimedToday) 0.30f else 0.70f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_daily_reward_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = c.warningContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = c.onWarningContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = s.get("home_daily_reward_title"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = c.warningContainer,
                                    border = BorderStroke(1.dp, c.warning.copy(alpha = if (c.isDark) 0.28f else 0.50f))
                                ) {
                                    Text(
                                        text = s.format("home_daily_reward_day", "day" to dailyReward.currentDayCycle),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.onWarningContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = if (dailyReward.isClaimedToday) {
                                    s.get("home_daily_reward_claimed")
                                } else {
                                    s.format(
                                        "home_daily_reward_ready",
                                        "xp" to dailyReward.xpReward,
                                        "coins" to dailyReward.coinReward
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (dailyReward.isClaimedToday) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Claimed",
                                tint = c.success,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            ClayButton(
                                text = s.get("home_daily_reward_claim_cta"),
                                onClick = onClaimDailyReward,
                                style = ClayButtonStyle.PRIMARY,
                                minHeight = 46.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .widthIn(min = 84.dp)
                                    .testTag("home_claim_daily_reward")
                            )
                        }
                    }
                }
            }

            if (state.quests.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.get("home_daily_missions_title"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    TextButton(
                        onClick = onOpenMissionsHub,
                        modifier = Modifier.testTag("home_missions_hub_button")
                    ) {
                        Text(
                            text = s.get("menu_personal_goals"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.primary
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.quests.take(3).forEach { quest ->
                        val (diffColor, diffContainer, diffFg) = when (quest.difficulty) {
                            QuestDifficulty.EASY -> Triple(c.success, c.successContainer, c.onSuccessContainer)
                            QuestDifficulty.MEDIUM -> Triple(c.secondary, c.secondaryContainer, c.onSecondaryContainer)
                            QuestDifficulty.HARD -> Triple(c.primary, c.primaryContainer, c.onPrimaryContainer)
                        }
                        ClayCard(
                            containerColor = c.surface,
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = diffContainer,
                                            border = BorderStroke(1.dp, diffColor.copy(alpha = if (c.isDark) 0.30f else 0.45f))
                                        ) {
                                            Text(
                                                text = if (isThai) quest.difficulty.labelTh else quest.difficulty.labelEn,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = diffFg,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = quest.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = quest.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ClayProgressBar(
                                            progress = (quest.currentCount.toFloat() / quest.targetCount.toFloat()).coerceIn(0f, 1f),
                                            height = 8.dp,
                                            fillColor = diffColor,
                                            trackColor = c.surfaceSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "+${quest.xpReward} XP • +${quest.coinReward}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = c.onWarningContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                when {
                                    quest.isClaimed -> Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Quest claimed",
                                        tint = c.success
                                    )
                                    quest.canClaim -> ClayButton(
                                        text = "+${quest.xpReward}",
                                        onClick = { onClaimQuest(quest.questId) },
                                        style = ClayButtonStyle.PRIMARY,
                                        minHeight = 46.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .widthIn(min = 68.dp)
                                            .testTag("quest_claim_${quest.questId}")
                                    )
                                    else -> Text(
                                        text = "${quest.currentCount}/${quest.targetCount}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. LEARNING MODES (Sound Academy Recommended + 2x2 Clay Grid + Custom Play)
            Text(
                text = s.get("menu_learning_modes"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )

            ClayElevatedCard(
                onClick = onOpenSoundAcademy,
                containerColor = c.successContainer.copy(alpha = if (c.isDark) 0.42f else 0.72f),
                borderColor = c.success.copy(alpha = 0.75f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mode_sound_academy_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.success,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = s.get("mode_sound_academy"),
                                tint = c.onSuccess,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = s.get("mode_sound_academy"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = c.success,
                                modifier = Modifier.testTag("sound_academy_recommended_badge")
                            ) {
                                Text(
                                    text = s.get("sa_recommended_badge"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.onSuccess,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = s.get("mode_sound_academy_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameModeCard(
                        title = s.get("mode_flashcards"),
                        subtitle = s.get("mode_flashcards_sub"),
                        icon = Icons.Rounded.Style,
                        accentColor = c.primary,
                        containerTint = c.primaryContainer,
                        iconTint = c.onPrimaryContainer,
                        onClick = onPlayFlashcards,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_flashcards_card")
                    )
                    GameModeCard(
                        title = s.get("mode_quiz"),
                        subtitle = s.get("mode_quiz_sub"),
                        icon = Icons.Rounded.Quiz,
                        accentColor = c.secondary,
                        containerTint = c.secondaryContainer,
                        iconTint = c.onSecondaryContainer,
                        onClick = onOpenQuiz,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_quiz_card")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameModeCard(
                        title = s.get("mode_pronunciation"),
                        subtitle = s.get("mode_pronunciation_sub"),
                        icon = Icons.Rounded.GraphicEq,
                        accentColor = c.success,
                        containerTint = c.successContainer,
                        iconTint = c.onSuccessContainer,
                        onClick = onOpenPronunciation,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_pronunciation_card")
                    )
                    GameModeCard(
                        title = s.get("mode_review"),
                        subtitle = if (state.dueReviewCount > 0) {
                            s.format("mode_review_due", "count" to state.dueReviewCount)
                        } else {
                            s.get("mode_review_caught_up")
                        },
                        icon = Icons.Rounded.Replay,
                        accentColor = c.warning,
                        containerTint = c.warningContainer,
                        iconTint = c.onWarningContainer,
                        badgeCount = state.dueReviewCount,
                        badgeContentColor = c.onWarning,
                        onClick = onOpenReview,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_review_card")
                    )
                }
            }

            // Custom Play Clay Action Tile
            ClayActionTile(
                onClick = onOpenCustomPlay,
                containerColor = c.surface,
                borderColor = c.secondary.copy(alpha = 0.50f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(15.dp),
                modifier = Modifier.testTag("home_custom_play_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = c.secondaryContainer,
                        border = BorderStroke(1.dp, c.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = c.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.get("menu_custom_play_title"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Text(
                            text = s.get("menu_custom_play_subtitle"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 5. LEARNING JOURNEY (A1 -> C2 Adventure Map)
            val journeys = stats?.journeys.orEmpty()
            if (journeys.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = s.get("home_journey_title"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    Text(
                        text = s.get("home_journey_sub"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("home_learning_journey_row"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    journeys.forEach { realm ->
                        LearningJourneyCard(
                            realm = realm,
                            isThai = isThai,
                            onClick = onPlayFlashcards
                        )
                    }
                }
            }

            // 6. ACHIEVEMENTS PREVIEW
            if (state.achievements.isNotEmpty()) {
                val unlockedCount = state.achievements.count { it.isUnlocked }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.get("home_achievements_preview_title"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = c.textPrimary
                    )
                    TextButton(
                        onClick = onOpenProgress,
                        modifier = Modifier.testTag("home_achievements_see_all")
                    ) {
                        Text(
                            text = s.format(
                                "home_achievements_see_all",
                                "unlocked" to unlockedCount,
                                "total" to state.achievements.size
                            ),
                            color = c.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                val previewItems = (state.achievements.filter { it.isUnlocked }.takeLast(4) +
                    state.achievements.filter { !it.isUnlocked }.take(4)).distinctBy { it.id }.take(5)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    previewItems.forEach { ach ->
                        ClayCard(
                            onClick = onOpenProgress,
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.width(120.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AchievementEmblem(achievement = ach, size = 50.dp)
                                Text(
                                    text = if (isThai) ach.titleTh else ach.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showXpHistoryDialog) {
        XpHistoryClayDialog(
            events = stats?.recentXpHistory.orEmpty(),
            onDismiss = { showXpHistoryDialog = false }
        )
    }

    if (showStreakDialog) {
        StreakCalendarClayDialog(
            activeDates = stats?.activeDates.orEmpty(),
            onDismiss = { showStreakDialog = false }
        )
    }

    state.recentRewardPopup?.let { (xp, coins) ->
        DailyRewardClaimedClayDialog(
            xp = xp,
            coins = coins,
            onDismiss = onDismissRewardPopup
        )
    }

    state.levelUpCelebrationLevel?.let { lvl ->
        LevelUpClayDialog(
            level = lvl,
            levelTitle = state.levelInfo.title,
            onDismiss = onDismissLevelUp
        )
    }
}
