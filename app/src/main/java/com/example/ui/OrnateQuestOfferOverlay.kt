package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.QuestProgressEntity
import com.example.game.EquipSlot
import com.example.game.GameCatalog
import com.example.game.ItemRarity
import com.example.game.QuestDef
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.SunGoldBright

private const val QUEST_FRAME_ASPECT = 562f / 768f

private fun rewardEquipIcon(slot: EquipSlot): ImageVector = when (slot) {
    EquipSlot.WEAPON -> Icons.Default.AutoAwesome
    EquipSlot.ARMOR -> Icons.Default.Security
    EquipSlot.HELM -> Icons.Default.MilitaryTech
    EquipSlot.RING -> Icons.Default.Diamond
}

@Composable
fun OrnateQuestOfferOverlay(
    quest: QuestDef,
    progress: QuestProgressEntity?,
    npcName: String,
    onAccept: () -> Unit,
    onClaim: () -> Unit,
    onDecline: () -> Unit,
    onTravel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDecline)

    val currentCount = progress?.currentCount ?: 0
    val isAccepted = progress?.isAccepted == true
    val isClaimed = progress?.isClaimed == true
    val isComplete = currentCount >= quest.requiredCount && !isClaimed
    val rewardItem = remember(quest.rewardItemId) { quest.rewardItemId?.let { GameCatalog.itemById(it) } }
    val rewardRarity = rewardItem?.let { ItemRarity.fromId(it.rarity.id) }

    val primaryLabel = when {
        isComplete -> "استلام"
        !isAccepted -> "قبول"
        isClaimed -> "تمت"
        else -> "متابعة"
    }
    val secondaryLabel = if (isAccepted && !isComplete && !isClaimed) "انتقال" else "إلغاء"

    val titleShadow = Shadow(color = Color(0xEE000000), offset = Offset(0f, 1.5f), blurRadius = 4f)
    val btnShadow = Shadow(color = Color(0xEE180D00), offset = Offset(0f, 1.5f), blurRadius = 4f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xC8080706))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDecline
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val maxWFromH = (maxHeight - 8.dp) * QUEST_FRAME_ASPECT
            val frameW = minOf(maxWidth - 8.dp, maxWFromH, 420.dp).coerceAtLeast(220.dp)
            val frameH = frameW / QUEST_FRAME_ASPECT

            // Lock frame outer layout to physical LTR to match quest_offer_frame.png pixels identically
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .width(frameW)
                        .height(frameH)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.quest_offer_frame),
                        contentDescription = quest.titleAr,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-right Close (X) hotspot aligned over the baked ornate X circle
                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = frameW * 0.875f, y = frameH * 0.015f)
                            .minimumInteractiveComponentSize()
                            .size(maxOf(48.dp, frameW * 0.125f))
                            .zIndex(10f)
                            .clickable(
                                role = Role.Button,
                                onClick = onDecline
                            )
                            .testTag("quest_offer_close_button")
                    )

                    // 1. Dark Bronze Title Bar: norm (0.24, 0.168) -> w=0.52, h=0.060
                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = frameW * 0.24f, y = frameH * 0.168f)
                            .width(frameW * 0.52f)
                            .height(frameH * 0.060f),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = quest.titleAr,
                                color = SunGoldBright,
                                fontSize = (frameW.value * 0.045f).coerceIn(11f, 17f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                style = TextStyle(shadow = titleShadow)
                            )
                        }
                    }

                    // 2. Parchment Scroll Description Area: norm (0.145, 0.328) -> w=0.71, h=0.242
                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = frameW * 0.145f, y = frameH * 0.328f)
                            .width(frameW * 0.71f)
                            .height(frameH * 0.242f)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = npcName,
                                    color = Color(0xFF6B3F16),
                                    fontSize = (frameW.value * 0.036f).coerceIn(9.5f, 13f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = quest.descAr,
                                    color = Color(0xFF2B1C10),
                                    fontSize = (frameW.value * 0.042f).coerceIn(10.5f, 15.5f).sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = (frameW.value * 0.056f).coerceIn(13f, 20f).sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = if (isComplete) Color(0xCC14532D) else Color(0x334A2D12),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isComplete) EmeraldLife else Color(0x66704820)
                                    )
                                ) {
                                    Text(
                                        text = when {
                                            isComplete -> "مكتملة! ($currentCount/${quest.requiredCount}) — استلم جائزتك"
                                            isAccepted -> "الهدف: ${quest.targetMonster.nameAr} ($currentCount/${quest.requiredCount})"
                                            else -> "المطلوب: ${quest.requiredCount}× ${quest.targetMonster.nameAr} • ${quest.zoneHint.nameAr}"
                                        },
                                        color = if (isComplete) Color(0xFFECFDF5) else Color(0xFF3E2610),
                                        fontSize = (frameW.value * 0.031f).coerceIn(8.5f, 11.5f).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Rewards Header Strip: norm (0.34, 0.625) -> w=0.32, h=0.036
                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = frameW * 0.34f, y = frameH * 0.625f)
                            .width(frameW * 0.32f)
                            .height(frameH * 0.036f),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "الجوائز",
                                color = SunGoldBright,
                                fontSize = (frameW.value * 0.034f).coerceIn(9f, 12.5f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(shadow = titleShadow)
                            )
                        }
                    }

                    // 4. Three Ornate Reward Slots: Gold (left), XP (center), Item (right)
                    QuestRewardSlotOverlay(
                        frameW = frameW,
                        frameH = frameH,
                        slotLeft = 0.214f,
                        pillLeft = 0.228f,
                        icon = Icons.Default.MonetizationOn,
                        iconTint = SunGoldBright,
                        valueText = "${quest.goldReward}",
                        labelText = "ذهب"
                    )
                    QuestRewardSlotOverlay(
                        frameW = frameW,
                        frameH = frameH,
                        slotLeft = 0.427f,
                        pillLeft = 0.441f,
                        icon = Icons.Default.Bolt,
                        iconTint = ArcaneCyan,
                        valueText = "${quest.xpReward}",
                        labelText = "خبرة"
                    )
                    QuestRewardSlotOverlay(
                        frameW = frameW,
                        frameH = frameH,
                        slotLeft = 0.635f,
                        pillLeft = 0.649f,
                        icon = rewardItem?.let { rewardEquipIcon(it.slot) } ?: Icons.Default.Star,
                        iconTint = rewardRarity?.color ?: SunGoldBright,
                        valueText = rewardItem?.rarity?.nameAr ?: "مكافأة",
                        labelText = rewardItem?.nameAr?.split(" ")?.take(2)?.joinToString(" ") ?: "عنصر"
                    )

                    // 5. Bottom Left Secondary Button (Crossed Swords icon on left)
                    val secInteraction = remember { MutableInteractionSource() }
                    val secPressed by secInteraction.collectIsPressedAsState()
                    val secScale by animateFloatAsState(
                        targetValue = if (secPressed) 0.94f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "questDeclineScale"
                    )
                    val btnH = maxOf(48.dp, frameH * 0.072f)
                    Box(
                        modifier = Modifier
                            .absoluteOffset(
                                x = frameW * 0.118f,
                                y = frameH * 0.891f - btnH / 2f
                            )
                            .width(frameW * 0.352f)
                            .height(btnH)
                            .scale(secScale)
                            .clickable(
                                role = Role.Button,
                                interactionSource = secInteraction,
                                indication = null,
                                onClick = {
                                    if (isAccepted && !isComplete && !isClaimed) onTravel() else onDecline()
                                }
                            )
                            .testTag("quest_offer_decline_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = secondaryLabel,
                                color = Color(0xFFF3E2C4),
                                fontSize = (frameW.value * 0.044f).coerceIn(11f, 16f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                style = TextStyle(shadow = btnShadow),
                                modifier = Modifier.padding(start = frameW * 0.07f)
                            )
                        }
                    }

                    // 6. Bottom Right Golden Primary Button (Checkmark icon on left)
                    val priInteraction = remember { MutableInteractionSource() }
                    val priPressed by priInteraction.collectIsPressedAsState()
                    val priScale by animateFloatAsState(
                        targetValue = if (priPressed) 0.94f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "questAcceptScale"
                    )
                    Box(
                        modifier = Modifier
                            .absoluteOffset(
                                x = frameW * 0.515f,
                                y = frameH * 0.891f - btnH / 2f
                            )
                            .width(frameW * 0.352f)
                            .height(btnH)
                            .scale(priScale)
                            .clickable(
                                role = Role.Button,
                                interactionSource = priInteraction,
                                indication = null,
                                onClick = {
                                    when {
                                        isComplete -> onClaim()
                                        !isAccepted -> onAccept()
                                        else -> onDecline()
                                    }
                                }
                            )
                            .testTag("quest_offer_accept_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = primaryLabel,
                                color = Color(0xFFFFFCEB),
                                fontSize = (frameW.value * 0.046f).coerceIn(11.5f, 16.5f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                style = TextStyle(shadow = btnShadow),
                                modifier = Modifier.padding(start = frameW * 0.06f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestRewardSlotOverlay(
    frameW: Dp,
    frameH: Dp,
    slotLeft: Float,
    pillLeft: Float,
    icon: ImageVector,
    iconTint: Color,
    valueText: String,
    labelText: String
) {
    // Inner icon & numeric value
    Box(
        modifier = Modifier
            .absoluteOffset(x = frameW * slotLeft, y = frameH * 0.684f)
            .width(frameW * 0.140f)
            .height(frameH * 0.095f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = labelText,
                tint = iconTint,
                modifier = Modifier.size((frameW.value * 0.072f).coerceIn(18f, 28f).dp)
            )
            Text(
                text = valueText,
                color = Color(0xFFFFF5DC),
                fontSize = (frameW.value * 0.029f).coerceIn(8f, 11f).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
            )
        }
    }

    // Bottom carved nameplate pill directly under the slot
    Box(
        modifier = Modifier
            .absoluteOffset(x = frameW * pillLeft, y = frameH * 0.779f)
            .width(frameW * 0.112f)
            .height(frameH * 0.028f),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = labelText,
                color = SunGoldBright,
                fontSize = (frameW.value * 0.021f).coerceIn(6.2f, 8.5f).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
