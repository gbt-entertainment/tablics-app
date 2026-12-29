package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Timer
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.country.CountryHelper
import com.example.data.weather.WeatherUiState
import com.example.notification.LessonLiveTimerHelper
import com.example.ui.CardAuthUiState
import com.example.ui.CloudSyncState
import com.example.ui.NavTab
import com.example.ui.ScheduleViewModel
import com.example.ui.auth.CardPasswordDialog
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.CsvBackupDialog
import com.example.ui.components.McpChatGptSection
import com.example.ui.components.AdminBroadcastCard
import com.example.ui.components.BroadcastNotificationPermissionCard
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.QrShowDialog
import com.example.ui.localization.AppL10nAuth
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nCatalogsExtra
import com.example.ui.localization.AppL10nExtras2
import com.example.ui.localization.AppL10nOnboarding
import com.example.ui.localization.AppL10nSettings
import com.example.ui.localization.AppLanguage
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncSettingsScreen(
    viewModel: ScheduleViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lessons by viewModel.allLessons.collectAsState()
    val syncId by viewModel.syncId.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val language by viewModel.language.collectAsState()
    val selectedCountry by viewModel.selectedCountry.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val remindersOffset by viewModel.remindersOffset.collectAsState()
    val weatherState by viewModel.weatherState.collectAsState()
    val citySearchResults by viewModel.citySearchResults.collectAsState()
    val isSearchingCity by viewModel.isSearchingCity.collectAsState()
    val homeworkReminderEnabled by viewModel.homeworkReminderEnabled.collectAsState()
    val homeworkReminderHour by viewModel.homeworkReminderHour.collectAsState()
    val homeworkReminderMinute by viewModel.homeworkReminderMinute.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userSurname by viewModel.userSurname.collectAsState()
    val userGrade by viewModel.userGrade.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val activeShift by viewModel.activeShift.collectAsState()
    val templates by viewModel.allTemplates.collectAsState()
    val transferCode by viewModel.transferCode.collectAsState()
    val activeSkin by viewModel.currentSkin.collectAsState()
    val studentIdCardData by viewModel.studentIdCardData.collectAsState()
    val accountServerStatus by viewModel.accountServerStatus.collectAsState()
    val authUiState by viewModel.authUiState.collectAsState()
    val mcpUiState by viewModel.mcpUiState.collectAsState()
    val hasEphemeralMcpPassword by viewModel.hasEphemeralMcpPassword.collectAsState()
    val schoolEvents by viewModel.schoolEvents.collectAsState()

    DisposableEffect(Unit) {
        onDispose { viewModel.clearEphemeralMcpPassword() }
    }

    var showSkinShop by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var showCityPickerDialog by remember { mutableStateOf(false) }
    var inputSyncCode by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }

    fun copyToClipboard(text: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, AppL10nSettings.copiedToast(label, language), Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(syncState) {
        when (val st = syncState) {
            is CloudSyncState.Success -> {
                Toast.makeText(context, st.message, Toast.LENGTH_SHORT).show()
            }
            is CloudSyncState.Error -> {
                Toast.makeText(context, st.error, Toast.LENGTH_SHORT).show()
            }
            else -> {}
        }
    }

    if (showCityPickerDialog) {
        CityPickerDialog(
            hasLocationPermission = viewModel.weatherRepository.hasLocationPermission(),
            searchResults = citySearchResults,
            isSearching = isSearchingCity,
            onSearchQueryChange = { viewModel.searchWeatherCities(it) },
            onSelectCity = { viewModel.selectManualCity(it) },
            onUseGeolocation = { viewModel.onLocationPermissionGranted() },
            onDismiss = { showCityPickerDialog = false },
            language = language
        )
    }

    if (showCsvDialog) {
        CsvBackupDialog(
            viewModel = viewModel,
            language = language,
            onDismiss = { showCsvDialog = false }
        )
    }

    if (showQrDialog) {
        QrShowDialog(
            viewModel = viewModel,
            language = language,
            onDismiss = { showQrDialog = false }
        )
    }

    if (showScannerDialog) {
        QrScannerDialog(
            viewModel = viewModel,
            language = language,
            onDismiss = { showScannerDialog = false }
        )
    }

    if (showSkinShop) {
        com.example.ui.components.SkinShopDialog(
            viewModel = viewModel,
            onDismiss = { showSkinShop = false }
        )
    }

    if (showEditProfileDialog) {
        com.example.ui.components.EditStudentNameDialog(
            initialName = userName,
            initialSurname = userSurname,
            onSave = { first, last ->
                viewModel.updateStudentIdName(first, last)
                showEditProfileDialog = false
            },
            onDismiss = { showEditProfileDialog = false },
            language = language
        )
    }

    if (showPasswordDialog) {
        CardPasswordDialog(
            cardId = studentIdCardData.cardId,
            hasExistingPassword = viewModel.hasCardPasswordSet(),
            authUiState = authUiState,
            onCreatePassword = { newPwd ->
                viewModel.createPasswordForCurrentAccount(newPwd)
            },
            onChangePassword = { oldPwd, newPwd ->
                viewModel.changeAccountPassword(oldPwd, newPwd)
            },
            onDismiss = {
                viewModel.clearAuthUiState()
                showPasswordDialog = false
            },
            language = language
        )
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            shape = BubbleShapes.Card,
            title = { Text(AppL10nSettings.logoutConfirmTitle(language), fontWeight = FontWeight.Bold) },
            text = {
                Text(AppL10nSettings.logoutConfirmText(studentIdCardData.cardId, language))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        viewModel.logoutCardAccount()
                    },
                    shape = BubbleShapes.Pill,
                    modifier = Modifier.testTag("settings_confirm_logout_btn")
                ) {
                    Text(AppL10nSettings.logoutBtn(language))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sync_settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.selectTab(NavTab.TODAY) },
                    modifier = Modifier.testTag("settings_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = Strings.back(language),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = Strings.tabSettings(language),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // --- SCHOOL SHIFT (1-Я СМЕНА / 2-Я СМЕНА) ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card)
                    .testTag("school_shift_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = AppL10nSettings.studyShiftTitle(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nSettings.studyShiftSub(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = BubbleShapes.Pill,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = AppL10nCatalogs.shiftTitle(activeShift.id, language),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(com.example.data.SchoolShift.FIRST, com.example.data.SchoolShift.SECOND).forEach { shift ->
                            val isSelected = activeShift == shift
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (isSelected) null else bubbleGlowBorder(alpha = 0.24f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(BubbleShapes.Inner)
                                    .clickable { viewModel.setSchoolShift(shift) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = AppL10nCatalogs.shiftTitle(shift.id, language),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = AppL10nCatalogs.shiftSubtitle(shift.id, language),
                                        fontSize = 11.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SKIN SHOP SECTION ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(glowColor = activeSkin.primaryColor, elevation = 8.dp, glowAlpha = 0.18f)
                    .clip(BubbleShapes.Card)
                    .testTag("skin_shop_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(glowColor = activeSkin.primaryColor, alpha = 0.35f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = activeSkin.primaryColor.copy(alpha = 0.15f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = null,
                                        tint = activeSkin.primaryColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = AppL10nSettings.skinShopTitle(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nSettings.skinShopSub(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Rarity Badge of active skin
                        Surface(
                            shape = BubbleShapes.Pill,
                            color = activeSkin.rarity.containerColor,
                            border = BorderStroke(1.dp, activeSkin.rarity.badgeColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = AppL10nCatalogs.skinRarity(activeSkin.rarity, language).uppercase(),
                                color = activeSkin.rarity.textColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Current Active Skin preview
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = bubbleGlowBorder(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppL10nSettings.currentThemePrefix(AppL10nCatalogs.skinName(activeSkin.id, language), language),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = AppL10nCatalogsExtra.skinDesc(activeSkin.id, language),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = 54.dp, height = 28.dp)
                                    .clip(BubbleShapes.Pill)
                                    .background(activeSkin.getGradientBrush())
                            )
                        }
                    }

                    Button(
                        onClick = { showSkinShop = true },
                        shape = BubbleShapes.Pill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activeSkin.primaryColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("open_skin_shop_btn")
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppL10nSettings.openSkinShopBtn(language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // --- PROFILE & INITIAL SETUP SECTION ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.30f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val roleTitle = if (userRole == com.example.ui.UserRole.TEACHER) Strings.roleTeacher(language) else Strings.student(language)
                            val fullName = listOf(userName.trim(), userSurname.trim())
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                            val localizedCountry = AppL10nCatalogs.countryName(selectedCountry.code, language)
                            Text(
                                text = if (fullName.isNotBlank()) {
                                    if (userRole == com.example.ui.UserRole.TEACHER) AppL10nSettings.greetingTeacher(fullName, language)
                                    else AppL10nSettings.greetingStudent(fullName, language)
                                } else roleTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (userRole == com.example.ui.UserRole.TEACHER)
                                    AppL10nSettings.teacherProfileMeta(roleTitle, templates.size, selectedCountry.flag, localizedCountry, language)
                                else
                                    AppL10nSettings.studentProfileMeta(userGrade, templates.size, selectedCountry.flag, localizedCountry, language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Student ID Card Server Account summary pill
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = bubbleGlowBorder(alpha = 0.30f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = AppL10nSettings.cardIdLabelValue(studentIdCardData.cardId, language),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("settings_card_id_label")
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = accountServerStatus,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { copyToClipboard(studentIdCardData.cardId, AppL10nSettings.cardIdLabelShort(language)) },
                                modifier = Modifier.testTag("settings_copy_card_id_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = AppL10nSettings.copyCardIdCd(language),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.syncAccountToServer() },
                            shape = BubbleShapes.Pill,
                            enabled = syncState !is CloudSyncState.Loading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_sync_account_server_btn")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppL10nSettings.toServerBtn(language), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        FilledTonalButton(
                            onClick = { viewModel.pullAccountFromServer() },
                            shape = BubbleShapes.Pill,
                            enabled = syncState !is CloudSyncState.Loading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_pull_account_server_btn")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(AppL10nSettings.fromServerBtn(language), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            viewModel.clearAuthUiState()
                            showPasswordDialog = true
                        },
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_card_password_btn")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (viewModel.hasCardPasswordSet()) AppL10nSettings.changeAccountPwdBtn(language)
                            else AppL10nSettings.setCardIdPwdBtn(language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = { showEditProfileDialog = true },
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_edit_profile_name_btn")
                    ) {
                        Text(AppL10nSettings.editCardNameBtn(language), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.resetOnboarding() },
                            shape = BubbleShapes.Pill,
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(AppL10nSettings.resetSetupBtn(language), fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = { showLogoutConfirmDialog = true },
                            shape = BubbleShapes.Pill,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_logout_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nSettings.logoutBtn(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- COUNTRY OF RESIDENCE / WHERE DO YOU LIVE? ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = AppL10nOnboarding.whereDoYouLiveTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = BubbleShapes.Pill,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${selectedCountry.flag} ${AppL10nCatalogs.countryName(selectedCountry.code, language)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = AppL10nSettings.countryWeekImpact(
                            AppL10nCatalogs.countryDesc(selectedCountry.code, selectedCountry.hasSaturdaySchool, language),
                            language
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CountryHelper.allCountries.forEach { country ->
                            val isSelected = selectedCountry.code == country.code
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                                border = if (isSelected) null else bubbleGlowBorder(alpha = 0.24f),
                                modifier = Modifier
                                    .clip(BubbleShapes.Pill)
                                    .clickable { viewModel.setSelectedCountry(country.code) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = country.flag, fontSize = 14.sp)
                                    Text(
                                        text = AppL10nCatalogs.countryName(country.code, language),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 1: 3 LANGUAGES SELECTOR ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = Strings.language(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = BubbleShapes.Pill,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${language.flag} ${language.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = Strings.selectLanguage(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val isSelected = language == lang
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                                border = if (isSelected) null else bubbleGlowBorder(alpha = 0.24f),
                                modifier = Modifier
                                    .clip(BubbleShapes.Pill)
                                    .clickable { viewModel.setLanguage(lang) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = lang.flag, fontSize = 14.sp)
                                    Text(
                                        text = lang.displayName,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 2: QR-CODE SHARING ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card)
                    .testTag("qr_schedule_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = Strings.qrCodeTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = BubbleShapes.Pill,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = AppL10nSettings.qrInstantBadge(language),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = Strings.qrCodeSubtitle(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showQrDialog = true },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("show_qr_code_btn")
                        ) {
                            Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.showMyQr(language), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        FilledTonalButton(
                            onClick = { showScannerDialog = true },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scan_qr_code_btn")
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.scanQr(language), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // --- SECTION 3: 16-DIGIT TRANSFER CODE & OFFLINE SYNC ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.16f)
                    .clip(BubbleShapes.Card)
                    .testTag("transfer_code_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.30f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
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
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = AppL10nSettings.transferCodeTitle(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nSettings.transferCodeSub(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 16-character Code Display / Generation Card
                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = bubbleGlowBorder(alpha = 0.22f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = AppL10nSettings.yourTransferCodeLabel(language),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (transferCode.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = transferCode,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { copyToClipboard(transferCode, AppL10nSettings.transferCode16Label(language)) },
                                        modifier = Modifier.testTag("copy_transfer_code_btn")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = AppL10nAuth.copyIdCd(language))
                                    }
                                }
                            } else {
                                Text(
                                    text = AppL10nSettings.codeNotGeneratedYet(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.export16CharCode() },
                                    shape = BubbleShapes.Pill,
                                    enabled = syncState !is CloudSyncState.Loading,
                                    modifier = Modifier.weight(1f).testTag("generate_transfer_code_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (transferCode.isBlank()) AppL10nSettings.generateCodeBtn(language)
                                        else AppL10nSettings.refreshCodeBtn(language),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val backupStr = viewModel.getOfflineBackupString()
                                        copyToClipboard(backupStr, AppL10nSettings.offlineCodeLabel(language))
                                    },
                                    shape = BubbleShapes.Pill,
                                    modifier = Modifier.weight(1f).testTag("copy_offline_str_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppL10nSettings.offlineStringBtn(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Import by Code or Encrypted String
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = AppL10nSettings.importTransferTitle(language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = inputSyncCode,
                            onValueChange = { inputSyncCode = it.trim() },
                            placeholder = { Text(AppL10nSettings.importTransferPlaceholder(language), fontSize = 12.sp) },
                            shape = BubbleShapes.Pill,
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = clipboard.primaryClip
                                        if (clip != null && clip.itemCount > 0) {
                                            val text = clip.getItemAt(0).text?.toString() ?: ""
                                            if (text.isNotBlank()) {
                                                inputSyncCode = text.trim()
                                                Toast.makeText(context, AppL10nSettings.pastedToast(language), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.ContentPaste, contentDescription = AppL10nSettings.pasteCd(language), modifier = Modifier.size(18.dp))
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("input_transfer_code_field")
                        )

                        Button(
                            onClick = {
                                if (inputSyncCode.isNotBlank()) {
                                    viewModel.import16CharCode(inputSyncCode)
                                } else {
                                    Toast.makeText(context, AppL10nSettings.enterCodeOrOfflineToast(language), Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = BubbleShapes.Pill,
                            enabled = inputSyncCode.isNotBlank() && syncState !is CloudSyncState.Loading,
                            modifier = Modifier.fillMaxWidth().testTag("apply_transfer_code_btn")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppL10nSettings.transferToDeviceBtn(language), fontWeight = FontWeight.Bold)
                        }
                    }

                    // Sync State Banner
                    when (val state = syncState) {
                        is CloudSyncState.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(AppL10nSettings.transferringStatus(language), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is CloudSyncState.Success -> {
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = Color(0xFFDCFCE7),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✓ ${state.message}",
                                    color = Color(0xFF15803D),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        is CloudSyncState.Error -> {
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✕ ${state.error}",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        else -> {}
                    }
                }
            }
        }

        // --- SECTION 4: CSV & JSON BACKUP ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = AppL10nSettings.backupTitle(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nSettings.backupSub(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showCsvDialog = true },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nSettings.csvExportBtn(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        FilledTonalButton(
                            onClick = {
                                val json = viewModel.getExportJsonString()
                                copyToClipboard(json, AppL10nSettings.jsonBackupLabel(language))
                            },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nSettings.copyJsonBtn(language), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // --- SECTION 5: NOTIFICATIONS & REMINDERS ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BubbleShapes.Inner)
                            .clickable { viewModel.setNotificationsEnabled(!notificationsEnabled) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = Strings.notifications(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nSettings.notifLessonsSub(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { viewModel.setNotificationsEnabled(it) }
                        )
                    }

                    if (notificationsEnabled) {
                        Text(
                            text = AppL10nSettings.remindMinutesBeforeLabel(language),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )

                        val offsets = listOf(5, 10, 15, 30)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            offsets.forEach { offset ->
                                val isSelected = remindersOffset == offset
                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (isSelected) null else bubbleGlowBorder(alpha = 0.24f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(BubbleShapes.Pill)
                                        .clickable { viewModel.setRemindersOffset(offset) }
                                ) {
                                    Text(
                                        text = AppL10nSettings.minutesShort(offset, language),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.triggerTestNotification() },
                            shape = BubbleShapes.Pill,
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppL10nSettings.testNotifBtn(language), fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // --- SECTION 5.5: HOMEWORK REMINDER (D/Z) ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card)
                    .testTag("homework_reminder_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BubbleShapes.Inner)
                            .clickable { viewModel.setHomeworkReminderEnabled(!homeworkReminderEnabled) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Assignment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = AppL10nSettings.hwReminderTitle(language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppL10nSettings.hwReminderSub(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = homeworkReminderEnabled,
                            onCheckedChange = { viewModel.setHomeworkReminderEnabled(it) }
                        )
                    }

                    if (homeworkReminderEnabled) {
                        val formattedTime = String.format("%02d:%02d", homeworkReminderHour, homeworkReminderMinute)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppL10nSettings.reminderTimeLabel(language),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = BubbleShapes.Pill,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "⏰ $formattedTime",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Presets row: 16:00, 18:00, 19:30, 20:00, 21:00
                        val timePresets = listOf(
                            Pair(16, 0) to "16:00",
                            Pair(18, 0) to "18:00",
                            Pair(19, 30) to "19:30",
                            Pair(20, 0) to "20:00",
                            Pair(21, 0) to "21:00"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            timePresets.forEach { (time, label) ->
                                val isSelected = homeworkReminderHour == time.first && homeworkReminderMinute == time.second
                                Surface(
                                    shape = BubbleShapes.Pill,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (isSelected) null else bubbleGlowBorder(alpha = 0.24f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(BubbleShapes.Pill)
                                        .clickable { viewModel.setHomeworkReminderTime(time.first, time.second) }
                                ) {
                                    Text(
                                        text = label,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    android.app.TimePickerDialog(
                                        context,
                                        { _, h, m -> viewModel.setHomeworkReminderTime(h, m) },
                                        homeworkReminderHour,
                                        homeworkReminderMinute,
                                        true
                                    ).show()
                                },
                                shape = BubbleShapes.Pill,
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(AppL10nSettings.otherTimeBtn(language), fontSize = 12.sp)
                            }

                            FilledTonalButton(
                                onClick = { viewModel.triggerHomeworkTestNotification() },
                                shape = BubbleShapes.Pill,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(AppL10nSettings.testHwPushBtn(language), fontSize = 12.sp)
                            }
                        }

                        Text(
                            text = AppL10nSettings.hwAutoResetTip(language),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }



        // --- SECTION 5.6: NOW BAR & ONGOING PILL TIMER (ALWAYS ENABLED AUTOMATICALLY) ---
        item {
            val canPromoteLiveUpdates = remember {
                LessonLiveTimerHelper.canPostPromotedNotifications(context)
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.16f)
                    .clip(BubbleShapes.Card)
                    .testTag("live_lesson_bar_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppL10nSettings.nowBarTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppL10nSettings.nowBarSub(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = BubbleShapes.Inner,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = AppL10nSettings.nowBarPillBullet(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = AppL10nSettings.nowBarLockBullet(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= 36 && !canPromoteLiveUpdates) {
                        OutlinedButton(
                            onClick = { LessonLiveTimerHelper.openPromotedSettings(context) },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_promoted_settings_btn")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nSettings.allowLiveUpdatesBtn(language), fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.triggerTestLiveBar()
                                Toast.makeText(context, AppL10nSettings.testNowBarStartedToast(language), Toast.LENGTH_SHORT).show()
                            },
                            shape = BubbleShapes.Pill,
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_live_bar_btn")
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(AppL10nSettings.testNowBarBtn(language), fontSize = 12.sp)
                        }

                        FilledTonalButton(
                            onClick = {
                                viewModel.stopLiveBar()
                                Toast.makeText(context, AppL10nSettings.timerHiddenToast(language), Toast.LENGTH_SHORT).show()
                            },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stop_live_bar_btn")
                        ) {
                            Text(AppL10nExtras2.hideBtn(language), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // --- SECTION 5.7: WEATHER & LOCATION ---
        item {
            val currentWeatherSummary = when (val ws = weatherState) {
                is WeatherUiState.Ready -> {
                    val sign = if (ws.weather.temperatureC > 0) "+" else ""
                    "${ws.weather.emoji} ${ws.weather.cityName}: $sign${ws.weather.temperatureC}°"
                }
                is WeatherUiState.Loading -> AppL10nSettings.weatherUpdating(language)
                else -> AppL10nSettings.cityNotSelected(language)
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.16f)
                    .clip(BubbleShapes.Card)
                    .testTag("weather_location_settings_card"),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = AppL10nSettings.weatherLocationTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentWeatherSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { showCityPickerDialog = true },
                        shape = BubbleShapes.Pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_change_city_btn")
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(AppL10nSettings.chooseCityOrGeoBtn(language), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // --- SECTION 6: CHATGPT & MCP INTEGRATION (Asia/Baku) ---
        item {
            McpChatGptSection(
                cardId = studentIdCardData.cardId,
                hasAccountPassword = viewModel.hasCardPasswordSet(),
                hasSessionPassword = hasEphemeralMcpPassword,
                mcpUrl = viewModel.mcpEndpointUrl(),
                mcpState = mcpUiState,
                schoolEvents = schoolEvents,
                onGenerateLinkCode = { pwd, label -> viewModel.generateMcpLinkCode(pwd, label) },
                onGenerateDirectToken = { pwd, label -> viewModel.generateMcpDirectToken(pwd, label) },
                onLoadTokens = { pwd -> viewModel.loadMcpTokens(pwd) },
                onRevokeToken = { id, all -> viewModel.revokeMcpTokenWithSession(id, all) },
                onClearSecret = { viewModel.clearMcpTransientSecret() },
                onAddSchoolEvent = { ev -> viewModel.addSchoolEvent(ev) },
                onDeleteSchoolEvent = { id -> viewModel.deleteSchoolEvent(id) },
                language = language
            )
        }

        // --- SECTION 7: THEME SELECTION ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(alpha = 0.28f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = AppL10nSettings.themeAppearanceTitle(language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val isSelected = themeMode == mode
                            Surface(
                                shape = BubbleShapes.Inner,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = if (isSelected) null else bubbleGlowBorder(alpha = 0.24f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(BubbleShapes.Inner)
                                    .clickable { viewModel.setThemeMode(mode) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            ThemeMode.LIGHT -> Icons.Default.LightMode
                                            ThemeMode.DARK -> Icons.Default.DarkMode
                                            ThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when (mode) {
                                            ThemeMode.LIGHT -> AppL10nSettings.themeLight(language)
                                            ThemeMode.DARK -> AppL10nSettings.themeDark(language)
                                            ThemeMode.SYSTEM -> AppL10nSettings.themeSystem(language)
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BroadcastNotificationPermissionCard()
        }

        item {
            AdminBroadcastCard(cardId = studentIdCardData.cardId)
        }

        // --- SECTION 8: DANGER ZONE (CLEAR ALL) ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .bubbleGlow(glowColor = MaterialTheme.colorScheme.error, elevation = 8.dp, glowAlpha = 0.14f)
                    .clip(BubbleShapes.Card),
                shape = BubbleShapes.Card,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = bubbleGlowBorder(glowColor = MaterialTheme.colorScheme.error, alpha = 0.35f),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = AppL10nSettings.clearAllTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Text(
                        text = AppL10nSettings.clearAllWarning(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        shape = BubbleShapes.Pill,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(AppL10nSettings.clearAllDataBtn(language), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // Clear Confirmation Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = BubbleShapes.Card,
            title = { Text(AppL10nSettings.clearDialogTitle(language)) },
            text = { Text(AppL10nSettings.clearDialogText(language)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllSchedule()
                        showClearDialog = false
                        Toast.makeText(context, AppL10nSettings.scheduleClearedToast(language), Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(AppL10nSettings.yesDeleteAllBtn(language), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(Strings.cancel(language))
                }
            }
        )
    }
}
