package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.MissionItem
import com.example.ui.YjFitSnapshot
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.MetricTag
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThreeDCard
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.YjPrimaryButton
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PureWhite

@Composable
fun ArenaScreen(
    snapshot: YjFitSnapshot,
    onClaimMission: (MissionItem) -> Unit,
    onToggleLeaderboardOptIn: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = snapshot.preferences
    val level = snapshot.levelProgress
    val yjColors = LocalYjColors.current
    val animatedLevelProgress by animateFloatAsState(
        targetValue = level.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "challenges_level_progress"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(yjColors.mainBackground, yjColors.mainBackgroundBottom)
                )
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Level & XP Progress Card
        item(key = "arena_level_card") {
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.yj_fit_logo),
                        contentDescription = "YJ Fit Game level emblem",
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .border(2.dp, yjColors.buttonOrange, CircleShape),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        PrimaryTextPill(text = "LEVEL ${level.level} • ${level.title.uppercase()}")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${"%,d".format(level.totalXp)} Total XP",
                            style = MonoMetricMedium,
                            color = yjColors.primaryBlueText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { animatedLevelProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = yjColors.buttonOrange,
                            trackColor = yjColors.deepTrack
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${level.xpIntoLevel} / ${level.xpNeededForNextLevel} XP to Level ${level.level + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = yjColors.secondaryBlueText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(yjColors.lightBluePlate)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Whatshot,
                            contentDescription = "Current streak",
                            modifier = Modifier.size(18.dp),
                            tint = yjColors.buttonOrange
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Current Streak: ${prefs.currentStreakDays} days",
                            style = MaterialTheme.typography.labelLarge,
                            color = yjColors.primaryBlueText
                        )
                    }
                    Text(
                        text = "Best: ${prefs.longestStreakDays} days",
                        style = MonoMetricSmall,
                        color = EmeraldMain
                    )
                }
            }
        }

        // 2. Daily Challenges
        item(key = "daily_missions_header") {
            SectionHeader(
                title = "Daily Challenges",
                subtitle = "Reset at midnight • Earned strictly from real activity"
            )
        }
        items(snapshot.missions.filter { !it.isWeekly }, key = { it.id }) { mission ->
            MissionCard(mission = mission, onClaim = { onClaimMission(mission) })
        }

        // 3. Weekly Challenges
        item(key = "weekly_challenges_header") {
            SectionHeader(
                title = "Weekly Challenges",
                subtitle = "Bigger XP rewards for multi-day consistency"
            )
        }
        items(snapshot.missions.filter { it.isWeekly }, key = { it.id }) { mission ->
            MissionCard(mission = mission, onClaim = { onClaimMission(mission) })
        }

        // 4. Achievement Badges
        item(key = "arena_badges_header") {
            val unlocked = snapshot.badges.count { it.unlocked }
            SectionHeader(
                title = "Achievement Badges",
                subtitle = "$unlocked of ${snapshot.badges.size} unlocked"
            )
        }
        items(snapshot.badges.chunked(2), key = { pair -> pair.joinToString("-") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { badge ->
                    ThreeDCard(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThreeDIconBadge(
                                icon = if (badge.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = badge.title,
                                style = if (badge.unlocked) Icon3DStyle.GOLD else Icon3DStyle.BLUE,
                                size = 38.dp,
                                iconSize = 19.dp
                            )
                            MetricTag(
                                label = if (badge.unlocked) "Unlocked" else "Locked",
                                highlighted = badge.unlocked
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = badge.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = badge.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = badge.progressHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badge.unlocked) EmeraldMain else yjColors.secondaryBlueText
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // 5. Fitness Milestones
        item(key = "milestones_header") {
            SectionHeader(
                title = "Fitness Milestones",
                subtitle = "Cumulative lifetime progress across recorded history"
            )
        }
        item(key = "milestones_card") {
            ThreeDCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    snapshot.milestones.forEach { ms ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ThreeDIconBadge(
                                        icon = Icons.Filled.Flag,
                                        contentDescription = ms.title,
                                        style = Icon3DStyle.GREEN,
                                        size = 32.dp,
                                        iconSize = 17.dp,
                                        isCircular = true
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = ms.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = yjColors.primaryBlueText
                                    )
                                }
                                Text(
                                    text = "${ms.currentLabel} / ${ms.targetLabel}",
                                    style = MonoMetricSmall,
                                    color = yjColors.secondaryBlueText
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { ms.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = EmeraldMain,
                                trackColor = yjColors.deepTrack
                            )
                        }
                    }
                }
            }
        }

        // 6. Reward History
        item(key = "reward_history_header") {
            SectionHeader(
                title = "Reward History",
                subtitle = "Verified XP rewards claimed from completed goals"
            )
        }
        if (snapshot.rewardHistory.isEmpty()) {
            item(key = "reward_history_empty") {
                EmptyStateCard(
                    icon = Icons.Filled.History,
                    title = "No Rewards Claimed Yet",
                    message = "Complete daily challenges, workouts, or streaks to earn and record real XP rewards."
                )
            }
        } else {
            items(snapshot.rewardHistory.take(12), key = { it.key }) { item ->
                ThreeDCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            ThreeDIconBadge(
                                icon = Icons.Filled.EmojiEvents,
                                contentDescription = item.title,
                                style = Icon3DStyle.ORANGE,
                                size = 34.dp,
                                iconSize = 18.dp,
                                isCircular = true
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yjColors.primaryBlueText
                                )
                                Text(
                                    text = DateUtils.formatDateTime(item.claimedAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = yjColors.secondaryBlueText
                                )
                            }
                        }
                        MetricTag(label = "+${item.xpAwarded} XP", highlighted = true)
                    }
                }
            }
        }

        // 7. Opt-In Progress Leaderboard / Division Standings
        item(key = "leaderboard_section") {
            SectionHeader(
                title = "Progress Leaderboard",
                subtitle = "Optional participation • Privacy controlled"
            )
            Spacer(modifier = Modifier.height(6.dp))
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Participate in Weekly Standings",
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Text(
                            text = "Track your weekly step tier privately on-device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = prefs.leaderboardOptIn,
                        onCheckedChange = onToggleLeaderboardOptIn,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = yjColors.buttonOrange,
                            uncheckedThumbColor = yjColors.primaryBlueText,
                            uncheckedTrackColor = yjColors.deepTrack
                        ),
                        modifier = Modifier.testTag("arena_leaderboard_toggle")
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (!prefs.leaderboardOptIn) {
                EmptyStateCard(
                    icon = Icons.Filled.Leaderboard,
                    title = "Leaderboard Participation Paused",
                    message = "You are opted out. Toggle participation on to view your weekly division tier.",
                    actionLabel = "Opt In Now",
                    testTag = "arena_opt_in_button",
                    onAction = { onToggleLeaderboardOptIn(true) }
                )
            } else {
                ThreeDCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PrimaryTextPill(text = "${prefs.displayName}'s Weekly Tier")
                        Text(
                            text = "${"%,d".format(snapshot.weeklyStepsTotal)} steps / 7d",
                            style = MonoMetricSmall,
                            color = yjColors.secondaryBlueText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        snapshot.divisionStandings.forEach { standing ->
                            val isCurrent = standing.isCurrentUserTier
                            val bg = if (isCurrent) yjColors.emeraldSoftTint else yjColors.lightBluePlate
                            val primaryFg = if (isCurrent) EmeraldMain else yjColors.primaryBlueText
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .border(
                                        1.5.dp,
                                        if (isCurrent) EmeraldMain else yjColors.cardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "#${standing.rank}",
                                        style = MonoMetricSmall,
                                        color = primaryFg
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = standing.divisionName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                        color = primaryFg
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${"%,d".format(standing.minWeeklySteps)}+",
                                        style = MonoMetricSmall,
                                        color = yjColors.secondaryBlueText
                                    )
                                    if (isCurrent) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        MetricTag(label = "You", highlighted = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MissionCard(
    mission: MissionItem,
    onClaim: () -> Unit
) {
    val yjColors = LocalYjColors.current
    ThreeDCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mission.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = yjColors.primaryBlueText
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    MetricTag(label = "+${mission.xpReward} XP")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = mission.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            when {
                mission.isClaimed -> {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Challenge claimed",
                        tint = EmeraldMain
                    )
                }
                mission.isCompleted -> {
                    YjPrimaryButton(
                        onClick = onClaim,
                        modifier = Modifier.testTag("arena_claim_${mission.id}")
                    ) {
                        Text("Claim")
                    }
                }
                else -> {
                    Text(
                        text = mission.progressText,
                        style = MonoMetricSmall,
                        color = yjColors.secondaryBlueText
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { mission.progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = yjColors.buttonOrange,
            trackColor = yjColors.deepTrack
        )
    }
}
