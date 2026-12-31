package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.HeroSave
import com.example.game.GameCatalog
import com.example.game.HeroClass
import com.example.game.SkillDef
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay

internal const val SKILLS_FRAME_ASPECT = 512f / 682f

private data class SkillSlotMapping(
    val skillIndex: Int,
    val slotTopFrac: Float,
    val slotBottomFrac: Float,
    val plusCenterYFrac: Float,
    val accent: Color
)

// Matches the 3 medallions baked into skills_upgrade_frame.png (512 x 682):
// Row 1 (Top): Golden Winged Gauntlet -> skills[2]
// Row 2 (Mid): Blue Tornado           -> skills[1]
// Row 3 (Bot): Hammer Slam            -> skills[0]
private val SKILLS_PANEL_ROWS = listOf(
    SkillSlotMapping(
        skillIndex = 2,
        slotTopFrac = 0.308f,
        slotBottomFrac = 0.402f,
        plusCenterYFrac = 0.360f,
        accent = EmeraldLife
    ),
    SkillSlotMapping(
        skillIndex = 1,
        slotTopFrac = 0.494f,
        slotBottomFrac = 0.588f,
        plusCenterYFrac = 0.546f,
        accent = ArcaneCyan
    ),
    SkillSlotMapping(
        skillIndex = 0,
        slotTopFrac = 0.680f,
        slotBottomFrac = 0.774f,
        plusCenterYFrac = 0.732f,
        accent = SunGoldBright
    )
)

