package com.example.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Carpenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

private fun craftSkillIcon(skill: CraftSkillId): ImageVector = when (skill) {
    CraftSkillId.ALCHEMY -> Icons.Default.Science
    CraftSkillId.CARPENTRY -> Icons.Default.Carpenter
    CraftSkillId.MINING -> Icons.Default.Hardware
    CraftSkillId.SMITHING -> Icons.Default.Build
    CraftSkillId.STONE_CRAFT -> Icons.Default.Diamond
    CraftSkillId.FISHING -> Icons.Default.Phishing
    CraftSkillId.COOKING -> Icons.Default.Restaurant
    CraftSkillId.FARMING -> Icons.Default.Eco
}

@Composable
internal fun OrnateCraftsPanel(
    craftSkills: Map<CraftSkillId, CraftSkillProgress>,
    onOpenAlchemy: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedSkill by remember { mutableStateOf<CraftSkillId?>(CraftSkillId.ALCHEMY) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF52A1E15), Color(0xF51B130E), Color(0xF5241912))
                )
            )
            .border(2.dp, BronzeBorderBright, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3A2818))
                            .border(1.4.dp, SunGoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = "الحرفة",
                            tint = SunGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "مهارات الحرفة",
                            color = SunGoldBright,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val totalLv = CraftSkillId.entries.sumOf { craftSkills[it]?.level ?: 1 }
                        Text(
                            text = "مجموع مستويات الحرفة: $totalLv • ${CraftSkillId.entries.size} حرف",
                            color = BronzeText,
                            fontSize = 10.sp
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_crafts_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xDD1A1410))
                            .border(1.2.dp, BronzeBorderBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_close),
                            tint = BronzeText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 8 Craft Skills List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(CraftSkillId.entries, key = { it.id }) { skill ->
                    val prog = craftSkills[skill] ?: CraftSkillProgress()
                    val accent = Color(skill.accentHex)
                    val isExpanded = expandedSkill == skill

                    Surface(
                        color = if (isExpanded) Color(0xEE2C2118) else StoneCardDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isExpanded) 1.5.dp else 1.dp,
                            color = if (isExpanded) accent.copy(alpha = 0.85f) else BronzeBorder.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                            .clickable { expandedSkill = if (isExpanded) null else skill }
                            .testTag("craft_skill_${skill.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .border(1.2.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = craftSkillIcon(skill),
                                        contentDescription = skill.nameAr,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = skill.nameAr,
                                            color = Color(0xFFF6E8CE),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            color = accent.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.65f))
                                        ) {
                                            Text(
                                                text = "المستوى ${prog.level}",
                                                color = accent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    // XP Progress Bar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { prog.fraction },
                                            color = accent,
                                            trackColor = Color(0xFF14100C),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                        Text(
                                            text = "${prog.xp}/${prog.xpNeeded} XP",
                                            color = TextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Text(
                                text = skill.descAr,
                                color = BronzeText.copy(alpha = 0.9f),
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            )

                            if (isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x99120D09))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    skill.milestones.forEach { (reqLv, label) ->
                                        val unlocked = prog.level >= reqLv
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = if (unlocked) EmeraldLife else TextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "م.$reqLv: $label",
                                                color = if (unlocked) Color(0xFFE7F9ED) else TextMuted,
                                                fontSize = 9.8.sp,
                                                fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (skill == CraftSkillId.ALCHEMY) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Button(
                                            onClick = onOpenAlchemy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF15803D),
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .align(Alignment.End)
                                                .height(34.dp)
                                                .testTag("craft_open_alchemy_button")
                                        ) {
                                            Icon(
                                                Icons.Default.Science,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("فتح قائمة الخيميائي", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Text(
                                            text = "جاهز للتطوير والتوسعة عند إضافة التفاصيل والمواد",
                                            color = SunGold.copy(alpha = 0.78f),
                                            fontSize = 8.8.sp,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
