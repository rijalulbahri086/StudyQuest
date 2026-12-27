package com.studyquest.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.model.HeroProfile
import com.studyquest.app.ui.theme.RpgCyan
import com.studyquest.app.ui.theme.RpgEmerald
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgSurfaceVariant
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary

@Composable
fun HeroHeaderCard(hero: HeroProfile, completedModulesCount: Int) {
    val animatedProgress by animateFloatAsState(targetValue = hero.xpProgress, label = "xpProgress")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = RpgSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF2A1B54), RpgSurface)))
                .padding(18.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(RpgPurple.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "Hero Emblem",
                            tint = RpgGold,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hero.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RpgTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${hero.heroTitle} • ${hero.major}",
                            style = MaterialTheme.typography.bodySmall,
                            color = RpgGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = RpgPurple) {
                        Text(
                            text = "Lv.${hero.level}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("XP Progres", style = MaterialTheme.typography.labelMedium, color = RpgTextSecondary)
                    Text(
                        text = "${hero.currentLevelXp} / ${hero.xpToNextLevel} XP",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = RpgGold
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = RpgGold,
                    trackColor = RpgSurfaceVariant
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStatChip(Icons.Default.LocalFireDepartment, Color(0xFFFF7043), "${hero.streakDays} Hari Streak")
                    MiniStatChip(Icons.Default.MonetizationOn, RpgGold, "${hero.gold} Gold")
                    MiniStatChip(Icons.Default.CheckCircle, RpgEmerald, "$completedModulesCount Modul")
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(icon: ImageVector, tint: Color, label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = RpgSurfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = RpgTextPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun NarratorControlBar(
    enabled: Boolean,
    rate: Float,
    onToggleEnabled: () -> Unit,
    onSelectRate: (Float) -> Unit,
    onReplay: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = RpgSurface,
        border = BorderStroke(1.dp, if (enabled) RpgCyan.copy(alpha = 0.5f) else RpgSurfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleEnabled, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (enabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle Narator",
                        tint = if (enabled) RpgCyan else RpgTextSecondary
                    )
                }
                Text(
                    text = if (enabled) "Narator ON" else "Narator OFF",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) RpgCyan else RpgTextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0.85f to "0.85x", 1.0f to "1x", 1.2f to "1.2x").forEach { (r, label) ->
                    FilterChip(
                        selected = kotlin.math.abs(rate - r) < 0.05f,
                        onClick = { onSelectRate(r) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
                IconButton(onClick = onReplay, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Replay, contentDescription = "Bacakan Ulang", tint = RpgGold, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun RpgHealthBar(
    label: String,
    currentHp: Int,
    maxHp: Int,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val ratio = (currentHp.toFloat() / maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animated by animateFloatAsState(targetValue = ratio, label = "hpBar")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RpgTextPrimary)
            Text("$currentHp / $maxHp HP", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = barColor)
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = barColor,
            trackColor = RpgSurfaceVariant
        )
    }
}