@Composable
fun OrnateSkillsUpgradePanel(
    hero: HeroSave,
    panelW: Dp,
    panelH: Dp,
    onUpgradeSkill: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val skills = GameCatalog.getSkillsForClass(heroClass)
    val levels = listOf(hero.skill1Level, hero.skill2Level, hero.skill3Level)

    var flashedSkillIdx by remember { mutableIntStateOf(-1) }
    LaunchedEffect(flashedSkillIdx) {
        if (flashedSkillIdx >= 0) {
            delay(380)
            flashedSkillIdx = -1
        }
    }

    val titleSp = (panelW.value * 0.041f).coerceIn(11f, 15.5f).sp
    val metaSp = (panelW.value * 0.029f).coerceIn(8.5f, 11f).sp
    val pointsSp = (panelW.value * 0.046f).coerceIn(12f, 17f).sp
    val btnSp = (panelW.value * 0.048f).coerceIn(12.5f, 18f).sp
    val closeDesc = stringResource(R.string.btn_close)
    val skillsTitle = stringResource(R.string.skills_title)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .width(panelW)
                .height(panelH)
        ) {
            Image(
                painter = painterResource(id = R.drawable.skills_upgrade_frame),
                contentDescription = skillsTitle,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Top-right ornate circular 'X' close button hitbox
            val closeHit = maxOf(48.dp, panelW * 0.145f)
            Box(
                modifier = Modifier
                    .absoluteOffset(
                        x = panelW * 0.935f - closeHit / 2f,
                        y = panelH * 0.048f - closeHit / 2f
                    )
                    .size(closeHit)
                    .minimumInteractiveComponentSize()
                    .zIndex(15f)
                    .semantics { contentDescription = closeDesc }
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
                    .testTag("close_panel_button")
            )

            // Top star skill-points banner dark recessed slot (x: 0.352..0.768, y: 0.132..0.218)
            Box(
                modifier = Modifier
                    .absoluteOffset(x = panelW * 0.355f, y = panelH * 0.134f)
                    .width(panelW * 0.405f)
                    .height(panelH * 0.082f),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = skillsTitle,
                            color = Color(0xFFD8C2A0),
                            fontSize = metaSp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = "نقاط المهارة: ${hero.skillPoints}",
                            style = TextStyle(
                                color = if (hero.skillPoints > 0) SunGoldBright else Color(0xFFB5A184),
                                fontSize = pointsSp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = Shadow(Color(0xCC000000), Offset(0f, 1.5f), 4f)
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // 3 Ornate Skill Rows matching the exact medallions on the wooden panel
            SKILLS_PANEL_ROWS.forEach { row ->
                val skill = skills.getOrNull(row.skillIndex) ?: return@forEach
                val lvl = levels.getOrNull(row.skillIndex) ?: 1
                val canUpgrade = hero.skillPoints > 0
                val isFlashing = flashedSkillIdx == row.skillIndex

                SkillSlotContent(
                    skill = skill,
                    level = lvl,
                    accent = row.accent,
                    isFlashing = isFlashing,
                    titleSp = titleSp,
                    metaSp = metaSp,
                    modifier = Modifier
                        .absoluteOffset(
                            x = panelW * 0.320f,
                            y = panelH * row.slotTopFrac
                        )
                        .width(panelW * 0.422f)
                        .height(panelH * (row.slotBottomFrac - row.slotTopFrac))
                )

                SkillPlusButtonHitbox(
                    enabled = canUpgrade,
                    skillName = skill.nameAr,
                    panelW = panelW,
                    panelH = panelH,
                    centerYFrac = row.plusCenterYFrac,
                    tag = "upgrade_skill_${row.skillIndex}",
                    onClick = {
                        onUpgradeSkill(row.skillIndex)
                        flashedSkillIdx = row.skillIndex
                    }
                )
            }

            // Bottom glowing amber button (x: 0.295..0.697, y: 0.852..0.909)
            val bottomInteraction = remember { MutableInteractionSource() }
            val bottomPressed by bottomInteraction.collectIsPressedAsState()
            val bottomScale by animateFloatAsState(
                targetValue = if (bottomPressed) 0.94f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "skillsDoneScale"
            )
            val bottomHitH = maxOf(48.dp, panelH * 0.068f)
            Box(
                modifier = Modifier
                    .absoluteOffset(
                        x = panelW * 0.295f,
                        y = panelH * 0.8805f - bottomHitH / 2f
                    )
                    .width(panelW * 0.402f)
                    .height(bottomHitH)
                    .scale(bottomScale)
                    .minimumInteractiveComponentSize()
                    .clickable(
                        role = Role.Button,
                        interactionSource = bottomInteraction,
                        indication = null,
                        onClick = onClose
                    )
                    .testTag("skills_panel_done_button"),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = closeDesc,
                        style = TextStyle(
                            color = Color(0xFFFFF3DC),
                            fontSize = btnSp,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(Color(0xEE2B0E00), Offset(0f, 1.5f), 4f)
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SkillSlotContent(
    skill: SkillDef,
    level: Int,
    accent: Color,
    isFlashing: Boolean,
    titleSp: androidx.compose.ui.unit.TextUnit,
    metaSp: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val flashColor by animateColorAsState(
        targetValue = if (isFlashing) Color(0x66FFD966) else Color.Transparent,
        animationSpec = tween(durationMillis = if (isFlashing) 90 else 300),
        label = "skillFlash"
    )
    val multPct = ((skill.damageMultiplier + (level - 1) * 0.22f) * 100f).toInt()
    val effectText = if (skill.damageMultiplier > 0f) {
        "ضرر $multPct%"
    } else {
        "دعم / شفاء"
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(flashColor)
            .then(
                if (isFlashing) {
                    Modifier.border(1.2.dp, SunGoldBright, RoundedCornerShape(4.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = skill.nameAr,
                        style = TextStyle(
                            color = Color(0xFFF6E7C8),
                            fontSize = titleSp,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(Color(0xDD000000), Offset(0f, 1f), 3f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Lv.$level",
                        color = accent,
                        fontSize = metaSp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Text(
                    text = "$effectText • ${skill.mpCost} MP • ${skill.cooldownSec}ث",
                    color = TextMuted,
                    fontSize = metaSp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SkillPlusButtonHitbox(
    enabled: Boolean,
    skillName: String,
    panelW: Dp,
    panelH: Dp,
    centerYFrac: Float,
    tag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "plusBtnScale"
    )
    val visualW = panelW * 0.095f
    val visualH = panelH * 0.072f
    val hitSize = maxOf(48.dp, visualW, visualH)

    // Visual dim scrim over the baked '+' button when no skill points remain
    if (!enabled) {
        Box(
            modifier = Modifier
                .absoluteOffset(
                    x = panelW * 0.812f - visualW / 2f,
                    y = panelH * centerYFrac - visualH / 2f
                )
                .width(visualW)
                .height(visualH)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0x99120D09))
        )
    }

    // Touch target box centered directly on the baked '+' button
    Box(
        modifier = Modifier
            .absoluteOffset(
                x = panelW * 0.812f - hitSize / 2f,
                y = panelH * centerYFrac - hitSize / 2f
            )
            .size(hitSize)
            .scale(scale)
            .minimumInteractiveComponentSize()
            .zIndex(12f)
            .semantics { contentDescription = "تطوير $skillName" }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag(tag)
    )
}
