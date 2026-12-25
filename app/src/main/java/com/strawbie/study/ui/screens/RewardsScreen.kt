package com.strawbie.study.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.R
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.MilestoneBadgeEntity
import com.strawbie.study.data.db.ShopItemEntity
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.data.repository.DAILY_STRAWBERRY_CAP
import com.strawbie.study.data.repository.StreakSummary
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.theme.HoneyGold
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.MatchaSage
import com.strawbie.study.ui.theme.StrawberryBlush

@Composable
fun RewardsScreen(
    userPrefs: UserPrefs,
    todayEconomy: DailyEconomyEntity?,
    streak: StreakSummary,
    shopItems: List<ShopItemEntity>,
    badges: List<MilestoneBadgeEntity>,
    onPurchaseItem: (ShopItemEntity) -> Unit,
    onToggleEquip: (ShopItemEntity) -> Unit,
    onOpenRoomInspector: () -> Unit,
    onOpenMilestoneCard: (MilestoneBadgeEntity) -> Unit,
    onSelectScene: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    var mainTab by remember { mutableStateOf("SHOP") } // SHOP or INVENTORY
    var categoryFilter by remember { mutableStateOf("FEATURED") }

    val earnedToday = todayEconomy?.strawberriesEarned ?: 0
    val placedCount = shopItems.count { it.isOwned && it.isEquipped && (it.category == "DESK" || it.category == "CHARM") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Strawberry Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Rewards & Your Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                )
                Text(
                    text = "Daily cap: $earnedToday / $DAILY_STRAWBERRY_CAP Strawberries earned",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = StrawberryBlush,
            ) {
                Text(
                    text = "🍓 ${userPrefs.strawberryBalance}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        // Top Interactive Studio Preview Banner (Tap -> Landscape Room Inspector!)
        Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, c.borderGlass),
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onOpenRoomInspector),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val useNight = userPrefs.isChillMode || userPrefs.activeRoomTheme == "MIDNIGHT"
                Image(
                    painter = painterResource(
                        if (useNight) R.drawable.room_chill_landscape else R.drawable.room_study_landscape
                    ),
                    contentDescription = "Your Studio Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to Color(0x40000000),
                                1f to Color(0xBB141724),
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xAA000000),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Fullscreen,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Inspect Landscape", color = Color.White, fontSize = 11.sp)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Text(
                        text = "Hardware Studio · ${userPrefs.activeRoomTheme.lowercase().replaceFirstChar { it.uppercase() }}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Text(
                        text = "$placedCount items placed · Tap any item inside to inspect",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                    )
                }
            }
        }

        // Studio Artwork Switcher (All 6 custom uploaded scenes!)
        GlassCard(
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Your Studio Art (Tap to switch)",
                style = MaterialTheme.typography.titleSmall,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(8.dp))
            com.strawbie.study.ui.components.SceneThumbnailStrip(
                selectedSceneId = userPrefs.selectedSceneId,
                onSelectScene = { onSelectScene(it.id) },
            )
        }

        // Streak Tracker Card
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "🔥 ${streak.currentStreak} Day Streak",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                    )
                    Text(
                        text = "Best: ${streak.bestStreak}d · Next milestone: Day ${streak.nextMilestoneDays}",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (streak.qualifiedToday) MatchaSage.copy(alpha = 0.25f) else c.accentMuted,
                ) {
                    Text(
                        text = if (streak.qualifiedToday) "Today Done ✓" else "1 task or focus",
                        color = if (streak.qualifiedToday) MatchaSage else c.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 7-day weekly activity dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                streak.weekActivity.forEach { day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = when {
                                day.qualified -> StrawberryBlush
                                day.isToday -> c.accentMuted
                                else -> c.chipFill
                            },
                            border = BorderStroke(
                                if (day.isToday) 1.5.dp else 1.dp,
                                if (day.isToday) StrawberryBlush else c.borderGlass,
                            ),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (day.qualified) "🍓" else "·",
                                    fontSize = if (day.qualified) 14.sp else 18.sp,
                                    color = c.textSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = day.label,
                            fontSize = 11.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (day.isToday) c.textPrimary else c.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (streak.currentStreak.toFloat() / streak.nextMilestoneDays.toFloat()).coerceIn(0f, 1f) },
                color = StrawberryBlush,
                trackColor = c.borderGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "+1 task · +1 focus timer · +1 daily streak (up to $DAILY_STRAWBERRY_CAP 🍓/day)",
                fontSize = 11.sp,
                color = c.textSecondary,
            )
        }

        // Main toggle: Shop | Inventory
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf("SHOP" to "Shop", "INVENTORY" to "Inventory & Badges").forEach { (key, label) ->
                val active = mainTab == key
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) StrawberryBlush else c.surfaceGlass,
                    border = BorderStroke(1.dp, if (active) StrawberryBlush else c.borderGlass),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { mainTab = key },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
                        Text(
                            text = label,
                            color = if (active) Color.White else c.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }

        if (mainTab == "SHOP") {
            // Category filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "FEATURED" to "✨ Featured",
                    "DESK" to "🪴 Desk Items",
                    "CHARM" to "🎫 Charms",
                    "SONG" to "🎧 Songs",
                    "ROOM" to "🌙 Rooms",
                ).forEach { (key, label) ->
                    val selected = categoryFilter == key
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) c.accentMuted else c.chipFill,
                        border = BorderStroke(1.dp, if (selected) StrawberryBlush else c.borderGlass),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { categoryFilter = key },
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = c.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            val filtered = when (categoryFilter) {
                "FEATURED" -> shopItems.filter { it.isFeatured }
                else -> shopItems.filter { it.category == categoryFilter }
            }

            filtered.forEach { item ->
                ShopItemRow(
                    item = item,
                    canAfford = userPrefs.strawberryBalance >= item.costStrawberries,
                    onBuy = { onPurchaseItem(item) },
                    onToggleEquip = { onToggleEquip(item) },
                )
            }
        } else {
            // Permanent Milestone Badges section
            Text(
                text = "Milestone Badges",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            badges.forEach { badge ->
                val unlocked = badge.unlockedAt != null
                GlassCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onOpenMilestoneCard(badge) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (unlocked) HoneyGold.copy(alpha = 0.28f) else c.chipFill,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(badge.iconEmoji, fontSize = 22.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = c.textPrimary,
                            )
                            Text(
                                text = "${badge.subtitle} · +${badge.bonusStrawberries} 🍓 bonus",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary,
                            )
                        }
                        Text(
                            text = if (unlocked) "View Card" else "${badge.milestoneDays}d",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (unlocked) StrawberryBlush else c.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Owned Items & Themes",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            shopItems.filter { it.isOwned }.forEach { item ->
                ShopItemRow(
                    item = item,
                    canAfford = true,
                    onBuy = {},
                    onToggleEquip = { onToggleEquip(item) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ShopItemRow(
    item: ShopItemEntity,
    canAfford: Boolean,
    onBuy: () -> Unit,
    onToggleEquip: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    GlassCard(
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = c.accentMuted,
                modifier = Modifier.size(50.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(item.iconEmoji, fontSize = 24.sp)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = c.chipFill,
                    ) {
                        Text(
                            text = item.rarity,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }

            if (!item.isOwned) {
                Button(
                    onClick = onBuy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) StrawberryBlush else c.chipFill,
                        contentColor = if (canAfford) Color.White else c.textSecondary,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "🍓 ${item.costStrawberries}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else if (item.category == "SONG") {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MatchaSage.copy(alpha = 0.25f),
                ) {
                    Text(
                        text = "In Radio",
                        fontSize = 11.sp,
                        color = MatchaSage,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onToggleEquip,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item.isEquipped) StrawberryBlush else c.borderGlass,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = when {
                            item.category == "ROOM" && item.isEquipped -> "Active"
                            item.category == "ROOM" -> "Apply"
                            item.isEquipped -> "Placed"
                            else -> "Place"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isEquipped) StrawberryBlush else c.textPrimary,
                    )
                }
            }
        }
    }
}
