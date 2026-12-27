package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LessonTemplate
import com.example.data.country.CountryHelper
import com.example.data.country.CountryInfo
import com.example.ui.ScheduleViewModel
import com.example.ui.UserRole
import com.example.ui.auth.AuthModeToggleHeader
import com.example.ui.auth.CardIdLoginPane
import com.example.ui.auth.LoginEmailVerificationStep
import com.example.ui.auth.RegistrationIdCardPasswordStep
import com.example.ui.components.CityPickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import com.example.ui.localization.AppL10nAuthAi
import com.example.ui.localization.AppL10nCatalogs
import com.example.ui.localization.AppL10nDialogs
import com.example.ui.localization.AppL10nOnboarding
import com.example.ui.localization.Strings
import com.example.ui.theme.BubbleShapes
import com.example.ui.theme.LessonThemeHelper
import com.example.ui.theme.bubbleGlow
import com.example.ui.theme.bubbleGlowBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    viewModel: ScheduleViewModel,
    startInLoginMode: Boolean = false,
    onFinished: () -> Unit
) {
    val language by viewModel.language.collectAsState()
    val studentIdCardData by viewModel.studentIdCardData.collectAsState()
    val authUiState by viewModel.authUiState.collectAsState()
    val emailVerificationState by viewModel.emailVerificationState.collectAsState()
    val pendingLoginVerification by viewModel.pendingLoginVerification.collectAsState()

    var isLoginMode by remember(startInLoginMode) { mutableStateOf(startInLoginMode) }

    // Steps:
    // 1 = Role selection ("Выберите кто вы": Ученик / Учитель)
    // 2 = Name & Surname input ("Как вас зовут?")
    // 3 = Country of residence ("Где ты живёшь?")
    // 4 = Teacher flow: "Какие уроки вы преподаёте?"
    // 5 = Student flow: "В каком ты классе?"
    // 6 = Student templates prompt
    // 7 = Student custom templates
    // 8 = Weather & Geolocation
    // 9 = Issue Student ID Card + set account password & save to server
    var step by remember { mutableIntStateOf(1) }
    var selectedRole by remember { mutableStateOf(UserRole.STUDENT) }
    var enteredName by remember { mutableStateOf("") }
    var enteredSurname by remember { mutableStateOf("") }
    var isNameError by remember { mutableStateOf(false) }

    // Country of residence
    var selectedCountry by remember { mutableStateOf(CountryHelper.allCountries[0]) }

    // Student grade
    var selectedGrade by remember { mutableIntStateOf(5) }

    // Teacher subjects
    val initialTeacherSubjects = remember(language) {
        AppL10nOnboarding.teacherSubjects(language)
    }
    val customTeacherSubjects = remember { mutableStateListOf<String>() }
    val teacherSubjectList = customTeacherSubjects + initialTeacherSubjects
    val selectedTeacherSubjects = remember { mutableStateListOf<String>() }
    var customSubjectName by remember { mutableStateOf("") }

    // Custom templates for student step 7
    val customTemplates = remember { mutableStateListOf<LessonTemplate>() }
    var newSubject by remember { mutableStateOf("") }
    var newTeacher by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf("Урок") }
    var selectedColor by remember { mutableStateOf(LessonThemeHelper.availableColors[0]) }
    var selectedIcon by remember { mutableStateOf(LessonThemeHelper.availableIcons[0].id) }
    var showCityPickerDialog by remember { mutableStateOf(false) }

    val citySearchResults by viewModel.citySearchResults.collectAsState()
    val isSearchingCity by viewModel.isSearchingCity.collectAsState()

    val idCardPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updateStudentIdPhoto(uri)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onLocationPermissionGranted()
            step = if (selectedRole == UserRole.TEACHER) 4 else 5
        } else {
            showCityPickerDialog = true
        }
    }

    BackHandler(enabled = isLoginMode && pendingLoginVerification != null) {
        viewModel.cancelPendingLoginVerification()
    }

    BackHandler(enabled = !isLoginMode && step > 1) {
        step = when (step) {
            2 -> 1
            3 -> 2
            8 -> 3
            4, 5 -> 8
            6 -> 5
            7 -> 6
            9 -> if (selectedRole == UserRole.TEACHER) 4 else 6
            else -> 1
        }
    }

    if (showCityPickerDialog) {
        CityPickerDialog(
            hasLocationPermission = viewModel.weatherRepository.hasLocationPermission(),
            searchResults = citySearchResults,
            isSearching = isSearchingCity,
            onSearchQueryChange = { viewModel.searchWeatherCities(it) },
            onSelectCity = { city ->
                viewModel.selectManualCity(city)
                step = if (selectedRole == UserRole.TEACHER) 4 else 5
            },
            onUseGeolocation = {
                viewModel.onLocationPermissionGranted()
                step = if (selectedRole == UserRole.TEACHER) 4 else 5
            },
            onDismiss = { showCityPickerDialog = false },
            language = language
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 22.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if ((isLoginMode && pendingLoginVerification == null) || (!isLoginMode && step == 1)) {
            AuthModeToggleHeader(
                isLoginMode = isLoginMode,
                onSelectMode = { loginSelected ->
                    viewModel.cancelPendingLoginVerification()
                    if (!loginSelected) {
                        viewModel.startNewAccountSignup()
                        step = 1
                    }
                    isLoginMode = loginSelected
                },
                language = language
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (isLoginMode) {
            val pending = pendingLoginVerification
            if (pending != null) {
                LoginEmailVerificationStep(
                    pending = pending,
                    state = emailVerificationState,
                    onEmailChange = { viewModel.updateVerificationEmail(it) },
                    onCodeChange = { viewModel.updateVerificationCode(it) },
                    onSendCode = { viewModel.sendEmailVerificationCode() },
                    onVerifyCode = { viewModel.verifyEmailCode(onVerifiedForLogin = onFinished) },
                    onSkipLegacy = { viewModel.skipLegacyEmailVerification(onSuccess = onFinished) },
                    onBack = { viewModel.cancelPendingLoginVerification() },
                    language = language,
                    modifier = Modifier.weight(1f)
                )
            } else {
                CardIdLoginPane(
                    authUiState = authUiState,
                    onSubmitLogin = { cardId, password ->
                        viewModel.loginWithCardId(
                            rawCardId = cardId,
                            password = password
                        )
                    },
                    onSwitchToRegister = {
                        viewModel.startNewAccountSignup()
                        step = 1
                        isLoginMode = false
                    },
                    onClearError = { viewModel.clearAuthUiState() },
                    language = language,
                    modifier = Modifier.weight(1f)
                )
            }
            return@Column
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                    slideOutHorizontally { width -> -width } + fadeOut()
                )
            },
            label = "RegistrationSteps",
            modifier = Modifier.weight(1f)
        ) { currentStep ->
            when (currentStep) {
                // --- STEP 1: Выберите кто вы (Учитель / Ученик) ---
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("🎓", fontSize = 38.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = Strings.selectWhoYouAre(language),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = Strings.selectRoleSubtitle(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(36.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Student Card
                            val isStudent = selectedRole == UserRole.STUDENT
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(130.dp)
                                    .bubbleGlow(shape = BubbleShapes.Card, elevation = 8.dp, glowAlpha = if (isStudent) 0.28f else 0.12f)
                                    .clip(BubbleShapes.Card)
                                    .clickable { selectedRole = UserRole.STUDENT }
                                    .border(
                                        width = if (isStudent) 2.5.dp else 1.dp,
                                        color = if (isStudent) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = BubbleShapes.Card
                                    )
                                    .testTag("role_student_btn"),
                                shape = BubbleShapes.Card,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isStudent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.School,
                                        contentDescription = null,
                                        tint = if (isStudent) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = Strings.student(language),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isStudent) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Teacher Card
                            val isTeacher = selectedRole == UserRole.TEACHER
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(130.dp)
                                    .bubbleGlow(shape = BubbleShapes.Card, elevation = 8.dp, glowAlpha = if (isTeacher) 0.28f else 0.12f)
                                    .clip(BubbleShapes.Card)
                                    .clickable { selectedRole = UserRole.TEACHER }
                                    .border(
                                        width = if (isTeacher) 2.5.dp else 1.dp,
                                        color = if (isTeacher) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        shape = BubbleShapes.Card
                                    )
                                    .testTag("role_teacher_btn"),
                                shape = BubbleShapes.Card,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isTeacher) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (isTeacher) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = Strings.roleTeacher(language),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isTeacher) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(40.dp))

                        Button(
                            onClick = { step = 2 },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("registration_step1_next_btn")
                        ) {
                            Text(Strings.next(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = {
                                viewModel.clearAuthUiState()
                                isLoginMode = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("registration_step1_login_btn")
                        ) {
                            Text(
                                text = AppL10nOnboarding.alreadyHasCardIdLogin(language),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // --- STEP 2: Как вас зовут? ---
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Stars,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = Strings.whatIsYourName(language),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = if (selectedRole == UserRole.TEACHER)
                                AppL10nOnboarding.teacherNameSub(language)
                            else
                                AppL10nOnboarding.studentNameSub(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(30.dp))

                        OutlinedTextField(
                            value = enteredName,
                            onValueChange = {
                                enteredName = it
                                if (it.isNotBlank()) isNameError = false
                            },
                            label = { Text(AppL10nAuthAi.firstNameLabel(language)) },
                            placeholder = {
                                Text(
                                    if (selectedRole == UserRole.TEACHER) AppL10nOnboarding.teacherNamePlaceholder(language)
                                    else AppL10nOnboarding.studentNamePlaceholder(language)
                                )
                            },
                            singleLine = true,
                            isError = isNameError && enteredName.trim().isBlank(),
                            supportingText = {
                                if (isNameError && enteredName.trim().isBlank()) {
                                    Text(
                                        text = Strings.nameRequiredError(language),
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_name_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = enteredSurname,
                            onValueChange = { enteredSurname = it },
                            label = { Text(AppL10nOnboarding.surnameForCardLabel(language)) },
                            placeholder = {
                                Text(
                                    if (selectedRole == UserRole.TEACHER) AppL10nOnboarding.teacherSurnamePlaceholder(language)
                                    else AppL10nOnboarding.studentSurnamePlaceholder(language)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_surname_input")
                        )

                        Spacer(modifier = Modifier.height(26.dp))

                        Button(
                            onClick = {
                                if (enteredName.trim().isBlank()) {
                                    isNameError = true
                                } else {
                                    isNameError = false
                                    step = 3 // Go to "Где ты живёшь?" (Country selection)
                                }
                            },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_step2_next_btn")
                        ) {
                            Text(Strings.next(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        TextButton(
                            onClick = { step = 1 }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.selectWhoYouAre(language))
                        }
                    }
                }

                // --- STEP 3: "Где ты живёшь?" (Выбор страны) ---
                3 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = AppL10nOnboarding.whereDoYouLiveTitle(language),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = AppL10nOnboarding.whereDoYouLiveSub(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Selected Country Info Banner
                        Surface(
                            shape = BubbleShapes.Card,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            border = bubbleGlowBorder(alpha = 0.3f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = selectedCountry.flag, fontSize = 24.sp)
                                Column {
                                    val localizedCountryName = AppL10nCatalogs.countryName(selectedCountry.code, language)
                                    val localizedCountryDesc = AppL10nCatalogs.countryDesc(selectedCountry.code, selectedCountry.hasSaturdaySchool, language)
                                    Text(
                                        text = "$localizedCountryName: $localizedCountryDesc",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (selectedCountry.hasSaturdaySchool)
                                            AppL10nOnboarding.saturdaySchoolYesDesc(language)
                                        else
                                            AppL10nOnboarding.saturdaySchoolNoDesc(language),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Countries selection grid
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CountryHelper.allCountries.forEach { country ->
                                val isSelected = selectedCountry.code == country.code
                                Surface(
                                    shape = RoundedCornerShape(66.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = if (isSelected) null
                                    else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(66.dp))
                                        .clickable { selectedCountry = country }
                                        .testTag("country_chip_${country.code}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(text = country.flag, fontSize = 16.sp)
                                        Text(
                                            text = AppL10nCatalogs.countryName(country.code, language),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        Button(
                            onClick = {
                                viewModel.setSelectedCountry(selectedCountry.code)
                                step = 8 // Geolocation & weather permission step
                            },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_country_next_btn")
                        ) {
                            Text(Strings.next(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        TextButton(onClick = { step = 2 }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.back(language))
                        }
                    }
                }

                // --- STEP 4: Для Учителя — "Какие уроки вы преподаёте?" ---
                4 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(64.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("📚", fontSize = 32.sp)
                            }
                        }

                        Text(
                            text = Strings.whatLessonsDoYouTeach(language),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = Strings.selectOrAddSubject(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Add custom subject inline card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = BubbleShapes.Card,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customSubjectName,
                                    onValueChange = { customSubjectName = it },
                                    placeholder = { Text(Strings.enterSubjectPlaceholder(language), fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(66.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("custom_subject_input")
                                )

                                Button(
                                    onClick = {
                                        val trimmed = customSubjectName.trim()
                                        if (trimmed.isNotBlank()) {
                                            if (!teacherSubjectList.contains(trimmed)) {
                                                customTeacherSubjects.add(0, trimmed)
                                            }
                                            if (!selectedTeacherSubjects.contains(trimmed)) {
                                                selectedTeacherSubjects.add(trimmed)
                                            }
                                            customSubjectName = ""
                                        }
                                    },
                                    enabled = customSubjectName.isNotBlank(),
                                    shape = RoundedCornerShape(66.dp),
                                    modifier = Modifier.testTag("add_custom_subject_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                }
                            }
                        }

                        // Ready-made answers chip grid
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            teacherSubjectList.forEach { subject ->
                                val isSelected = selectedTeacherSubjects.contains(subject)
                                Surface(
                                    shape = RoundedCornerShape(66.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    border = if (isSelected) null
                                    else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(66.dp))
                                        .clickable {
                                            if (isSelected) selectedTeacherSubjects.remove(subject)
                                            else selectedTeacherSubjects.add(subject)
                                        }
                                        .testTag("subject_chip_$subject")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = subject,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Continue to ID Card & Password issuance
                        Button(
                            onClick = {
                                viewModel.clearAuthUiState()
                                step = 9
                            },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("teacher_finish_btn")
                        ) {
                            Text(AppL10nOnboarding.getCardIdAndPwdBtn(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null)
                        }

                        TextButton(
                            onClick = { step = 8 },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.back(language))
                        }
                    }
                }

                // --- STEP 5: Для Ученика — "В каком ты классе?" ---
                5 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = AppL10nOnboarding.whatGradeTitle(language),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = AppL10nOnboarding.whatGradeSub(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(26.dp))

                        // 1 to 12 Grade Grid
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            (1..12).forEach { gradeNum ->
                                val isSelected = selectedGrade == gradeNum
                                Card(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .width(72.dp)
                                        .height(72.dp)
                                        .clip(RoundedCornerShape(66.dp))
                                        .clickable { selectedGrade = gradeNum }
                                        .testTag("grade_btn_$gradeNum"),
                                    shape = RoundedCornerShape(66.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$gradeNum",
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = AppL10nOnboarding.gradeUnit(language),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        Button(
                            onClick = { step = 6 },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_step1_next_btn")
                        ) {
                            Text(Strings.next(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = { step = 8 }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.back(language))
                        }
                    }
                }

                // --- STEP 8: Геолокация для погоды ---
                8 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(82.dp)
                                .bubbleGlow(shape = CircleShape, elevation = 12.dp, glowAlpha = 0.25f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = AppL10nOnboarding.weatherHomeTitle(language),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = AppL10nOnboarding.weatherHomeSub(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(28.dp))

                        Button(
                            onClick = {
                                if (viewModel.weatherRepository.hasLocationPermission()) {
                                    viewModel.onLocationPermissionGranted()
                                    step = if (selectedRole == UserRole.TEACHER) 4 else 5
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_allow_location_btn")
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(AppL10nOnboarding.allowLocationBtn(language), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FilledTonalButton(
                            onClick = { showCityPickerDialog = true },
                            shape = BubbleShapes.Pill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("onboarding_manual_city_btn")
                        ) {
                            Text(AppL10nOnboarding.chooseCityManuallyBtn(language), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        TextButton(onClick = { step = 3 }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(Strings.back(language))
                        }
                    }
                }

                // --- STEP 6: Для Ученика — Добавить шаблоны уроков? ---
                6 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = BubbleShapes.Card,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("📚", fontSize = 38.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = AppL10nOnboarding.wantTemplatesTitle(language),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = AppL10nOnboarding.wantTemplatesSub(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(36.dp))

                        Button(
                            onClick = {
                                viewModel.populateDefaultTemplates(selectedGrade)
                                step = 7
                            },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_templates_yes_btn")
                        ) {
                            Text(AppL10nOnboarding.letsGoBtn(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = {
                                viewModel.clearAuthUiState()
                                step = 9
                            },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("onboarding_templates_later_btn")
                        ) {
                            Text(
                                text = AppL10nOnboarding.laterGoToCardIdBtn(language),
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // --- STEP 7: Создание своих шаблонов (опционально) ---
                7 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = AppL10nOnboarding.lessonTemplatesTitle(language),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = AppL10nOnboarding.lessonTemplatesSub(selectedGrade, language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Add new template card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = BubbleShapes.Card,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = AppL10nOnboarding.addOwnTemplateTitle(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                OutlinedTextField(
                                    value = newSubject,
                                    onValueChange = { newSubject = it },
                                    label = { Text(AppL10nOnboarding.subjectExampleLabel(language)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(66.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text(
                                    text = AppL10nOnboarding.lessonTypeLabel(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Урок", "Лекция", "Практика", "Лабораторная", "Семинар", "Консультация", "Факультатив").forEach { typeKey ->
                                        FilterChip(
                                            selected = newType.equals(typeKey, ignoreCase = true),
                                            onClick = { newType = typeKey },
                                            label = { Text(AppL10nDialogs.localizeLessonType(typeKey, language), fontSize = 12.sp) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = newTeacher,
                                    onValueChange = { newTeacher = it },
                                    label = { Text(Strings.teacher(language)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(66.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Icons choice
                                Text(
                                    text = AppL10nOnboarding.chooseIconLabel(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LessonThemeHelper.availableIcons.forEach { iconItem ->
                                        val isSel = selectedIcon == iconItem.id
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSel) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { selectedIcon = iconItem.id }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(iconItem.emoji, fontSize = 16.sp)
                                            }
                                        }
                                    }
                                }

                                // Colors choice
                                Text(
                                    text = AppL10nOnboarding.chooseColorLabel(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LessonThemeHelper.availableColors.forEach { colorHex ->
                                        val isSel = selectedColor == colorHex
                                        val color = try {
                                            Color(android.graphics.Color.parseColor(colorHex))
                                        } catch (_: Exception) {
                                            Color.Blue
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .clickable { selectedColor = colorHex }
                                                .border(
                                                    width = if (isSel) 3.dp else 0.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (newSubject.isNotBlank()) {
                                            val created = LessonTemplate(
                                                subject = newSubject.trim(),
                                                teacher = newTeacher.trim(),
                                                type = newType.trim(),
                                                colorHex = selectedColor,
                                                iconName = selectedIcon
                                            )
                                            viewModel.addTemplate(created)
                                            customTemplates.add(created)
                                            newSubject = ""
                                            newTeacher = ""
                                        }
                                    },
                                    enabled = newSubject.isNotBlank(),
                                    shape = RoundedCornerShape(66.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(AppL10nOnboarding.addTemplateBtn(language))
                                }
                            }
                        }

                        // Added templates list preview
                        if (customTemplates.isNotEmpty()) {
                            Text(
                                text = AppL10nOnboarding.yourAddedTemplates(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            customTemplates.forEach { t ->
                                Surface(
                                    shape = RoundedCornerShape(66.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(LessonThemeHelper.getIconEmoji(t.iconName), fontSize = 20.sp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.subject, fontWeight = FontWeight.Bold)
                                            if (t.teacher.isNotBlank()) {
                                                Text(t.teacher, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                viewModel.clearAuthUiState()
                                step = 9
                            },
                            shape = RoundedCornerShape(66.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_finish_btn")
                        ) {
                            Text(AppL10nOnboarding.nextCardAndPwdBtn(language), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null)
                        }

                        Spacer(modifier = Modifier.height(40.dp))
                    }
                }

                // --- STEP 9: Выдача ID-карты и установка пароля + сохранение на сервере ---
                9 -> {
                    RegistrationIdCardPasswordStep(
                        cardData = studentIdCardData,
                        firstName = enteredName,
                        surname = enteredSurname,
                        authUiState = authUiState,
                        emailVerificationState = emailVerificationState,
                        onEmailChange = { viewModel.updateVerificationEmail(it) },
                        onCodeChange = { viewModel.updateVerificationCode(it) },
                        onSendCode = { viewModel.sendEmailVerificationCode() },
                        onVerifyCode = { viewModel.verifyEmailCode() },
                        onPickPhoto = {
                            idCardPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRegenerateId = { viewModel.regenerateSignupCardId() },
                        onSubmit = { password ->
                            viewModel.registerCardAccount(
                                firstName = enteredName.trim(),
                                surname = enteredSurname.trim(),
                                password = password,
                                role = selectedRole,
                                grade = if (selectedRole == UserRole.TEACHER) 0 else selectedGrade,
                                countryCode = selectedCountry.code,
                                taughtSubjects = if (selectedRole == UserRole.TEACHER) selectedTeacherSubjects.toList() else emptyList(),
                                onComplete = onFinished
                            )
                        },
                        onBack = {
                            viewModel.clearAuthUiState()
                            step = if (selectedRole == UserRole.TEACHER) 4 else 6
                        },
                        language = language
                    )
                }
            }
        }
    }
}
