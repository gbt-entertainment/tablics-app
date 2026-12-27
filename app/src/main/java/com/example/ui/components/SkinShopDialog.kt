package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.ScheduleViewModel
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nCatalogsExtra
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nDialogsExtra
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.AppSkin
import com.example.ui.theme.AppSkins
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.SkinRarity
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

@Composable
fun SkinShopDialog(
    viewModel: ScheduleViewModel,
    onDismiss: () -> Unit,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current)
) {
    val context = LocalContext.current
    val balance by viewModel.tabCoinBalance.collectAsState()
    val activeSkin by viewModel.currentSkin.collectAsState()
    val purchasedSkins by viewModel.purchasedSkinIds.collectAsState()

    var selectedRarityFilter by remember { mutableStateOf<SkinRarity?>(null) }

    val filteredSkins = remember(selectedRarityFilter) {
        if (selectedRarityFilter == null) {
            AppSkins.ALL_SKINS
        } else {
            AppSkins.ALL_SKINS.filter { it.rarity == selectedRarityFilter }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = BubbleShapes.Card,
            color = MaterialTheme.colorScheme.surface,
            border = bubbleGlowBorder(),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
                .bubbleGlow(shape = BubbleShapes.Card)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header: Title & Close & Balance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = AppL10nDialogsExtra.skinShopTitle(language),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = AppL10nDialogsExtra.skinShopSubtitle(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = AppL10nDialogs.closeBtn(language))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Balance Capsule
                Surface(
                    shape = BubbleShapes.Inner,
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppL10nDialogsExtra.yourBalanceLabel(language),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF92400E)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_tabcoin),
                                contentDescription = "TabCoin",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$balance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF78350F)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Rarity Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedRarityFilter == null,
                            onClick = { selectedRarityFilter = null },
                            label = { Text(AppL10nDialogsExtra.allFilterLabel(AppSkins.ALL_SKINS.size, language), fontSize = 12.sp) }
                        )
                    }
                    items(SkinRarity.entries.toTypedArray()) { rarity ->
                        val count = AppSkins.ALL_SKINS.count { it.rarity == rarity }
                        if (count > 0) {
                            val isSelected = selectedRarityFilter == rarity
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedRarityFilter = if (isSelected) null else rarity },
                                label = {
                                    Text(
                                        text = "${AppL10nCatalogs.skinRarity(rarity, language)} ($count)",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = rarity.containerColor,
                                    selectedLabelColor = rarity.textColor
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Skins list
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    items(filteredSkins, key = { it.id }) { skin ->
                        val isEquipped = activeSkin.id == skin.id
                        val isOwned = purchasedSkins.contains(skin.id) || skin.priceCoins <= 0
                        val canAfford = balance >= skin.priceCoins
                        val locSkinName = AppL10nCatalogs.skinName(skin.id, language)

                        SkinCard(
                            skin = skin,
                            language = language,
                            isEquipped = isEquipped,
                            isOwned = isOwned,
                            canAfford = canAfford,
                            onEquip = {
                                viewModel.equipSkin(skin)
                                Toast.makeText(context, AppL10nDialogsExtra.skinAppliedToast(locSkinName, language), Toast.LENGTH_SHORT).show()
                            },
                            onBuy = {
                                val success = viewModel.buySkin(skin)
                                if (success) {
                                    Toast.makeText(context, AppL10nDialogsExtra.skinBoughtToast(locSkinName, language), Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, AppL10nDialogsExtra.notEnoughCoinsToast(language), Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinCard(
    skin: AppSkin,
    language: AppLanguage,
    isEquipped: Boolean,
    isOwned: Boolean,
    canAfford: Boolean,
    onEquip: () -> Unit,
    onBuy: () -> Unit
) {
    val borderColor = if (isEquipped) {
        skin.primaryColor
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    Card(
        shape = BubbleShapes.Inner,
        colors = CardDefaults.cardColors(
            containerColor = if (isEquipped) skin.primaryColor.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (isEquipped) 2.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isEquipped) 4.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bubbleGlow(
                shape = BubbleShapes.Inner,
                glowColor = if (isEquipped) skin.primaryColor else MaterialTheme.colorScheme.primary,
                elevation = if (isEquipped) 10.dp else 4.dp
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Top Row: Rarity Badge & Equipped Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rarity Tag
                Surface(
                    shape = BubbleShapes.Pill,
                    color = skin.rarity.containerColor,
                    border = BorderStroke(1.dp, skin.rarity.badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = AppL10nCatalogs.skinRarity(skin.rarity, language).uppercase(),
                        color = skin.rarity.textColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (isEquipped) {
                    Surface(
                        shape = BubbleShapes.Pill,
                        color = skin.primaryColor
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = AppL10nDialogsExtra.equippedBadge(language),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Middle: Name & Gradient Preview Swatch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppL10nCatalogs.skinName(skin.id, language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppL10nCatalogsExtra.skinDesc(skin.id, language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Color Swatches Pill
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 32.dp)
                        .clip(BubbleShapes.Pill)
                        .background(skin.getGradientBrush())
                        .border(1.dp, Color.White.copy(alpha = 0.4f), BubbleShapes.Pill)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Button
            if (isEquipped) {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    shape = BubbleShapes.Pill,
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(AppL10nDialogsExtra.currentThemeActive(language), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            } else if (isOwned) {
                Button(
                    onClick = onEquip,
                    shape = BubbleShapes.Pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = skin.primaryColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(AppL10nDialogsExtra.applySkinBtn(language), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onBuy,
                    shape = BubbleShapes.Pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) skin.primaryColor else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (canAfford) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_tabcoin),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppL10nDialogsExtra.buyForCoins(skin.priceCoins, language),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
