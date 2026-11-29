package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.mascot.rememberMascotAssetImage
import com.example.domain.logic.EquipmentCompatibilityService
import com.example.domain.model.AppLanguage
import com.example.domain.model.CharacterLoadoutSnapshot
import com.example.domain.model.CosmeticCategory
import com.example.domain.model.CosmeticItem
import com.example.domain.model.CosmeticRarity
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.PlayerRank
import com.example.ui.components.VocabloomAnimatedMascot
import com.example.ui.components.clay.ClayButton
import com.example.ui.components.clay.ClayButtonStyle
import com.example.ui.components.clay.ClayCard
import com.example.ui.components.clay.ClayDialog
import com.example.ui.components.clay.ClayElevatedCard
import com.example.ui.components.clay.ClayFilterChip
import com.example.ui.components.clay.ClaySearchField
import com.example.ui.components.clay.ClayStatPill
import com.example.ui.components.clay.ClayTopBar
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.i18n.appStrings
import com.example.ui.theme.ClayTheme
import com.example.ui.viewmodel.GamificationAndContentViewModel

private enum class ShopSortOption { PRICE_ASC, PRICE_DESC, RARITY, LEVEL }
private enum class ShopOwnershipFilter { ALL, OWNED, LOCKED, AFFORDABLE }

