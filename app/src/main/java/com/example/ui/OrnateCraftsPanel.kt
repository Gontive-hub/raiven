package com.example.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress

private data class CraftRowPalette(
    val iconRes: Int,
    val badgeTop: Color,
    val badgeBottom: Color,
    val badgeBorder: Color,
    val barStart: Color,
    val barEnd: Color,
    val isLockedPreview: Boolean = false
)

private fun craftRowPalette(skill: CraftSkillId): CraftRowPalette = when (skill) {
    CraftSkillId.ALCHEMY -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_alchemy,
        badgeTop = Color(0xFF2B7A3B),
        badgeBottom = Color(0xFF154722),
        badgeBorder = Color(0xFF7BE36B),
        barStart = Color(0xFF2BA842),
        barEnd = Color(0xFF9AF066)
    )
    CraftSkillId.CARPENTRY -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_carpentry,
        badgeTop = Color(0xFF3E3B37),
        badgeBottom = Color(0xFF211E1C),
        badgeBorder = Color(0xFF786E62),
        barStart = Color(0xFF5A5248),
        barEnd = Color(0xFF9C8D78),
        isLockedPreview = true
    )
    CraftSkillId.MINING -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_mining,
        badgeTop = Color(0xFF216692),
        badgeBottom = Color(0xFF103755),
        badgeBorder = Color(0xFF6DD4FA),
        barStart = Color(0xFF1F7EB5),
        barEnd = Color(0xFF76E2FF)
    )
    CraftSkillId.SMITHING -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_smithing,
        badgeTop = Color(0xFF9A591B),
        badgeBottom = Color(0xFF5C2F0A),
        badgeBorder = Color(0xFFFFC15E),
        barStart = Color(0xFFC86914),
        barEnd = Color(0xFFFFCF5E)
    )
    CraftSkillId.STONE_CRAFT -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_stone,
        badgeTop = Color(0xFF6A2E9C),
        badgeBottom = Color(0xFF3B155C),
        badgeBorder = Color(0xFFD68AFF),
        barStart = Color(0xFF7C32C2),
        barEnd = Color(0xFFD77DFF)
    )
    CraftSkillId.FISHING -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_fishing,
        badgeTop = Color(0xFF1B767A),
        badgeBottom = Color(0xFF0E4549),
        badgeBorder = Color(0xFF65E4DD),
        barStart = Color(0xFF1A8D93),
        barEnd = Color(0xFF73EAE2)
    )
    CraftSkillId.COOKING -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_cooking,
        badgeTop = Color(0xFF8C2A2E),
        badgeBottom = Color(0xFF4F1418),
        badgeBorder = Color(0xFFFA8C8E),
        barStart = Color(0xFFB1373C),
        barEnd = Color(0xFFF37F7E)
    )
    CraftSkillId.FARMING -> CraftRowPalette(
        iconRes = R.drawable.ic_craft_farming,
        badgeTop = Color(0xFF357C29),
        badgeBottom = Color(0xFF1B4B16),
        badgeBorder = Color(0xFF9CE867),
        barStart = Color(0xFF3B9D2B),
        barEnd = Color(0xFFACF06A)
    )
}

