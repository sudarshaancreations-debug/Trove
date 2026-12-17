package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CompanionStreakState
import com.example.data.model.CompanionWorldPreset
import com.example.data.model.LeaderboardEntry
import com.example.data.model.WeeklyImprovementProof
import com.example.ui.theme.adaptive.DeepPlum
import com.example.ui.theme.adaptive.ElectricLemon
import com.example.ui.theme.adaptive.ElectricLemonSoft
import com.example.ui.theme.adaptive.HeatherSoft
import com.example.ui.theme.adaptive.MutedPlum
import com.example.ui.theme.adaptive.PorcelainCard
import com.example.ui.theme.adaptive.PorcelainSurface
import com.example.ui.theme.adaptive.RoyalAmethyst
import com.example.ui.theme.adaptive.SageSoft
import com.example.ui.theme.adaptive.SageSuccess
import com.example.ui.theme.adaptive.SandBorder

@Composable
fun CompanionWorldHeroCard(
    streak: CompanionStreakState,
    proof: WeeklyImprovementProof,
    leaderboardRank: Int,
    onSelectPreset: (CompanionWorldPreset) -> Unit,
    onDailyCheckIn: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenWeeklyProof: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pulseKey by remember { mutableIntStateOf(0) }
    var customQuip by remember { mutableStateOf<String?>(null) }
    val dayLetters = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val todayIdx = remember { CompanionStreakState.currentDayOfWeekIndex() }

    Surface(
        color = PorcelainSurface,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, SandBorder),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("companion_world_hero_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Interactive 3D Virtual World Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            ) {
                CompanionWorldCanvas(
                    preset = streak.preset,
                    evolutionStage = proof.evolutionStage,
                    celebrationPulseKey = pulseKey,
                    onCompanionTap = {
                        customQuip = when (streak.preset) {
                            CompanionWorldPreset.MOCHI ->
                                "Mochi cheered! Drag to orbit my nebula or rank a new spot."
                            CompanionWorldPreset.YUZU ->
                                "Yuzu sparkled! Your Safe-to-Spend discipline is trending up."
                            CompanionWorldPreset.KAYA ->
                                "Kaya waves from the skyline! Keep that ${streak.currentStreakDays}-day streak glowing."
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left floating Streak Flame pill
                Surface(
                    color = Color(0xCC1E122B),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, ElectricLemon.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Active daily streak",
                            tint = ElectricLemon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${streak.currentStreakDays}d streak",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Top-right floating Rank + Stage pill (opens leaderboard)
                Surface(
                    color = Color(0xCC1E122B),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenLeaderboard)
                        .testTag("hero_rank_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Weekly rank",
                            tint = ElectricLemon,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "#$leaderboardRank · ${proof.evolutionStage.levelLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Bottom-left World Switcher Chips (Mochi / Yuzu / Kaya)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    CompanionWorldPreset.entries.forEach { preset ->
                        val selected = preset == streak.preset
                        Surface(
                            color = if (selected) ElectricLemon else Color(0x991E122B),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricLemon else Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    customQuip = null
                                    onSelectPreset(preset)
                                }
                                .testTag("world_preset_${preset.key.lowercase()}")
                        ) {
                            Text(
                                text = preset.companionName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color(0xFF1E122B) else Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Bottom-right subtle spatial hint
                Text(
                    text = "Drag to orbit · Tap",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            // Companion Dialogue, XP Bar, 7-Day Streak Strip & Action Pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${streak.preset.companionName} · ${proof.evolutionStage.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = customQuip ?: proof.companionHeadline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = SageSoft,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = SageSuccess,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "+${proof.weekOverWeekDeltaPct}% WoW",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // XP Evolution Progress Bar + 7-Day Streak Dots
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${proof.totalXp} XP · ${streak.preset.worldTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalAmethyst,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (proof.nextStageXpRemaining > 0) {
                                "${proof.nextStageXpRemaining} XP to next form"
                            } else {
                                "Max evolution unlocked"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum
                        )
                    }
                    LinearProgressIndicator(
                        progress = { proof.stageProgressFraction },
                        color = RoyalAmethyst,
                        trackColor = HeatherSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // 7-day consistency strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dayLetters.forEachIndexed { index, letter ->
                        val active = (streak.weeklyActiveDaysMask and (1 shl index)) != 0
                        val isToday = index == todayIdx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            active -> RoyalAmethyst
                                            isToday -> ElectricLemonSoft
                                            else -> PorcelainCard
                                        }
                                    )
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        active -> Color.White
                                        else -> DeepPlum
                                    },
                                    fontWeight = if (isToday || active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Primary Action Trio: Daily Check-In, Leaderboard, Weekly Proof
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            pulseKey += 1
                            onDailyCheckIn()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (streak.checkedInToday) SageSoft else ElectricLemon,
                            contentColor = if (streak.checkedInToday) SageSuccess else Color(0xFF1E122B)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("companion_checkin_button")
                    ) {
                        Icon(
                            imageVector = if (streak.checkedInToday) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (streak.checkedInToday) "Checked In" else "Check In +25",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenLeaderboard,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("companion_leaderboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = RoyalAmethyst,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Ranks",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepPlum,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenWeeklyProof,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("companion_weekly_proof_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = RoyalAmethyst,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Proof",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepPlum,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompanionStreakCompactPill(
    streak: CompanionStreakState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = HeatherSoft,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, RoyalAmethyst.copy(alpha = 0.22f)),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("taste_companion_streak_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            CompanionMiniOrbAvatar(
                preset = streak.preset,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(5.dp))
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Streak days",
                tint = RoyalAmethyst,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = "${streak.currentStreakDays}d",
                style = MaterialTheme.typography.labelSmall,
                color = DeepPlum,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun WeeklyLeaderboardDialog(
    entries: List<LeaderboardEntry>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var friendsOnly by remember { mutableStateOf(false) }
    val filtered = remember(entries, friendsOnly) {
        if (friendsOnly) entries.filter { it.isFriend || it.isCurrentUser } else entries
    }
    val topThree = filtered.take(3)
    val myRankIndex = filtered.indexOfFirst { it.isCurrentUser }.let { if (it >= 0) it + 1 else 1 }
    val selfEntry = filtered.firstOrNull { it.isCurrentUser }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = PorcelainSurface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, SandBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .testTag("weekly_leaderboard_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Weekly Club Leaderboard",
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bangalore & Hyderabad · Streaks + Ranks + XP",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("leaderboard_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close leaderboard",
                            tint = DeepPlum
                        )
                    }
                }

                // Scope toggle pills (City vs Friends)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "All City", true to "Friends").forEach { (isFriendsTab, label) ->
                        val active = friendsOnly == isFriendsTab
                        Surface(
                            color = if (active) RoyalAmethyst else PorcelainCard,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) RoyalAmethyst else SandBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { friendsOnly = isFriendsTab }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else DeepPlum,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Top 3 Podium
                if (topThree.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF211333),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val podiumOrder = listOfNotNull(
                                topThree.getOrNull(1)?.let { 2 to it },
                                topThree.getOrNull(0)?.let { 1 to it },
                                topThree.getOrNull(2)?.let { 3 to it }
                            )
                            podiumOrder.forEach { (rank, entry) ->
                                val avatarSize = if (rank == 1) 52.dp else 42.dp
                                val pedestalHeight = when (rank) {
                                    1 -> 58.dp
                                    2 -> 44.dp
                                    else -> 34.dp
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CompanionMiniOrbAvatar(
                                        preset = entry.preset,
                                        modifier = Modifier.size(avatarSize)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = entry.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.xp} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricLemon
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth(0.76f)
                                            .height(pedestalHeight)
                                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                            .background(
                                                when (rank) {
                                                    1 -> ElectricLemon
                                                    2 -> Color(0xFF8C62C8)
                                                    else -> Color(0xFF53347A)
                                                }
                                            )
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (rank == 1) Color(0xFF1E122B) else Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Full ranked list
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(filtered, key = { _, item -> item.id }) { idx, item ->
                        val rank = idx + 1
                        Surface(
                            color = if (item.isCurrentUser) ElectricLemonSoft else PorcelainCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (item.isCurrentUser) 1.5.dp else 1.dp,
                                color = if (item.isCurrentUser) RoyalAmethyst else SandBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (rank <= 3) RoyalAmethyst else MutedPlum,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(32.dp)
                                )
                                CompanionMiniOrbAvatar(
                                    preset = item.preset,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (item.isCurrentUser) "${item.displayName} (You)" else item.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DeepPlum,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${item.handle} · ${item.city} · ${item.spotsRanked} spots",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedPlum,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${item.xp} XP",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DeepPlum,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${item.streakDays}d streak",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalAmethyst
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val shareMsg = buildString {
                            append("I'm ranked #$myRankIndex on Saveyo's Weekly Club Leaderboard")
                            if (selfEntry != null) {
                                append(" with ${selfEntry.xp} XP and a ${selfEntry.streakDays}-day streak!")
                            } else {
                                append("!")
                            }
                        }
                        sharePlainText(context, shareMsg, "Share Leaderboard Rank")
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalAmethyst,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("leaderboard_share_rank_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Share My #$myRankIndex Rank",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyProofAndShareDialog(
    displayName: String,
    streak: CompanionStreakState,
    proof: WeeklyImprovementProof,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var copiedFeedback by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = PorcelainSurface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, SandBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("weekly_proof_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Week-by-Week Proof",
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ready to share on Instagram Stories & WhatsApp",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("weekly_proof_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close weekly proof",
                            tint = DeepPlum
                        )
                    }
                }

                // Luxury Dark Shareable Progress Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1A0F28),
                                    Color(0xFF331B52),
                                    Color(0xFF211333)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CompanionMiniOrbAvatar(
                                    preset = streak.preset,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = displayName.ifBlank { "Explorer" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${streak.preset.companionName} · ${proof.evolutionStage.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                            Surface(
                                color = ElectricLemon,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = Color(0xFF1E122B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "+${proof.weekOverWeekDeltaPct}% WoW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1E122B),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // 4-Week Ascending Mastery Proof Bars
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = proof.weekRangeLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "Mastery ${proof.masteryScore}/100",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ElectricLemon,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    proof.trendPoints.forEachIndexed { idx, point ->
                                        val isCurrent = idx == proof.trendPoints.lastIndex
                                        val barHeight = (point.score * 0.56f).coerceIn(22f, 58f).dp
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom
                                        ) {
                                            Text(
                                                text = "${point.score}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCurrent) ElectricLemon else Color.White.copy(alpha = 0.72f),
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .width(34.dp)
                                                    .height(barHeight)
                                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                    .background(
                                                        if (isCurrent) ElectricLemon else Color(0xFF9F6EFF).copy(alpha = 0.75f)
                                                    )
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = point.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3 Proof Metrics
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            proof.metrics.forEach { metric ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = metric.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                        Text(
                                            text = metric.currentValue,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = metric.deltaLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricLemon,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Share & Copy Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Saveyo Weekly Proof", proof.shareSummaryText))
                            copiedFeedback = true
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SandBorder),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("weekly_proof_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = RoyalAmethyst,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (copiedFeedback) "Copied!" else "Copy",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepPlum,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            sharePlainText(context, proof.shareSummaryText, "Share Weekly Proof")
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricLemon,
                            contentColor = Color(0xFF1E122B)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("weekly_proof_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Share Story Card",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun sharePlainText(context: Context, message: String, chooserTitle: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, message)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, chooserTitle)
    runCatching { context.startActivity(shareIntent) }
}
