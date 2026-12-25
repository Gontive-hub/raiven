package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HeroSave
import com.example.game.HeroClass
import com.example.game.ZoneId
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudNight
import com.example.ui.theme.HudNightGlass
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun classPortraitRes(heroClass: HeroClass): Int = when (heroClass) {
    HeroClass.FIGHTER -> R.drawable.img_class_fighter_1798042573782
    HeroClass.HUNTER -> R.drawable.img_class_hunter_1798042575090
    HeroClass.CLERIC -> R.drawable.img_class_cleric_1798042573860
}

@Composable
fun MainMenuOverlay(
    savedHeroes: List<HeroSave>,
    onContinueHero: (HeroSave) -> Unit,
    onCreateHeroClick: () -> Unit,
    onDeleteHero: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x660A1324),
                        Color(0x550E172A),
                        Color(0xD90E172A)
                    )
                )
            )
    ) {
        // Subtle banner atmosphere blended behind title on tall screens
        Image(
            painter = painterResource(id = R.drawable.img_menu_banner_1798042573730),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            alpha = 0.28f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Title Emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HudNightGlass,
                    border = BorderStroke(1.dp, ArcaneCyan.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = ArcaneCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ثلاثية الأبعاد • أوفلاين بالكامل",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcaneCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = SunGoldBright
                )
                Text(
                    text = stringResource(R.string.game_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }

            // Center/Bottom panel: saved heroes or CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (savedHeroes.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.saved_heroes_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = SunGold,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((savedHeroes.size * 84).coerceAtMost(210).dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(savedHeroes, key = { it.id }) { hero ->
                            val heroClass = HeroClass.fromId(hero.heroClassId)
                            val zone = ZoneId.fromId(hero.currentZoneId)
                            SavedHeroCard(
                                hero = hero,
                                heroClass = heroClass,
                                zoneName = zone.nameAr,
                                onPlay = { onContinueHero(hero) },
                                onDelete = { onDeleteHero(hero.id) }
                            )
                        }
                    }
                } else {
                    Surface(
                        color = HudNightGlass,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, HudBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = SunGold,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "ابدأ مغامرتك في قرية رومينا",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "اختر فئتك، قاتل الوحوش، طوّر أسلحتك، واهزم التنين القرمزي بدون إنترنت.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Primary Buttons
                if (savedHeroes.isNotEmpty()) {
                    Button(
                        onClick = { onContinueHero(savedHeroes.first()) },
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.btn_continue_adventure)} (${savedHeroes.first().name})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    OutlinedButton(
                        onClick = onCreateHeroClick,
                        border = BorderStroke(1.5.dp, ArcaneCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("new_hero_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = ArcaneCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_new_hero),
                            style = MaterialTheme.typography.titleMedium,
                            color = ArcaneCyan
                        )
                    }
                } else {
                    Button(
                        onClick = onCreateHeroClick,
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("start_new_hero_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_new_hero),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedHeroCard(
    hero: HeroSave,
    heroClass: HeroClass,
    zoneName: String,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = HudNightGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, heroClass.accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("saved_hero_card_${hero.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = classPortraitRes(heroClass)),
                contentDescription = heroClass.nameAr,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(2.dp, heroClass.accentColor, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hero.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${heroClass.nameAr} • مستوى ${hero.level} • $zoneName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("${hero.gold}", color = SunGold, style = MaterialTheme.typography.labelLarge)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_hero_${hero.id}")
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.msg_delete_hero),
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CreateHeroOverlay(
    onBack: () -> Unit,
    onConfirmCreate: (String, HeroClass) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var nameText by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf(HeroClass.FIGHTER) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE80C1425))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("create_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                        tint = TextPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.select_class_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = SunGoldBright
                )
            }

            // Class Portrait Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroClass.entries.forEach { heroClass ->
                    val isSelected = selectedClass == heroClass
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) HudSurfaceElevated else HudSurface
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) heroClass.accentColor else Color(0x33FFFFFF)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedClass = heroClass }
                            .testTag("select_class_${heroClass.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = classPortraitRes(heroClass)),
                                contentDescription = heroClass.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(2.dp, heroClass.accentColor, RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = heroClass.nameAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) heroClass.accentColor else TextPrimary
                            )
                            Text(
                                text = heroClass.titleAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Selected Class Detail & Stats
            Surface(
                color = HudSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, selectedClass.accentColor.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${selectedClass.nameAr} — ${selectedClass.titleAr}",
                        style = MaterialTheme.typography.titleLarge,
                        color = selectedClass.accentColor
                    )
                    Text(
                        text = selectedClass.descAr,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatBadge("الصحة", "${selectedClass.baseHp}", Color(0xFFE74C5E))
                        StatBadge("الطاقة", "${selectedClass.baseMp}", ArcaneCyan)
                        StatBadge("الهجوم", "${selectedClass.baseAtk}", SunGold)
                        StatBadge("الدفاع", "${selectedClass.baseDef}", Color(0xFF4ADE80))
                    }
                }
            }

            // Hero Name Input
            OutlinedTextField(
                value = nameText,
                onValueChange = { if (it.length <= 18) nameText = it },
                label = { Text(stringResource(R.string.hero_name_label)) },
                placeholder = { Text(stringResource(R.string.hero_name_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SunGold,
                    unfocusedBorderColor = HudBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = HudSurface,
                    unfocusedContainerColor = HudSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .testTag("hero_name_input")
            )

            Button(
                onClick = { onConfirmCreate(nameText, selectedClass) },
                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(56.dp)
                    .testTag("confirm_create_hero_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_start_game),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
