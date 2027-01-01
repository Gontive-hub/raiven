package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress
import com.example.game.FarmCatalog
import com.example.ui.theme.HudNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun SeedShopOverlay(
    hero: HeroSave,
    inventory: List<InventoryItem>,
    craftSkills: Map<CraftSkillId, CraftSkillProgress>,
    onBuySeed: (String, Int) -> Unit,
    onSellCrop: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val farmingProgress = craftSkills[CraftSkillId.FARMING] ?: CraftSkillProgress()
    val farmingLevel = farmingProgress.level
    val neededXp = CraftSkillId.xpForNextLevel(farmingLevel).coerceAtLeast(1)
    val xpFrac = if (farmingLevel >= CraftSkillId.MAX_LEVEL) 1f
    else (farmingProgress.xp.toFloat() / neededXp.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xB3090E08))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF281C12),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(2.dp, Color(0xFFB58946)),
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.88f)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF3E2B19), Color(0xFF243B1B), Color(0xFF3E2B19))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_craft_farming),
                            contentDescription = "تاجر البذور",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text(
                                text = "تاجر البذور والمحاصيل",
                                style = MaterialTheme.typography.titleLarge,
                                color = SunGoldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "ازرع واحصد لرفع مستوى الزراعة وفتح بذور جديدة",
                                color = Color(0xFFBEF264),
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = HudNight,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SunGold.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(14.dp))
                                Text("${hero.gold}", color = SunGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_seed_shop_button")) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_close), tint = TextPrimary)
                        }
                    }
                }

                // Farming Level Progress Bar
                Surface(
                    color = Color(0xFF1D2E15),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF65A30D).copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مستوى الزراعة: $farmingLevel",
                                color = Color(0xFFBEF264),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (farmingLevel >= CraftSkillId.MAX_LEVEL) "أقصى مستوى"
                                else "${farmingProgress.xp} / $neededXp XP",
                                color = SunGoldBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = { xpFrac },
                            color = Color(0xFF84CC16),
                            trackColor = Color(0xFF121A0E),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                // Seeds & Crops List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(FarmCatalog.crops, key = { it.id }) { crop ->
                        val unlocked = farmingLevel >= crop.requiredFarmingLevel
                        val ownedSeeds = materialCountForId(inventory, crop.seedId)
                        val ownedCrops = materialCountForId(inventory, crop.id)
                        val seedRes = materialDrawableRes(crop.seedId)
                        val canBuy1 = unlocked && hero.gold >= crop.seedCost
                        val canBuy5 = unlocked && hero.gold >= crop.seedCost * 5

                        Surface(
                            color = if (unlocked) Color(0xFF1F160E) else Color(0xFF161310),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (unlocked) crop.uiColor.copy(alpha = 0.65f) else Color(0x44FFFFFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF120C07)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (seedRes != null) {
                                            Image(
                                                painter = painterResource(id = seedRes),
                                                contentDescription = crop.seedNameAr,
                                                contentScale = ContentScale.Fit,
                                                colorFilter = ColorFilter.tint(crop.uiColor, BlendMode.Modulate),
                                                alpha = if (unlocked) 1f else 0.35f,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                        if (!unlocked) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "مغلق",
                                                tint = SunGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = crop.seedNameAr,
                                                color = if (unlocked) crop.uiColor else TextMuted,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                color = if (unlocked) Color(0xFF284819) else Color(0xFF3E2222),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "م.${crop.requiredFarmingLevel}",
                                                    color = if (unlocked) Color(0xFFBEF264) else Color(0xFFFCA5A5),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "النمو: ${crop.growDurationSec}ث • بيع المحصول: ${crop.cropSellValue} ذهب • +${crop.harvestXp} XP",
                                            color = TextSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "معك بذور: $ownedSeeds  •  محصود: $ownedCrops",
                                            color = SunGoldBright.copy(alpha = 0.9f),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onBuySeed(crop.seedId, 1) },
                                        enabled = canBuy1,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF4D7C0F),
                                            contentColor = Color.White,
                                            disabledContainerColor = Color(0xFF2B241E),
                                            disabledContentColor = TextMuted
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .testTag("buy_seed_1_${crop.seedId}")
                                    ) {
                                        Text(
                                            text = if (unlocked) "شراء 1 (${crop.seedCost})" else "يتطلب م.${crop.requiredFarmingLevel}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }

                                    if (unlocked) {
                                        OutlinedButton(
                                            onClick = { onBuySeed(crop.seedId, 5) },
                                            enabled = canBuy5,
                                            border = BorderStroke(1.dp, if (canBuy5) SunGold else Color(0x44FFFFFF)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("buy_seed_5_${crop.seedId}")
                                        ) {
                                            Text(
                                                text = "شراء 5 (${crop.seedCost * 5})",
                                                color = if (canBuy5) SunGoldBright else TextMuted,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    if (ownedCrops > 0) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Button(
                                            onClick = { onSellCrop(crop.id) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SunGold,
                                                contentColor = HudNight
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .height(40.dp)
                                                .testTag("sell_crop_${crop.id}")
                                        ) {
                                            Text(
                                                text = "بيع +${ownedCrops * crop.cropSellValue}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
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
}
