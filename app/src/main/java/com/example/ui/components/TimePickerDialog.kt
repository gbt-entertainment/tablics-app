package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.example.data.SchoolShift
import com.example.ui.localization.AppL10nDialogsUi2
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes

@Composable
fun ExpressiveTimePickerDialog(
    title: String,
    initialTime: String, // "HH:mm"
    bellOffsetMinutes: Int = 0,
    language: AppLanguage = Strings.currentLanguage(LocalContext.current),
    onTimeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialParts = initialTime.split(":")
    var selectedHour by remember {
        mutableIntStateOf(initialParts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8)
    }
    var selectedMinute by remember {
        mutableIntStateOf(initialParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = BubbleShapes.Card,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Display Large Digital Clock
                Surface(
                    shape = BubbleShapes.Inner,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d", selectedHour),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = " : ",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%02d", selectedMinute),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Hour and Minute Selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Hours
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            AppL10nDialogsUi2.hoursLabel(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    selectedHour = if (selectedHour <= 0) 23 else selectedHour - 1
                                },
                                modifier = Modifier.testTag("time_picker_hour_minus")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = AppL10nDialogsUi2.hoursLessCd(language))
                            }
                            Text(
                                text = String.format(Locale.getDefault(), "%02d", selectedHour),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = {
                                    selectedHour = if (selectedHour >= 23) 0 else selectedHour + 1
                                },
                                modifier = Modifier.testTag("time_picker_hour_plus")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = AppL10nDialogsUi2.hoursMoreCd(language))
                            }
                        }
                    }

                    // Minutes
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            AppL10nDialogsUi2.minutesLabel(language),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    selectedMinute = if (selectedMinute <= 4) 55 else selectedMinute - 5
                                },
                                modifier = Modifier.testTag("time_picker_min_minus")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = AppL10nDialogsUi2.minutesLessCd(language))
                            }
                            Text(
                                text = String.format(Locale.getDefault(), "%02d", selectedMinute),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = {
                                    selectedMinute = if (selectedMinute >= 55) 0 else selectedMinute + 5
                                },
                                modifier = Modifier.testTag("time_picker_min_plus")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = AppL10nDialogsUi2.minutesMoreCd(language))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val firstShiftPresets = remember(bellOffsetMinutes) {
                    listOf("08:30", "09:25", "10:25", "11:25", "12:20").map {
                        SchoolShift.shiftTime(it, bellOffsetMinutes)
                    }
                }
                val secondShiftPresets = remember(bellOffsetMinutes) {
                    listOf("13:30", "14:25", "15:20", "16:20", "17:15").map {
                        SchoolShift.shiftTime(it, bellOffsetMinutes)
                    }
                }

                // Quick Presets
                Text(
                    AppL10nDialogsUi2.firstShiftMorningPreset(language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    firstShiftPresets.forEach { preset ->
                        val parts = preset.split(":")
                        val h = parts[0].toInt()
                        val m = parts[1].toInt()
                        val isSelected = selectedHour == h && selectedMinute == m

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(BubbleShapes.Pill)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    selectedHour = h
                                    selectedMinute = m
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    AppL10nDialogsUi2.secondShiftDayPreset(language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    secondShiftPresets.forEach { preset ->
                        val parts = preset.split(":")
                        val h = parts[0].toInt()
                        val m = parts[1].toInt()
                        val isSelected = selectedHour == h && selectedMinute == m

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(BubbleShapes.Pill)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    selectedHour = h
                                    selectedMinute = m
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val formatted = String.format(
                        Locale.getDefault(),
                        "%02d:%02d",
                        selectedHour,
                        selectedMinute
                    )
                    onTimeSelected(formatted)
                },
                shape = BubbleShapes.Pill,
                modifier = Modifier.testTag("time_picker_confirm")
            ) {
                Text(AppL10nDialogsUi2.selectBtn(language))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("time_picker_cancel")
            ) {
                Text(Strings.cancel(language))
            }
        }
    )
}