@Composable
internal fun OrnateCraftsPanel(
    craftSkills: Map<CraftSkillId, CraftSkillProgress>,
    onOpenAlchemy: () -> Unit,
    onOpenBag: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedSkill by remember { mutableStateOf<CraftSkillId?>(CraftSkillId.ALCHEMY) }
    val totalLv = remember(craftSkills) { CraftSkillId.entries.sumOf { craftSkills[it]?.level ?: 1 } }

    // Ambient workshop backdrop + centered wooden ornate panel
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xDD110B07)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_crafts_workshop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f)
        )

        // Force LTR outer layout so top tabs (Bag | Potion | Hammer+Wrench),
        // header (X | Title | Emblem), and craft rows (Badge | Bar | Icon) match the exact illustration
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Illustrated 3-Tab Strip attached seamlessly to the top of the wooden panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(54.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IllustratedTopTab(
                        imageRes = R.drawable.craft_tab_bag,
                        contentDesc = "الحقيبة",
                        active = false,
                        testTag = "subtab_bag",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBag
                    )
                    IllustratedTopTab(
                        imageRes = R.drawable.craft_tab_alchemy,
                        contentDesc = "الخيمياء",
                        active = false,
                        testTag = "subtab_alchemy",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAlchemy
                    )
                    IllustratedTopTab(
                        imageRes = R.drawable.craft_tab_crafts,
                        contentDesc = "الحرف",
                        active = true,
                        testTag = "subtab_crafts",
                        modifier = Modifier.weight(1f),
                        onClick = {}
                    )
                }

                // 2. Main Ornate Wooden Frame with Bronze Bevel & Corner Diamonds
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF472C1A), Color(0xFF362013), Color(0xFF2B180E), Color(0xFF3A2315))
                            )
                        )
                        .border(2.5.dp, Color(0xFFD5A05A), RoundedCornerShape(10.dp))
                        .border(5.dp, Color(0xFF24140B), RoundedCornerShape(10.dp))
                        .drawBehind {
                            // Subtle horizontal wood grain streaks
                            val grainColor = Color(0x16000000)
                            val highlightColor = Color(0x10FFD28A)
                            var y = 18f
                            var idx = 0
                            while (y < size.height) {
                                drawLine(
                                    color = if (idx % 3 == 0) highlightColor else grainColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y + (if (idx % 2 == 0) 3f else -2f)),
                                    strokeWidth = if (idx % 4 == 0) 3.5f else 1.8f
                                )
                                y += 22f
                                idx++
                            }
                            // 4 Glowing bronze-amber corner gems matching the illustration
                            val r = 7.dp.toPx()
                            val inset = 9.dp.toPx()
                            val corners = listOf(
                                Offset(inset, inset),
                                Offset(size.width - inset, inset),
                                Offset(inset, size.height - inset),
                                Offset(size.width - inset, size.height - inset)
                            )
                            corners.forEach { c ->
                                val path = Path().apply {
                                    moveTo(c.x, c.y - r)
                                    lineTo(c.x + r, c.y)
                                    lineTo(c.x, c.y + r)
                                    lineTo(c.x - r, c.y)
                                    close()
                                }
                                drawPath(path, Color(0xFFE97F28))
                                drawPath(
                                    Path().apply {
                                        moveTo(c.x, c.y - r * 0.45f)
                                        lineTo(c.x + r * 0.45f, c.y)
                                        lineTo(c.x, c.y + r * 0.45f)
                                        lineTo(c.x - r * 0.45f, c.y)
                                        close()
                                    },
                                    Color(0xFFFFD87A)
                                )
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Exact Illustrated Header Banner with X button, diamond title plaques, & gear emblem
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(632f / 130f)
                                .clip(RoundedCornerShape(6.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.bg_crafts_wood_tex),
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Interactive Close (X) button hotspot directly over the carved X circle
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight()
                                    .fillMaxWidth(0.16f)
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onClose)
                                    .testTag("close_crafts_button"),
                                contentAlignment = Alignment.Center
                            ) {}

                            // Main Arabic Title inside the upper diamond-tipped wooden plaque
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = maxHeight * 0.14f)
                                    .fillMaxWidth(0.50f)
                                    .height(maxHeight * 0.36f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "مهارات الحرفة",
                                    color = Color(0xFFFFECC2),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        shadow = Shadow(Color(0xEE000000), Offset(0f, 1.5f), 4f)
                                    )
                                )
                            }

                            // Subtitle inside the lower riveted wooden plaque
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = maxHeight * 0.11f)
                                    .fillMaxWidth(0.46f)
                                    .height(maxHeight * 0.25f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "مجموع المستويات: $totalLv • ${CraftSkillId.entries.size} حرف",
                                    color = Color(0xFFE7C792),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        shadow = Shadow(Color(0xDD000000), Offset(0f, 1f), 3f)
                                    )
                                )
                            }
                        }

                        // Thin bronze separator line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color(0xFFB88346), Color(0xFFFFD885), Color(0xFFB88346), Color.Transparent)
                                    )
                                )
                        )

                        // 8 Illustrated Interactive Craft Skill Rows
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(CraftSkillId.entries, key = { it.id }) { skill ->
                                val prog = craftSkills[skill] ?: CraftSkillProgress()
                                val palette = craftRowPalette(skill)
                                val isExpanded = expandedSkill == skill

                                OrnateCraftSkillRow(
                                    skill = skill,
                                    prog = prog,
                                    palette = palette,
                                    isExpanded = isExpanded,
                                    onToggle = {
                                        expandedSkill = if (isExpanded) null else skill
                                    },
                                    onOpenAlchemy = onOpenAlchemy
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IllustratedTopTab(
    imageRes: Int,
    contentDesc: String,
    active: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight(if (active) 1f else 0.90f)
            .minimumInteractiveComponentSize()
            .shadow(if (active) 10.dp else 0.dp, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .then(
                if (active) {
                    Modifier.border(
                        1.8.dp,
                        Brush.verticalGradient(listOf(Color(0xFFFFE58A), Color(0xFFE59A33))),
                        RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                    )
                } else {
                    Modifier.border(
                        1.dp,
                        Color(0xFF7D5935),
                        RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                    )
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = contentDesc,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (active) 1f else 0.80f)
        )
    }
}

@Composable
private fun OrnateCraftSkillRow(
    skill: CraftSkillId,
    prog: CraftSkillProgress,
    palette: CraftRowPalette,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onOpenAlchemy: () -> Unit
) {
    val frameShape = RoundedCornerShape(8.dp)
    val locked = palette.isLockedPreview && prog.level <= 1 && prog.xp == 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            )
            .clip(frameShape)
            .background(
                if (isExpanded) Color(0xFF2E1C11) else Color(0xFF3E2617)
            )
            .border(
                width = if (isExpanded) 1.8.dp else 1.2.dp,
                color = if (isExpanded) Color(0xFFFFCB61) else Color(0xFF765031),
                shape = frameShape
            )
            .testTag("craft_skill_${skill.id}")
    ) {
        // Main Horizontal Row (matches mockup: Level Badge Left | Title + XP Bar Center | Illustrated Icon Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .background(
                    if (isExpanded) {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF9F6E31), Color(0xFFC58A39), Color(0xFF8C5B23))
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF4F311D), Color(0xFF5D3A23), Color(0xFF4A2E1B))
                        )
                    }
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Colored Level Plaque + Up/Down Gold Chevron
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(62.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(listOf(palette.badgeTop, palette.badgeBottom))
                        )
                        .border(1.4.dp, palette.badgeBorder, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (locked) "م.1" else "م.${prog.level}",
                        color = if (locked) Color(0xFFCFC4B4) else Color(0xFFFFF8DF),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = Color(0xFFF3C869),
                    modifier = Modifier.size(16.dp)
                )
            }

            // Center: Dark Diamond-Trimmed Title Plaque + Live Colored Progress Bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(23.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF332014), Color(0xFF21130B)))
                        )
                        .border(
                            1.dp,
                            if (isExpanded) Color(0xFFE7B365) else Color(0xFF8C6239),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = skill.nameAr,
                                color = if (locked) Color(0xFFC2B5A2) else Color(0xFFFFF0CA),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 2f))
                            )
                            Text(
                                text = "${prog.xp}/${prog.xpNeeded} XP",
                                color = if (isExpanded) Color(0xFFFFDD91) else Color(0xFFCCB28A),
                                fontSize = 8.8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Recessed Progress Track with Live Animated Fill
                if (locked) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "قريباً",
                            color = Color(0xFFB5A184),
                            fontSize = 8.8.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "مقفل",
                            tint = Color(0xFFD6B47B),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF1A100A))
                            .border(0.9.dp, Color(0xFF6B4A2E), RoundedCornerShape(5.dp))
                            .padding(1.dp)
                    ) {
                        val fillFrac = prog.fraction.coerceIn(0.03f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fillFrac)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(palette.barStart, palette.barEnd))
                                )
                        )
                    }
                }
            }

            // Right: Exact Cropped Fantasy Illustration Icon Frame
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(if (isExpanded) 8.dp else 2.dp, RoundedCornerShape(7.dp))
                    .clip(RoundedCornerShape(7.dp))
                    .border(
                        width = if (isExpanded) 2.2.dp else 1.4.dp,
                        color = if (isExpanded) Color(0xFFFFDE7D) else Color(0xFFAE8048),
                        shape = RoundedCornerShape(7.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = palette.iconRes),
                    contentDescription = skill.nameAr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Expanded Parchment & Milestones Section (matches Alchemy mockup exactly!)
        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF331F12))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Cream Illustrated Parchment Description Scroll
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.bg_craft_parchment),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = skill.descAr,
                                color = Color(0xFF3B2412),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3 Dark Milestone Strips (checkmark / padlock) + Green Flask Button on the right for Alchemy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        skill.milestones.forEach { (reqLv, label) ->
                            val unlocked = prog.level >= reqLv && !locked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF21140C))
                                    .border(0.8.dp, Color(0xFF563922), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "م.$reqLv: $label",
                                        color = if (unlocked) Color(0xFFE7F9D4) else Color(0xFFAE977A),
                                        fontSize = 9.2.sp,
                                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Icon(
                                    imageVector = if (unlocked) Icons.Default.Check else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) Color(0xFF6EF05A) else Color(0xFFD5B789),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    // Illustrated Green Flask Button (right side, matching mockup!)
                    if (skill == CraftSkillId.ALCHEMY) {
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.2.dp, Color(0xFF8FF572)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(82.dp)
                                .height(48.dp)
                                .clickable(onClick = onOpenAlchemy)
                                .testTag("craft_open_alchemy_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.btn_craft_flask),
                                contentDescription = "فتح قائمة الخيميائي",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}
