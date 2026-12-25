package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.game.EquipSlot
import com.example.game.HeroClass
import com.example.game.ItemRarity
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudNight
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ComputedStats
import kotlin.math.roundToInt

private fun slotIcon(slot: EquipSlot): ImageVector = when (slot) {
    EquipSlot.WEAPON -> Icons.Default.AutoAwesome
    EquipSlot.ARMOR -> Icons.Default.Security
    EquipSlot.HELM -> Icons.Default.MilitaryTech
    EquipSlot.RING -> Icons.Default.Diamond
}

@Composable
fun PaperDollInventoryBody(
    hero: HeroSave,
    stats: ComputedStats,
    inventory: List<InventoryItem>,
    onEquipItem: (InventoryItem) -> Unit,
    onSellItem: (InventoryItem) -> Unit
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val equippedBySlot = remember(inventory) {
        inventory.filter { it.isEquipped }.associateBy { EquipSlot.fromId(it.slotId) }
    }
    val bagItems = remember(inventory) {
        inventory.filter { !it.isEquipped }
    }
    val totalGridSlots = remember(bagItems.size) {
        maxOf(20, ((bagItems.size + 4) / 5) * 5)
    }

    var selectedItem by remember(inventory) {
        mutableStateOf<InventoryItem?>(inventory.firstOrNull { !it.isEquipped } ?: inventory.firstOrNull())
    }

    // Drag-and-drop state tracked in root coordinates
    var draggedItem by remember { mutableStateOf<InventoryItem?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var containerRootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var bodyDropRect by remember { mutableStateOf(Rect.Zero) }
    var bagDropRect by remember { mutableStateOf(Rect.Zero) }
    val slotDropRects = remember { mutableStateMapOf<EquipSlot, Rect>() }

    val density = LocalDensity.current

    fun finishDrag() {
        val item = draggedItem
        val pos = dragFingerRoot
        if (item != null) {
            val targetSlot = EquipSlot.fromId(item.slotId)
            val slotRect = slotDropRects[targetSlot]
            if (!item.isEquipped) {
                val droppedOnSlot = slotRect?.contains(pos) == true
                val droppedOnBody = bodyDropRect.contains(pos)
                if (droppedOnSlot || droppedOnBody) {
                    onEquipItem(item)
                    selectedItem = item.copy(isEquipped = true)
                }
            } else {
                val droppedOnBag = bagDropRect.contains(pos)
                if (droppedOnBag) {
                    onEquipItem(item) // toggles unequip
                    selectedItem = item.copy(isEquipped = false)
                }
            }
        }
        draggedItem = null
        dragFingerRoot = Offset.Zero
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                containerRootTopLeft = coords.boundsInRoot().topLeft
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Virtual Body / Paper-Doll Equipment Stage
            val isDraggingBagItem = draggedItem != null && draggedItem?.isEquipped == false
            val draggedSlot = draggedItem?.let { EquipSlot.fromId(it.slotId) }
            val bodyBorderColor by animateColorAsState(
                targetValue = if (isDraggingBagItem && bodyDropRect.contains(dragFingerRoot)) SunGoldBright else heroClass.accentColor.copy(alpha = 0.55f),
                label = "bodyBorder"
            )

            Surface(
                color = HudNight,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (isDraggingBagItem) 2.dp else 1.dp, bodyBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { bodyDropRect = it.boundsInRoot() }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Equipment Column: Helm & Armor
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EquipSlotBox(
                                slot = EquipSlot.HELM,
                                item = equippedBySlot[EquipSlot.HELM],
                                isSelected = selectedItem?.id != null && selectedItem?.id == equippedBySlot[EquipSlot.HELM]?.id,
                                isDropTarget = isDraggingBagItem && draggedSlot == EquipSlot.HELM,
                                isHovered = isDraggingBagItem && draggedSlot == EquipSlot.HELM && slotDropRects[EquipSlot.HELM]?.contains(dragFingerRoot) == true,
                                onPositioned = { slotDropRects[EquipSlot.HELM] = it },
                                onTap = { equippedBySlot[EquipSlot.HELM]?.let { selectedItem = it } },
                                onDragStart = { item, origin ->
                                    draggedItem = item
                                    dragFingerRoot = origin
                                    selectedItem = item
                                },
                                onDragDelta = { delta -> dragFingerRoot += delta },
                                onDragEnd = { finishDrag() }
                            )
                            EquipSlotBox(
                                slot = EquipSlot.ARMOR,
                                item = equippedBySlot[EquipSlot.ARMOR],
                                isSelected = selectedItem?.id != null && selectedItem?.id == equippedBySlot[EquipSlot.ARMOR]?.id,
                                isDropTarget = isDraggingBagItem && draggedSlot == EquipSlot.ARMOR,
                                isHovered = isDraggingBagItem && draggedSlot == EquipSlot.ARMOR && slotDropRects[EquipSlot.ARMOR]?.contains(dragFingerRoot) == true,
                                onPositioned = { slotDropRects[EquipSlot.ARMOR] = it },
                                onTap = { equippedBySlot[EquipSlot.ARMOR]?.let { selectedItem = it } },
                                onDragStart = { item, origin ->
                                    draggedItem = item
                                    dragFingerRoot = origin
                                    selectedItem = item
                                },
                                onDragDelta = { delta -> dragFingerRoot += delta },
                                onDragEnd = { finishDrag() }
                            )
                        }

                        // Center Virtual Hero Body Display
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                heroClass.accentColor.copy(alpha = 0.28f),
                                                Color(0xFF10192D)
                                            )
                                        )
                                    )
                                    .border(1.5.dp, heroClass.accentColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = classPortraitRes(heroClass)),
                                    contentDescription = hero.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Surface(
                                    color = Color(0xCC0E172A),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, SunGold),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "${heroClass.nameAr} • م${hero.level}",
                                        color = SunGoldBright,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                CompactHeroStat("هجوم", "${stats.totalAtk}", SunGold)
                                CompactHeroStat("دفاع", "${stats.totalDef}", EmeraldLife)
                                CompactHeroStat("صحة", "${stats.totalMaxHp}", CrimsonHp)
                            }
                        }

                        // Right Equipment Column: Weapon & Ring
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EquipSlotBox(
                                slot = EquipSlot.WEAPON,
                                item = equippedBySlot[EquipSlot.WEAPON],
                                isSelected = selectedItem?.id != null && selectedItem?.id == equippedBySlot[EquipSlot.WEAPON]?.id,
                                isDropTarget = isDraggingBagItem && draggedSlot == EquipSlot.WEAPON,
                                isHovered = isDraggingBagItem && draggedSlot == EquipSlot.WEAPON && slotDropRects[EquipSlot.WEAPON]?.contains(dragFingerRoot) == true,
                                onPositioned = { slotDropRects[EquipSlot.WEAPON] = it },
                                onTap = { equippedBySlot[EquipSlot.WEAPON]?.let { selectedItem = it } },
                                onDragStart = { item, origin ->
                                    draggedItem = item
                                    dragFingerRoot = origin
                                    selectedItem = item
                                },
                                onDragDelta = { delta -> dragFingerRoot += delta },
                                onDragEnd = { finishDrag() }
                            )
                            EquipSlotBox(
                                slot = EquipSlot.RING,
                                item = equippedBySlot[EquipSlot.RING],
                                isSelected = selectedItem?.id != null && selectedItem?.id == equippedBySlot[EquipSlot.RING]?.id,
                                isDropTarget = isDraggingBagItem && draggedSlot == EquipSlot.RING,
                                isHovered = isDraggingBagItem && draggedSlot == EquipSlot.RING && slotDropRects[EquipSlot.RING]?.contains(dragFingerRoot) == true,
                                onPositioned = { slotDropRects[EquipSlot.RING] = it },
                                onTap = { equippedBySlot[EquipSlot.RING]?.let { selectedItem = it } },
                                onDragStart = { item, origin ->
                                    draggedItem = item
                                    dragFingerRoot = origin
                                    selectedItem = item
                                },
                                onDragDelta = { delta -> dragFingerRoot += delta },
                                onDragEnd = { finishDrag() }
                            )
                        }
                    }

                    // Subtle drag hint
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = ArcaneCyan, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (draggedItem != null) {
                                if (draggedItem!!.isEquipped) "أسقط الغرض في الحقيبة لخلعه" else "أسقط الغرض على خانة ${EquipSlot.fromId(draggedItem!!.slotId).nameAr} أو على الجسم لتجهيزه"
                            } else {
                                "اضغط أو اسحب مطولاً للبس وخلع العتاد"
                            },
                            color = if (draggedItem != null) SunGoldBright else TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // 2. Selected Item Details & Instant Equip/Unequip/Sell Bar
            val activeItem = selectedItem
            Surface(
                color = HudSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (activeItem != null) ItemRarity.fromId(activeItem.rarityId).color.copy(alpha = 0.7f) else Color(0x28FFFFFF)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (activeItem == null) {
                    Text(
                        text = stringResource(R.string.inv_empty),
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                } else {
                    val rarity = ItemRarity.fromId(activeItem.rarityId)
                    val slot = EquipSlot.fromId(activeItem.slotId)
                    val plusText = if (activeItem.enhanceLevel > 0) " +${activeItem.enhanceLevel}" else ""
                    val bonusStr = buildList {
                        if (activeItem.atkBonus > 0) add("+${activeItem.atkBonus + activeItem.enhanceLevel * if (slot == EquipSlot.WEAPON) 5 else 2} هجوم")
                        if (activeItem.defBonus > 0) add("+${activeItem.defBonus + activeItem.enhanceLevel * 2} دفاع")
                        if (activeItem.hpBonus > 0) add("+${activeItem.hpBonus + activeItem.enhanceLevel * 12} صحة")
                    }.joinToString(" • ")

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HudNight)
                                .border(1.5.dp, rarity.color, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(slotIcon(slot), contentDescription = slot.nameAr, tint = rarity.color, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeItem.nameAr}$plusText",
                                color = rarity.color,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${slot.nameAr} • ${rarity.nameAr} • $bonusStr",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                onEquipItem(activeItem)
                                selectedItem = activeItem.copy(isEquipped = !activeItem.isEquipped)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeItem.isEquipped) Color(0xFF475569) else SunGold,
                                contentColor = if (activeItem.isEquipped) TextPrimary else HudNight
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("equip_item_${activeItem.id}")
                        ) {
                            Text(
                                if (activeItem.isEquipped) stringResource(R.string.inv_unequip) else stringResource(R.string.inv_equip),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!activeItem.isEquipped) {
                            OutlinedButton(
                                onClick = {
                                    onSellItem(activeItem)
                                    selectedItem = null
                                },
                                border = BorderStroke(1.dp, CrimsonHp.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("sell_item_${activeItem.id}")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("${activeItem.value}", color = SunGold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // 3. Multi-Slot Classic RPG Bag Grid (5 columns × 4+ rows)
            val isDraggingEquipped = draggedItem != null && draggedItem?.isEquipped == true
            val bagBorderColor by animateColorAsState(
                targetValue = if (isDraggingEquipped && bagDropRect.contains(dragFingerRoot)) ArcaneCyan else Color(0x33FFFFFF),
                label = "bagBorder"
            )
            Surface(
                color = HudNight,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (isDraggingEquipped) 2.dp else 1.dp, bagBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onGloballyPositioned { bagDropRect = it.boundsInRoot() }
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp, start = 2.dp, end = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.inv_bag_count),
                            color = SunGold,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${bagItems.size} / $totalGridSlots",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(totalGridSlots) { index ->
                            val item = bagItems.getOrNull(index)
                            BagGridSlotCell(
                                item = item,
                                isSelected = item != null && selectedItem?.id == item.id,
                                isBeingDragged = item != null && draggedItem?.id == item.id,
                                onTap = {
                                    if (item != null) {
                                        if (selectedItem?.id == item.id) {
                                            // Double tap equips instantly!
                                            onEquipItem(item)
                                            selectedItem = item.copy(isEquipped = true)
                                        } else {
                                            selectedItem = item
                                        }
                                    }
                                },
                                onDragStart = { startItem, origin ->
                                    draggedItem = startItem
                                    dragFingerRoot = origin
                                    selectedItem = startItem
                                },
                                onDragDelta = { delta -> dragFingerRoot += delta },
                                onDragEnd = { finishDrag() }
                            )
                        }
                    }
                }
            }
        }

        // Floating dragged item preview following finger
        val ghost = draggedItem
        if (ghost != null) {
            val ghostRarity = ItemRarity.fromId(ghost.rarityId)
            val ghostSlot = EquipSlot.fromId(ghost.slotId)
            val relX = (dragFingerRoot.x - containerRootTopLeft.x - with(density) { 28.dp.toPx() }).roundToInt()
            val relY = (dragFingerRoot.y - containerRootTopLeft.y - with(density) { 28.dp.toPx() }).roundToInt()
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .absoluteOffset { IntOffset(relX, relY) }
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xEE182644))
                    .border(2.dp, ghostRarity.color, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(slotIcon(ghostSlot), contentDescription = ghost.nameAr, tint = ghostRarity.color, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun EquipSlotBox(
    slot: EquipSlot,
    item: InventoryItem?,
    isSelected: Boolean,
    isDropTarget: Boolean,
    isHovered: Boolean,
    onPositioned: (Rect) -> Unit,
    onTap: () -> Unit,
    onDragStart: (InventoryItem, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val rarity = item?.let { ItemRarity.fromId(it.rarityId) }
    val scale by animateFloatAsState(targetValue = if (isHovered) 1.12f else 1f, label = "slotScale")
    var cellTopLeft by remember { mutableStateOf(Offset.Zero) }

    val borderColor = when {
        isHovered -> SunGoldBright
        isDropTarget -> ArcaneCyan
        isSelected -> SunGoldBright
        rarity != null -> rarity.color.copy(alpha = 0.85f)
        else -> Color(0x40FFFFFF)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .scale(scale)
                .onGloballyPositioned {
                    val r = it.boundsInRoot()
                    cellTopLeft = r.topLeft
                    onPositioned(r)
                }
                .clip(RoundedCornerShape(14.dp))
                .background(if (item != null) HudSurfaceElevated else Color(0xFF0A1120))
                .border(if (isHovered || isDropTarget || isSelected) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(14.dp))
                .clickable(enabled = item != null, onClick = onTap)
                .pointerInput(item) {
                    if (item == null) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = { localPos -> onDragStart(item, cellTopLeft + localPos) },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd,
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount)
                        }
                    )
                }
                .testTag("equipped_slot_${slot.id}")
        ) {
            if (item != null && rarity != null) {
                Icon(slotIcon(slot), contentDescription = item.nameAr, tint = rarity.color, modifier = Modifier.size(28.dp))
                if (item.enhanceLevel > 0) {
                    Text(
                        text = "+${item.enhanceLevel}",
                        color = SunGoldBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 4.dp, top = 2.dp)
                    )
                }
            } else {
                Icon(slotIcon(slot), contentDescription = slot.nameAr, tint = Color(0x38CBD5E1), modifier = Modifier.size(24.dp))
            }
        }
        Text(
            text = slot.nameAr,
            color = if (item != null) TextSecondary else TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BagGridSlotCell(
    item: InventoryItem?,
    isSelected: Boolean,
    isBeingDragged: Boolean,
    onTap: () -> Unit,
    onDragStart: (InventoryItem, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val rarity = item?.let { ItemRarity.fromId(it.rarityId) }
    val slot = item?.let { EquipSlot.fromId(it.slotId) }
    var cellTopLeft by remember { mutableStateOf(Offset.Zero) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .aspectRatio(1f)
            .onGloballyPositioned { cellTopLeft = it.boundsInRoot().topLeft }
            .alpha(if (isBeingDragged) 0.35f else 1f)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (item != null) HudSurface else Color(0xFF0A1120)
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = when {
                    isSelected -> SunGoldBright
                    rarity != null -> rarity.color.copy(alpha = 0.78f)
                    else -> Color(0x24FFFFFF)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = item != null, onClick = onTap)
            .pointerInput(item) {
                if (item == null) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = { localPos -> onDragStart(item, cellTopLeft + localPos) },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    }
                )
            }
            .testTag(if (item != null) "bag_slot_item_${item.id}" else "bag_slot_empty")
    ) {
        if (item != null && rarity != null && slot != null) {
            // Subtle inner glow dot matching rarity
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(rarity.color.copy(alpha = 0.14f))
            )
            Icon(slotIcon(slot), contentDescription = item.nameAr, tint = rarity.color, modifier = Modifier.size(24.dp))
            if (item.enhanceLevel > 0) {
                Text(
                    text = "+${item.enhanceLevel}",
                    color = SunGoldBright,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 3.dp, top = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactHeroStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextMuted, fontSize = 9.sp)
    }
}
