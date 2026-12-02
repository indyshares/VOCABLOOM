package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.ui.components.AchievementEmblem
import com.example.ui.components.VocabloomMascotAvatar
import com.example.ui.components.XpProgressBar
import com.example.ui.components.clay.ClayActionTile
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.HomeUiState

@Composable
fun ProfileScreen(
    state: HomeUiState,
    onOpenUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenShop: () -> Unit = {},
    onOpenWardrobe: () -> Unit = {},
    onOpenLevels: () -> Unit = {},
    onOpenMissionsLedger: () -> Unit = {},
    onOpenAudioCredits: () -> Unit = {},
    onOpenAssetManager: () -> Unit = {},
    onOpenUpdateHistory: () -> Unit = {},
    onMascotTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = appStrings()
    val c = ClayTheme.colors
    val profile = state.profile
    val stats = state.personalStats
    val isThai = state.settings.language == AppLanguage.THAI
    val unlockedCount = state.achievements.count { it.isUnlocked }
    val totalAchievements = state.achievements.size

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = s.get("profile_title"),
                style = MaterialTheme.typography.headlineLarge,
                color = c.textPrimary
            )

            // Player Identity Clay Hero Card
            ClayElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        VocabloomMascotAvatar(
                            mood = state.mascotMood,
                            size = 82.dp,
                            equippedCosmetics = state.equippedCosmetics,
                            motionQuality = state.settings.motionQuality,
                            customPose = profile?.activeMascotPose,
                            onClick = onMascotTap,
                            modifier = Modifier.testTag("profile_mascot_avatar")
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile?.displayName ?: "Word Explorer",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val activeTitle = profile?.equippedTitleId
                                ?: "${state.playerRank.symbol} ${if (isThai) state.playerRank.titleTh else state.playerRank.titleEn}"
                            Text(
                                text = "Lv.${state.levelInfo.level} / 100 • $activeTitle",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClayStatPill(
                                    text = "${profile?.currentStreak ?: 0}d",
                                    accentColor = c.primary,
                                    containerColor = c.surfaceSecondary,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = c.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                )
                                ClayStatPill(
                                    text = "${profile?.coins ?: 0}",
                                    accentColor = c.warning,
                                    containerColor = c.surfaceSecondary,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.MonetizationOn,
                                            contentDescription = null,
                                            tint = c.warning,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                )
                                ClayStatPill(
                                    text = "${stats?.learnedWordsCount ?: 0}",
                                    accentColor = c.success,
                                    containerColor = c.surfaceSecondary,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoStories,
                                            contentDescription = null,
                                            tint = c.success,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                )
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

            // Hub Action Tiles: Dataset Updates, Settings, Progress
            ProfileHubRowCard(
                title = s.get("profile_dataset_card_title"),
                subtitle = if (state.hasUpdateAvailable) {
                    s.get("profile_dataset_available")
                } else {
                    s.format("profile_dataset_latest", "count" to state.totalWordsCount)
                },
                icon = Icons.Rounded.SystemUpdate,
                accentColor = if (state.hasUpdateAvailable) c.primary else c.success,
                containerTint = if (state.hasUpdateAvailable) c.primaryContainer else c.successContainer,
                iconTint = if (state.hasUpdateAvailable) c.onPrimaryContainer else c.onSuccessContainer,
                showAlertDot = state.hasUpdateAvailable,
                onClick = onOpenUpdates,
                modifier = Modifier.testTag("profile_updates_card")
            )

            ProfileHubRowCard(
                title = s.get("profile_settings_card_title"),
                subtitle = s.get("profile_settings_sub"),
                icon = Icons.Rounded.Settings,
                accentColor = c.secondary,
                containerTint = c.secondaryContainer,
                iconTint = c.onSecondaryContainer,
                showAlertDot = false,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("profile_settings_card")
            )

            ProfileHubRowCard(
                title = s.get("progress_achievements"),
                subtitle = s.format(
                    "home_achievements_see_all",
                    "unlocked" to unlockedCount,
                    "total" to totalAchievements
                ),
                icon = Icons.Rounded.EmojiEvents,
                accentColor = c.warning,
                containerTint = c.warningContainer,
                iconTint = c.onWarningContainer,
                showAlertDot = false,
                onClick = onOpenProgress,
                modifier = Modifier.testTag("profile_progress_card")
            )

            // Economy, Cosmetics & Progression Hub
            ProfileHubRowCard(
                title = s.get("profile_shop_title"),
                subtitle = s.get("profile_shop_sub"),
                icon = Icons.Rounded.ShoppingBag,
                accentColor = c.primary,
                containerTint = c.primaryContainer,
                iconTint = c.onPrimaryContainer,
                showAlertDot = false,
                onClick = onOpenShop,
                modifier = Modifier.testTag("profile_shop_card")
            )

            ProfileHubRowCard(
                title = s.get("profile_wardrobe_title"),
                subtitle = s.get("profile_wardrobe_sub"),
                icon = Icons.Rounded.Checkroom,
                accentColor = c.secondary,
                containerTint = c.secondaryContainer,
                iconTint = c.onSecondaryContainer,
                showAlertDot = false,
                onClick = onOpenWardrobe,
                modifier = Modifier.testTag("profile_wardrobe_card")
            )

            ProfileHubRowCard(
                title = s.get("profile_levels_title"),
                subtitle = s.format("profile_levels_sub", "level" to state.levelInfo.level),
                icon = Icons.Rounded.MilitaryTech,
                accentColor = c.warning,
                containerTint = c.warningContainer,
                iconTint = c.onWarningContainer,
                showAlertDot = false,
                onClick = onOpenLevels,
                modifier = Modifier.testTag("profile_levels_card")
            )

            ProfileHubRowCard(
                title = s.get("profile_missions_ledger_title"),
                subtitle = s.get("profile_missions_ledger_sub"),
                icon = Icons.Rounded.Flag,
                accentColor = c.success,
                containerTint = c.successContainer,
                iconTint = c.onSuccessContainer,
                showAlertDot = false,
                onClick = onOpenMissionsLedger,
                modifier = Modifier.testTag("profile_missions_ledger_card")
            )

            // Audio Credits, Asset Manager & Content Update History
            ProfileHubRowCard(
                title = s.get("profile_audio_credits_title"),
                subtitle = s.get("profile_audio_credits_sub"),
                icon = Icons.Rounded.LibraryMusic,
                accentColor = c.success,
                containerTint = c.successContainer,
                iconTint = c.onSuccessContainer,
                showAlertDot = false,
                onClick = onOpenAudioCredits,
                modifier = Modifier.testTag("profile_audio_credits_card")
            )

            ProfileHubRowCard(
                title = s.get("profile_asset_manager_title"),
                subtitle = s.get("profile_asset_manager_sub"),
                icon = Icons.Rounded.FolderZip,
                accentColor = c.secondary,
                containerTint = c.secondaryContainer,
                iconTint = c.onSecondaryContainer,
                showAlertDot = false,
                onClick = onOpenAssetManager,
                modifier = Modifier.testTag("profile_asset_manager_card")
            )

            ProfileHubRowCard(
                title = s.get("profile_update_history_title"),
                subtitle = s.get("profile_update_history_sub"),
                icon = Icons.Rounded.History,
                accentColor = c.primary,
                containerTint = c.primaryContainer,
                iconTint = c.onPrimaryContainer,
                showAlertDot = false,
                onClick = onOpenUpdateHistory,
                modifier = Modifier.testTag("profile_update_history_card")
            )

            // Featured Unlocked Emblems showcase
            val previewBadges = state.achievements.filter { it.isUnlocked }.takeLast(4).ifEmpty {
                state.achievements.take(4)
            }
            if (previewBadges.isNotEmpty()) {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = s.get("home_achievements_preview_title"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            previewBadges.forEach { ach ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.widthIn(max = 76.dp)
                                ) {
                                    AchievementEmblem(achievement = ach, size = 50.dp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isThai) ach.titleTh else ach.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = c.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProfileHubRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerTint: Color,
    iconTint: Color,
    showAlertDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = ClayTheme.colors
    ClayActionTile(
        onClick = onClick,
        containerColor = c.surface,
        borderColor = if (showAlertDot) c.primary.copy(alpha = 0.65f) else c.border,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = containerTint,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                if (showAlertDot) {
                    Surface(
                        shape = CircleShape,
                        color = c.primary,
                        border = BorderStroke(1.5.dp, c.surface),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(11.dp)
                    ) {}
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (showAlertDot) c.primary else c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = c.textSecondary
            )
        }
    }
}