@Composable
private fun CosmeticThumbnailBox(
    item: CosmeticItem,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val previewPath = remember(item.itemId, item.previewAsset, item.assetReference, item.productionStatus) {
        when {
            !item.productionStatus.hasVerifiedRasterAsset() -> null
            item.previewAsset.isNotBlank() &&
                !item.previewAsset.startsWith("vector://") &&
                !item.previewAsset.startsWith("theme://") -> item.previewAsset
            item.assetReference.isNotBlank() &&
                !item.assetReference.startsWith("vector://") &&
                !item.assetReference.startsWith("theme://") -> item.assetReference
            else -> null
        }
    }
    val previewBitmap = rememberMascotAssetImage(previewPath)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.5.dp, accent),
        modifier = modifier.size(54.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = item.nameEn,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                )
            } else {
                Icon(
                    imageVector = when {
                        !item.isMascotEquipment -> Icons.Rounded.Palette
                        item.slot == EquipmentSlot.OUTFIT -> Icons.Rounded.Checkroom
                        item.slot == EquipmentSlot.AURA || item.slot == EquipmentSlot.TRAIL -> Icons.Rounded.AutoAwesome
                        else -> Icons.Rounded.ShoppingBag
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun CosmeticShopScreen(
    viewModel: GamificationAndContentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    val profile = state.profile
    val coins = profile?.coins ?: 0
    val level = state.levelInfo.level

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CosmeticCategory?>(null) }
    var selectedRarity by remember { mutableStateOf<CosmeticRarity?>(null) }
    var ownershipFilter by remember { mutableStateOf(ShopOwnershipFilter.ALL) }
    var sortOption by remember { mutableStateOf(ShopSortOption.PRICE_ASC) }
    var previewItem by remember { mutableStateOf<CosmeticItem?>(null) }
    var confirmPurchaseItem by remember { mutableStateOf<CosmeticItem?>(null) }

    val filtered = remember(
        state.catalog,
        state.ownedItemIds,
        query,
        selectedCategory,
        selectedRarity,
        ownershipFilter,
        sortOption,
        coins,
        level
    ) {
        val q = query.trim()
        state.catalog.asSequence()
            .filter { selectedCategory == null || it.category == selectedCategory }
            .filter { selectedRarity == null || it.rarity == selectedRarity }
            .filter {
                q.isBlank() ||
                    it.nameTh.contains(q, ignoreCase = true) ||
                    it.nameEn.contains(q, ignoreCase = true) ||
                    it.theme.contains(q, ignoreCase = true)
            }
            .filter {
                val owned = it.itemId in state.ownedItemIds
                when (ownershipFilter) {
                    ShopOwnershipFilter.ALL -> true
                    ShopOwnershipFilter.OWNED -> owned
                    ShopOwnershipFilter.LOCKED -> !owned && (level < it.unlockLevel || coins < it.priceCoins)
                    ShopOwnershipFilter.AFFORDABLE -> !owned && level >= it.unlockLevel && coins >= it.priceCoins
                }
            }
            .sortedWith(
                when (sortOption) {
                    ShopSortOption.PRICE_ASC -> compareBy<CosmeticItem> { it.priceCoins }.thenBy { it.unlockLevel }
                    ShopSortOption.PRICE_DESC -> compareByDescending<CosmeticItem> { it.priceCoins }.thenBy { it.unlockLevel }
                    ShopSortOption.RARITY -> compareByDescending<CosmeticItem> { it.rarity.ordinal }.thenBy { it.priceCoins }
                    ShopSortOption.LEVEL -> compareBy<CosmeticItem> { it.unlockLevel }.thenBy { it.priceCoins }
                }
            )
            .toList()
    }

    val previewEquippedMap = remember(state.equippedBySlot, previewItem) {
        previewItem?.let {
            EquipmentCompatibilityService.equipWithCompatibility(state.equippedBySlot, it).equippedSlotsAfter
        } ?: state.equippedBySlot
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("shop_title"),
                onBack = onBack,
                backTestTag = "shop_back_button",
                backContentDescription = s.get("common_back"),
                trailingContent = {
                    ClayStatPill(
                        text = "$coins",
                        accentColor = c.warning,
                        containerColor = c.warningContainer,
                        icon = { Icon(Icons.Rounded.MonetizationOn, null, tint = c.onWarningContainer, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("shop_coin_balance")
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("shop_items_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.feedbackMessage?.let { msg ->
                    item {
                        ClayCard(containerColor = c.primaryContainer, borderColor = c.primary.copy(alpha = 0.45f)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(msg, color = c.onPrimaryContainer, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.dismissFeedback() }) { Text(s.get("common_ok"), color = c.onPrimaryContainer) }
                            }
                        }
                    }
                }

                // Live Preview Mascot Stage
                item {
                    ClayElevatedCard(
                        borderColor = c.primary.copy(alpha = 0.4f),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            VocabloomAnimatedMascot(
                                animationState = MascotAnimationState.CELEBRATE,
                                equippedCosmetics = previewEquippedMap,
                                motionQuality = state.settings.motionQuality,
                                size = 94.dp,
                                onTap = { viewModel.playMascotGreeting() }
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = previewItem?.let { if (isThai) it.nameTh else it.nameEn } ?: s.get("shop_preview_title"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary
                                )
                                Text(
                                    text = previewItem?.let { if (isThai) it.descriptionTh else it.descriptionEn }
                                        ?: s.format("shop_catalog_summary", "owned" to state.ownedItemIds.size, "total" to state.catalog.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ClayButton(
                                        text = s.get("shop_preview_sound"),
                                        onClick = { viewModel.previewCosmeticSound(previewItem?.audioReference ?: "ui_equip") },
                                        style = ClayButtonStyle.SECONDARY,
                                        minHeight = 40.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = c.onSecondary, modifier = Modifier.size(16.dp)) }
                                    )
                                    val pItem = previewItem
                                    if (pItem != null && pItem.itemId !in state.ownedItemIds) {
                                        ClayButton(
                                            text = if (pItem.priceCoins == 0) s.get("shop_free_cta") else "${pItem.priceCoins}",
                                            onClick = { confirmPurchaseItem = pItem },
                                            style = ClayButtonStyle.PRIMARY,
                                            minHeight = 40.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    ClaySearchField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = s.get("shop_search_hint"),
                        inputTestTag = "shop_search_input"
                    )
                }

                // Categories horizontal chips
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClayFilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = s.get("progress_filter_all")
                        )
                        CosmeticCategory.entries.forEach { cat ->
                            ClayFilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = if (isThai) cat.labelTh else cat.labelEn,
                                modifier = Modifier.testTag("shop_cat_${cat.key}")
                            )
                        }
                    }
                }

                // Ownership + Rarity + Sort Chips
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShopOwnershipFilter.entries.forEach { f ->
                            val lbl = when (f) {
                                ShopOwnershipFilter.ALL -> s.get("progress_filter_all")
                                ShopOwnershipFilter.OWNED -> s.get("shop_filter_owned")
                                ShopOwnershipFilter.LOCKED -> s.get("shop_filter_locked")
                                ShopOwnershipFilter.AFFORDABLE -> s.get("shop_filter_affordable")
                            }
                            ClayFilterChip(
                                selected = ownershipFilter == f,
                                onClick = { ownershipFilter = f },
                                label = lbl
                            )
                        }
                        CosmeticRarity.entries.forEach { r ->
                            ClayFilterChip(
                                selected = selectedRarity == r,
                                onClick = { selectedRarity = if (selectedRarity == r) null else r },
                                label = if (isThai) r.labelTh else r.labelEn
                            )
                        }
                        ClayFilterChip(
                            selected = sortOption != ShopSortOption.PRICE_ASC,
                            onClick = {
                                sortOption = ShopSortOption.entries[(sortOption.ordinal + 1) % ShopSortOption.entries.size]
                            },
                            label = when (sortOption) {
                                ShopSortOption.PRICE_ASC -> s.get("shop_sort_price_asc")
                                ShopSortOption.PRICE_DESC -> s.get("shop_sort_price_desc")
                                ShopSortOption.RARITY -> s.get("shop_sort_rarity")
                                ShopSortOption.LEVEL -> s.get("shop_sort_level")
                            }
                        )
                    }
                }

                items(filtered, key = { it.itemId }) { item ->
                    val isOwned = item.itemId in state.ownedItemIds
                    val isEquipped = state.equippedBySlot[item.slot]?.itemId == item.itemId
                    val rarityColor = parseHexColorOrDefault(item.rarity.hexColor, c.secondary)
                    val accent = parseHexColorOrDefault(item.accentHex, c.primary)
                    val meetsLevel = level >= item.unlockLevel
                    val canAfford = coins >= item.priceCoins
                    val assetBadgeText = when {
                        item.productionStatus.hasVerifiedRasterAsset() -> s.get("shop_badge_hd_png")
                        !item.isMascotEquipment -> s.get("shop_badge_theme")
                        else -> s.get("shop_badge_vector")
                    }
                    val assetBadgeColor = when {
                        item.productionStatus.hasVerifiedRasterAsset() -> c.success
                        !item.isMascotEquipment -> c.secondary
                        else -> c.textSecondary
                    }

                    ClayCard(
                        onClick = { previewItem = item },
                        containerColor = c.surface,
                        borderColor = if (isEquipped) c.success else if (previewItem?.itemId == item.itemId) c.primary else c.border,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("shop_item_${item.itemId}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CosmeticThumbnailBox(item = item, accent = accent)

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (isThai) item.nameTh else item.nameEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(50), color = rarityColor.copy(alpha = 0.16f)) {
                                        Text(
                                            text = if (isThai) item.rarity.labelTh else item.rarity.labelEn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = rarityColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = assetBadgeColor.copy(alpha = 0.14f)) {
                                        Text(
                                            text = assetBadgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = assetBadgeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Lv.${item.unlockLevel}+ • ${if (isThai) item.slot.labelTh else item.slot.labelEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (meetsLevel) c.textSecondary else c.error
                                )
                            }
                            when {
                                isEquipped -> ClayStatPill(
                                    text = s.get("shop_equipped"),
                                    accentColor = c.success,
                                    containerColor = c.successContainer,
                                    icon = { Icon(Icons.Rounded.CheckCircle, null, tint = c.onSuccessContainer, modifier = Modifier.size(14.dp)) }
                                )
                                isOwned -> ClayButton(
                                    text = s.get("shop_equip_cta"),
                                    onClick = { viewModel.equipCosmetic(item) },
                                    style = ClayButtonStyle.SECONDARY,
                                    minHeight = 44.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                )
                                else -> ClayButton(
                                    text = if (item.priceCoins == 0) s.get("shop_free_cta") else "${item.priceCoins}",
                                    onClick = { confirmPurchaseItem = item },
                                    style = if (meetsLevel && canAfford) ClayButtonStyle.PRIMARY else ClayButtonStyle.OUTLINE,
                                    minHeight = 44.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (meetsLevel) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (meetsLevel && canAfford) c.onPrimary else c.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("shop_buy_${item.itemId}")
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    confirmPurchaseItem?.let { target ->
        ClayDialog(
            onDismissRequest = { confirmPurchaseItem = null },
            title = s.get("shop_confirm_title"),
            dismissButton = {
                ClayButton(
                    text = s.get("common_cancel"),
                    onClick = { confirmPurchaseItem = null },
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 46.dp
                )
            },
            confirmButton = {
                ClayButton(
                    text = s.format("shop_confirm_buy", "coins" to target.priceCoins),
                    onClick = {
                        viewModel.purchaseCosmetic(target)
                        confirmPurchaseItem = null
                    },
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 46.dp,
                    modifier = Modifier.testTag("shop_confirm_purchase_button")
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isThai) target.nameTh else target.nameEn, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                Text(if (isThai) target.descriptionTh else target.descriptionEn, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Text(s.format("shop_balance_after", "balance" to (coins - target.priceCoins)), style = MaterialTheme.typography.labelLarge, color = if (coins >= target.priceCoins) c.success else c.error)
            }
        }
    }
}

@Composable
fun InventoryAndMascotScreen(
    viewModel: GamificationAndContentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val s = appStrings()
    val c = ClayTheme.colors
    val isThai = state.settings.language == AppLanguage.THAI
    val profile = state.profile
    val coins = profile?.coins ?: 0
    val level = state.levelInfo.level

    var selectedSlot by remember { mutableStateOf<EquipmentSlot?>(null) }
    var showAllPreview by remember { mutableStateOf(false) }
    var previewUnownedTarget by remember { mutableStateOf<CosmeticItem?>(null) }
    var confirmBuyItem by remember { mutableStateOf<CosmeticItem?>(null) }

    val persistedPose = remember(profile?.activeMascotPose) {
        MascotAnimationState.entries.firstOrNull { it.name == profile?.activeMascotPose } ?: MascotAnimationState.IDLE
    }

    var savedSnapshot by remember { mutableStateOf<CharacterLoadoutSnapshot?>(null) }
    var draftEquipped by remember { mutableStateOf<Map<EquipmentSlot, CosmeticItem>>(emptyMap()) }
    var draftPose by remember { mutableStateOf(persistedPose) }
    var conflictNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile != null, state.equippedBySlot, persistedPose) {
        if (profile != null && savedSnapshot == null) {
            savedSnapshot = CharacterLoadoutSnapshot(state.equippedBySlot, persistedPose)
        }
        // Sync persisted loadout whenever DB changes, preserving any active unowned preview item on top
        val unowned = previewUnownedTarget
        draftEquipped = if (unowned != null && unowned.itemId !in state.ownedItemIds) {
            EquipmentCompatibilityService.equipWithCompatibility(state.equippedBySlot, unowned).equippedSlotsAfter
        } else {
            previewUnownedTarget = null
            state.equippedBySlot
        }
        draftPose = persistedPose
    }

    val unownedItemsInDraft = remember(draftEquipped, state.ownedItemIds) {
        draftEquipped.values.filter { it.itemId !in state.ownedItemIds }
    }

    val displayItems = remember(state.catalog, state.ownedItemIds, selectedSlot, showAllPreview) {
        val base = if (showAllPreview) {
            state.catalog.filter { it.isMascotEquipment }
        } else {
            state.catalog.filter { it.itemId in state.ownedItemIds }
        }
        base.filter { selectedSlot == null || it.slot == selectedSlot }
            .sortedWith(compareByDescending<CosmeticItem> { it.itemId in state.ownedItemIds }
                .thenByDescending { it.productionStatus.hasVerifiedRasterAsset() }
                .thenBy { it.unlockLevel }
                .thenBy { it.priceCoins })
    }

    val unlockedRanks = remember(state.levelInfo.level) {
        PlayerRank.entries.filter { state.levelInfo.level >= it.minLevel }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            ClayTopBar(
                title = s.get("wardrobe_title"),
                onBack = onBack,
                backTestTag = "wardrobe_back_button",
                backContentDescription = s.get("common_back"),
                trailingContent = {
                    ClayStatPill(
                        text = "$coins",
                        accentColor = c.warning,
                        containerColor = c.warningContainer,
                        icon = { Icon(Icons.Rounded.MonetizationOn, null, tint = c.onWarningContainer, modifier = Modifier.size(15.dp)) }
                    )
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("wardrobe_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                (conflictNote ?: state.feedbackMessage)?.let { msg ->
                    item {
                        ClayCard(containerColor = c.primaryContainer, borderColor = c.primary.copy(alpha = 0.45f)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(msg, color = c.onPrimaryContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    conflictNote = null
                                    viewModel.dismissFeedback()
                                }) {
                                    Text(s.get("common_ok"), color = c.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }

                // Mascot Customization Studio Stage
                item {
                    ClayElevatedCard(
                        borderColor = c.primary.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VocabloomAnimatedMascot(
                                animationState = draftPose,
                                equippedCosmetics = draftEquipped,
                                motionQuality = state.settings.motionQuality,
                                size = 148.dp,
                                onTap = { viewModel.playMascotGreeting() },
                                modifier = Modifier.testTag("wardrobe_mascot_stage")
                            )

                            Text(
                                text = profile?.equippedTitleId ?: "${state.playerRank.symbol} ${if (isThai) state.playerRank.titleTh else state.playerRank.titleEn}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.primary
                            )

                            if (unownedItemsInDraft.isNotEmpty()) {
                                val target = unownedItemsInDraft.first()
                                ClayCard(
                                    containerColor = c.warningContainer.copy(alpha = 0.65f),
                                    borderColor = c.warning,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = s.get("wardrobe_preview_badge"),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = c.onWarningContainer
                                            )
                                            Text(
                                                text = if (isThai) target.nameTh else target.nameEn,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = c.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        ClayButton(
                                            text = "${s.get("wardrobe_preview_buy")} (${target.priceCoins})",
                                            onClick = { confirmBuyItem = target },
                                            style = ClayButtonStyle.PRIMARY,
                                            minHeight = 40.dp,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // Row 1: Save & Restore Previous
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ClayButton(
                                    text = s.get("wardrobe_save"),
                                    onClick = {
                                        previewUnownedTarget = null
                                        val cleanOwned = draftEquipped.filterValues { it.itemId in state.ownedItemIds || it.priceCoins == 0 }
                                        draftEquipped = cleanOwned
                                        savedSnapshot = CharacterLoadoutSnapshot(cleanOwned, draftPose)
                                        viewModel.saveMascotLoadout(cleanOwned, draftPose)
                                    },
                                    style = ClayButtonStyle.PRIMARY,
                                    minHeight = 44.dp,
                                    leadingIcon = { Icon(Icons.Rounded.Save, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.weight(1f).testTag("wardrobe_save_button")
                                )
                                ClayButton(
                                    text = s.get("wardrobe_restore_previous"),
                                    onClick = {
                                        val snap = savedSnapshot
                                        if (snap != null) {
                                            previewUnownedTarget = null
                                            draftEquipped = snap.equippedBySlot
                                            draftPose = snap.activePose
                                            viewModel.restoreMascotSnapshot(snap)
                                        }
                                    },
                                    style = ClayButtonStyle.OUTLINE,
                                    minHeight = 44.dp,
                                    leadingIcon = { Icon(Icons.Rounded.History, null, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.weight(1f).testTag("wardrobe_restore_button")
                                )
                            }

                            // Row 2: Reset Default & Randomize
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ClayButton(
                                    text = s.get("wardrobe_reset"),
                                    onClick = {
                                        previewUnownedTarget = null
                                        viewModel.resetLoadout()
                                    },
                                    style = ClayButtonStyle.OUTLINE,
                                    minHeight = 44.dp,
                                    leadingIcon = { Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                                ClayButton(
                                    text = s.get("wardrobe_randomize"),
                                    onClick = {
                                        previewUnownedTarget = null
                                        viewModel.randomizeLoadout()
                                    },
                                    style = ClayButtonStyle.SECONDARY,
                                    minHeight = 44.dp,
                                    leadingIcon = { Icon(Icons.Rounded.Shuffle, null, tint = c.onSecondary, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // All 19 Mascot Animation States & Poses
                item {
                    ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.get("wardrobe_poses_title"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MascotAnimationState.entries.forEach { pose ->
                                    ClayFilterChip(
                                        selected = draftPose == pose,
                                        onClick = {
                                            draftPose = pose
                                            viewModel.setMascotPose(pose.name)
                                        },
                                        label = pose.name,
                                        modifier = Modifier.testTag("mascot_pose_${pose.name}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Unlocked Player Rank Titles
                item {
                    ClayCard(containerColor = c.surface, contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.get("wardrobe_titles_section"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                unlockedRanks.forEach { rank ->
                                    val tLabel = "${rank.symbol} ${if (isThai) rank.titleTh else rank.titleEn}"
                                    ClayFilterChip(
                                        selected = profile?.equippedTitleId == tLabel,
                                        onClick = { viewModel.equipTitle(tLabel) },
                                        label = tLabel
                                    )
                                }
                            }
                        }
                    }
                }

                // Owned vs All Preview Mode Toggle + Slot Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayFilterChip(
                                selected = !showAllPreview,
                                onClick = { showAllPreview = false },
                                label = s.get("wardrobe_filter_owned_only"),
                                modifier = Modifier.testTag("wardrobe_filter_owned_only")
                            )
                            ClayFilterChip(
                                selected = showAllPreview,
                                onClick = { showAllPreview = true },
                                label = s.get("wardrobe_filter_preview_all"),
                                modifier = Modifier.testTag("wardrobe_filter_preview_all")
                            )
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayFilterChip(selected = selectedSlot == null, onClick = { selectedSlot = null }, label = s.get("progress_filter_all"))
                            EquipmentSlot.entries.forEach { slot ->
                                ClayFilterChip(
                                    selected = selectedSlot == slot,
                                    onClick = { selectedSlot = if (selectedSlot == slot) null else slot },
                                    label = if (isThai) slot.labelTh else slot.labelEn,
                                    modifier = Modifier.testTag("wardrobe_slot_${slot.name}")
                                )
                            }
                        }
                    }
                }

                items(displayItems, key = { it.itemId }) { item ->
                    val isOwned = item.itemId in state.ownedItemIds
                    val isEquippedPersisted = state.equippedBySlot[item.slot]?.itemId == item.itemId
                    val isDraftSelected = draftEquipped[item.slot]?.itemId == item.itemId
                    val accent = parseHexColorOrDefault(item.accentHex, c.primary)

                    ClayCard(
                        containerColor = c.surface,
                        borderColor = when {
                            isDraftSelected && !isOwned -> c.warning
                            isEquippedPersisted -> c.success
                            else -> c.border
                        },
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CosmeticThumbnailBox(item = item, accent = accent)

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isThai) item.nameTh else item.nameEn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (isThai) item.slot.labelTh else item.slot.labelEn} • ${if (isThai) item.rarity.labelTh else item.rarity.labelEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                                if (!isOwned) {
                                    Text(
                                        text = "${item.priceCoins} • Lv.${item.unlockLevel}+",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (level >= item.unlockLevel && coins >= item.priceCoins) c.primary else c.error
                                    )
                                }
                            }

                            when {
                                isOwned && isEquippedPersisted -> ClayButton(
                                    text = s.get("wardrobe_unequip"),
                                    onClick = {
                                        previewUnownedTarget = null
                                        draftEquipped = draftEquipped - item.slot
                                        viewModel.unequipSlot(item.slot)
                                    },
                                    style = ClayButtonStyle.OUTLINE,
                                    minHeight = 42.dp
                                )
                                isOwned -> ClayButton(
                                    text = s.get("shop_equip_cta"),
                                    onClick = {
                                        previewUnownedTarget = null
                                        val res = EquipmentCompatibilityService.equipWithCompatibility(draftEquipped, item)
                                        draftEquipped = res.equippedSlotsAfter
                                        conflictNote = if (isThai) res.messageTh else res.messageEn
                                        viewModel.equipCosmetic(item)
                                    },
                                    style = ClayButtonStyle.PRIMARY,
                                    minHeight = 42.dp
                                )
                                else -> ClayButton(
                                    text = s.get("wardrobe_preview_cta"),
                                    onClick = {
                                        previewUnownedTarget = item
                                        val res = EquipmentCompatibilityService.equipWithCompatibility(draftEquipped, item)
                                        draftEquipped = res.equippedSlotsAfter
                                        conflictNote = if (isThai) res.messageTh else res.messageEn
                                    },
                                    style = if (isDraftSelected) ClayButtonStyle.SECONDARY else ClayButtonStyle.OUTLINE,
                                    minHeight = 42.dp,
                                    leadingIcon = { Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    confirmBuyItem?.let { target ->
        ClayDialog(
            onDismissRequest = { confirmBuyItem = null },
            title = s.get("shop_confirm_title"),
            dismissButton = {
                ClayButton(
                    text = s.get("common_cancel"),
                    onClick = { confirmBuyItem = null },
                    style = ClayButtonStyle.OUTLINE,
                    minHeight = 46.dp
                )
            },
            confirmButton = {
                ClayButton(
                    text = s.format("shop_confirm_buy", "coins" to target.priceCoins),
                    onClick = {
                        previewUnownedTarget = null
                        viewModel.purchaseCosmetic(target, autoEquip = true)
                        confirmBuyItem = null
                    },
                    style = ClayButtonStyle.PRIMARY,
                    minHeight = 46.dp
                )
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (isThai) target.nameTh else target.nameEn, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.textPrimary)
                Text(if (isThai) target.descriptionTh else target.descriptionEn, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                Text(s.format("shop_balance_after", "balance" to (coins - target.priceCoins)), style = MaterialTheme.typography.labelLarge, color = if (coins >= target.priceCoins) c.success else c.error)
            }
        }
    }
}
