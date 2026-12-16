package com.noesis.app.gatekeeper

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noesis.app.MainActivity
import com.noesis.app.NoesisApplication
import com.noesis.app.core.designsystem.AccentPillBadge
import com.noesis.app.core.designsystem.CelebrationBurstOverlay
import com.noesis.app.core.designsystem.NoesisCard
import com.noesis.app.core.designsystem.NoesisFormField
import com.noesis.app.core.designsystem.NoesisFontMode
import com.noesis.app.core.designsystem.NoesisPrimaryButton
import com.noesis.app.core.designsystem.NoesisSecondaryButton
import com.noesis.app.core.designsystem.NoesisSentenceKeyboardOptions
import com.noesis.app.core.designsystem.NoesisTheme
import com.noesis.app.core.designsystem.NoesisThemeMode
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.WorkDurationSelector
import com.noesis.app.core.designsystem.autoCapitalizeFirstChar
import com.noesis.app.core.designsystem.paletteForTheme
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.richtext.RichTextCodec
import com.noesis.app.data.local.PlannerGoalEntity
import com.noesis.app.data.local.UserSettings
import com.noesis.app.data.local.localizedDetails
import com.noesis.app.data.local.localizedTitle
import com.noesis.app.data.remote.AiJudgeVerdict
import com.noesis.app.data.remote.AiProofJudge
import com.noesis.app.data.remote.ByokLlmClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class GatekeeperBarrierActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_IS_TEST = "extra_is_test"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val targetPkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: "app.revanced.android.youtube"
        val targetName = intent.getStringExtra(EXTRA_APP_NAME) ?: "YouTube"
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        val app = application as NoesisApplication

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isTest) finish() else goToHomeLauncher()
            }
        })

        setContent {
            val settings by app.preferences.settingsFlow.collectAsState(initial = UserSettings())
            val themeMode = NoesisThemeMode.fromId(settings.themeMode)
            val systemDark = isSystemInDarkTheme()
            val isLight = !paletteForTheme(themeMode, systemDark).isDark
            LaunchedEffect(isLight) {
                if (isLight) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                }
            }
            NoesisTheme(
                themeMode = themeMode,
                fontMode = NoesisFontMode.fromId(settings.fontMode),
                language = settings.language,
                reducedMotion = settings.reducedMotion,
                hapticsEnabled = settings.hapticsEnabled
            ) {
                AiProofUnlockScreen(
                    app = app,
                    settings = settings,
                    targetPackage = targetPkg,
                    targetName = targetName,
                    isTest = isTest,
                    onResistAndGoHome = {
                        if (isTest) finish() else goToHomeLauncher()
                    },
                    onOpenSettings = {
                        startActivity(Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        })
                        finish()
                    },
                    onUnlocked = { finish() }
                )
            }
        }
    }

    private fun goToHomeLauncher() {
        GatekeeperRuntimeCache.dismissGraceUntilMs = System.currentTimeMillis() + 4000L
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        startActivity(home)
        finish()
    }
}

@Composable
private fun AiProofUnlockScreen(
    app: NoesisApplication,
    settings: UserSettings,
    targetPackage: String,
    targetName: String,
    isTest: Boolean,
    onResistAndGoHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val colors = NoesisThemeTokens.colors
    val haptics = rememberNoesisHaptics()
    val scope = rememberCoroutineScope()
    val isEn = settings.language == "en"

    val useAiJudge = settings.aiUnlockEnabled
    var goals by remember { mutableStateOf<List<PlannerGoalEntity>>(emptyList()) }
    var selectedGoalTitle by remember { mutableStateOf("") }
    var customGoalInput by remember { mutableStateOf("") }
    var reportText by remember { mutableStateOf("") }
    var chosenDuration by remember { mutableStateOf(45) }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedBase64 by remember { mutableStateOf<String?>(null) }
    var isEvaluating by remember { mutableStateOf(false) }
    var verdict by remember { mutableStateOf<AiJudgeVerdict?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var unlockedSuccess by remember { mutableStateOf(false) }
    var savedLogId by remember { mutableStateOf<Long?>(null) }
    var postNoteDraft by remember { mutableStateOf("") }
    var celebrationMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        goals = app.repository.getActiveGoals()
        if (goals.isNotEmpty() && selectedGoalTitle.isBlank()) {
            selectedGoalTitle = goals.first().localizedTitle(!isEn)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            attachedBitmap = bmp
            scope.launch(Dispatchers.IO) {
                attachedBase64 = AiProofJudge.bitmapToCompressedBase64(bmp)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
                if (decoded != null) {
                    attachedBitmap = decoded
                    attachedBase64 = withContext(Dispatchers.IO) {
                        AiProofJudge.bitmapToCompressedBase64(decoded)
                    }
                }
            }
        }
    }

    val effectiveGoal = if (selectedGoalTitle == "__CUSTOM__") customGoalInput.trim() else selectedGoalTitle
    val rewardText = if (settings.unlockRewardMode == "until_end_of_day") {
        if (isEn) "Unlocked for the rest of today." else "Ограничение снято до конца дня."
    } else {
        if (isEn) "Unlocked for ${settings.defaultTokenMinutes} min." else "Доступ открыт на ${settings.defaultTokenMinutes} мин."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        if (unlockedSuccess) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (useAiJudge) {
                        if (isEn) "Work Verified" else "Работа засчитана"
                    } else {
                        if (isEn) "Work Logged" else "Работа записана"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                verdict?.verdict?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = rewardText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.success,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    value = postNoteDraft,
                    onValueChange = { next ->
                        if (next.length <= 160) postNoteDraft = autoCapitalizeFirstChar(postNoteDraft, next)
                    },
                    label = { Text(if (isEn) "Short note (optional)" else "Что прошёл (кратко)") },
                    keyboardOptions = NoesisSentenceKeyboardOptions,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentStrategy,
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedContainerColor = colors.surface1,
                        unfocusedContainerColor = colors.surface1,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(20.dp))
                NoesisPrimaryButton(
                    text = if (isTest) (if (isEn) "Done" else "Готово") else (if (isEn) "Continue" else "Продолжить"),
                    containerColor = colors.accentStrategy,
                    contentColor = colors.onAccent,
                    onClick = {
                        val id = savedLogId
                        if (id != null) {
                            scope.launch {
                                app.repository.updateActivityLogNotes(id, postNoteDraft)
                                onUnlocked()
                            }
                        } else {
                            onUnlocked()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentPillBadge(
                        text = if (isTest) (if (isEn) "NOESIS · TEST" else "NOESIS · ТЕСТ") else "NOESIS",
                        accent = colors.accentStrategy
                    )
                    NoesisSecondaryButton(
                        text = if (isEn) "Close" else "Закрыть",
                        icon = Icons.Rounded.Close,
                        accent = colors.success,
                        onClick = {
                            haptics.confirm()
                            scope.launch {
                                app.repository.recordGatekeeperEvent(targetPackage, targetName, "RESISTED")
                                onResistAndGoHome()
                            }
                        }
                    )
                }

                Text(
                    text = if (useAiJudge) {
                        if (isEn) "Confirm your work" else "Подтверди работу"
                    } else {
                        if (isEn) "Log completed work" else "Записать выполненную работу"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )

                // 1. Goal selector
                NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = if (isEn) "GOAL" else "ЦЕЛЬ",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentStrategy,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    goals.take(6).forEach { goal ->
                        val gTitle = goal.localizedTitle(!isEn)
                        val goalPreview = remember(goal.id, isEn) {
                            RichTextCodec.extractPlainPreview(goal.localizedDetails(!isEn), 70)
                        }
                        val sel = selectedGoalTitle == gTitle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                                .border(1.dp, if (sel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(12.dp))
                                .clickable { haptics.tick(); selectedGoalTitle = gTitle }
                                .padding(13.dp)
                        ) {
                            Column {
                                Text(gTitle, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                if (goalPreview.isNotBlank()) {
                                    Text(goalPreview, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
                                }
                            }
                        }
                    }

                    val customSel = selectedGoalTitle == "__CUSTOM__"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (customSel) colors.accentStrategy.copy(alpha = 0.16f) else colors.surface2)
                            .border(1.dp, if (customSel) colors.accentStrategy else colors.borderSubtle, RoundedCornerShape(12.dp))
                            .clickable { haptics.tick(); selectedGoalTitle = "__CUSTOM__" }
                            .padding(13.dp)
                    ) {
                        Text(if (isEn) "+ Other task" else "+ Своя задача", style = MaterialTheme.typography.bodyMedium, color = colors.accentStrategy)
                    }

                    if (customSel) {
                        Spacer(modifier = Modifier.height(10.dp))
                        NoesisFormField(
                            value = customGoalInput,
                            onValueChange = { customGoalInput = it },
                            placeholder = if (isEn) "Task name..." else "Название задачи...",
                            accent = colors.accentStrategy,
                            singleLine = true
                        )
                    }
                }

                // 2. Duration & Note (Self-report when AI check is OFF) OR Photo & Text report (when AI check is ON)
                if (!useAiJudge) {
                    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = if (isEn) "DURATION" else "ДЛИТЕЛЬНОСТЬ",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentFocus,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        WorkDurationSelector(
                            minutes = chosenDuration,
                            onMinutesChange = { chosenDuration = it },
                            isRussian = !isEn,
                            accent = colors.accentStrategy,
                            thresholdHint = settings.focusUnlockThresholdMinutes
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        NoesisFormField(
                            value = reportText,
                            onValueChange = { next -> if (next.length <= 240) reportText = next },
                            placeholder = if (isEn) "What did you do (optional)" else "Что сделано (по желанию)",
                            accent = colors.accentFocus,
                            minLines = 2,
                            maxLines = 4
                        )
                    }

                    NoesisPrimaryButton(
                        text = if (isEn) "Save & Unlock" else "Записать и открыть доступ",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = effectiveGoal.isNotBlank(),
                        containerColor = colors.accentChess,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                        onClick = {
                            haptics.unlock()
                            scope.launch {
                                val noteToSave = reportText.trim().take(160)
                                val newId = app.repository.addActivityLogReturningId(
                                    title = effectiveGoal,
                                    notes = noteToSave,
                                    durationMinutes = chosenDuration,
                                    dateIso = settings.todayDate().toString(),
                                    verifiedByAi = false
                                )
                                savedLogId = newId
                                postNoteDraft = noteToSave
                                if (!isTest) {
                                    app.repository.grantUnlockToken(targetPackage, targetName, "self_report")
                                }
                                celebrationMsg = if (isEn) "Recorded!" else "Записано!"
                                unlockedSuccess = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    NoesisCard(containerColor = colors.surface1, contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = if (isEn) "PROOF (PHOTO / TEXT)" else "ОТЧЁТ (ФОТО / ТЕКСТ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accentFocus,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            NoesisSecondaryButton(
                                text = if (isEn) "Camera" else "Камера",
                                icon = Icons.Rounded.CameraAlt,
                                accent = colors.accentFocus,
                                onClick = { cameraLauncher.launch(null) },
                                modifier = Modifier.weight(1f)
                            )
                            NoesisSecondaryButton(
                                text = if (isEn) "Gallery" else "Галерея",
                                icon = Icons.Rounded.PhotoLibrary,
                                accent = colors.accentFocus,
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (attachedBitmap != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Image(
                                bitmap = attachedBitmap!!.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        NoesisFormField(
                            value = reportText,
                            onValueChange = { reportText = it },
                            placeholder = if (isEn) "Key takeaways, solution steps, notes..."
                            else "Выводы, шаги решения, конспект...",
                            accent = colors.accentFocus,
                            minLines = 4,
                            maxLines = 8
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        WorkDurationSelector(
                            minutes = chosenDuration,
                            onMinutesChange = { chosenDuration = it },
                            isRussian = !isEn,
                            accent = colors.accentFocus,
                            thresholdHint = settings.focusUnlockThresholdMinutes
                        )
                    }

                    if (verdict != null && !verdict!!.approved) {
                        NoesisCard(
                            containerColor = colors.danger.copy(alpha = 0.13f),
                            borderColor = colors.danger.copy(alpha = 0.45f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = if (isEn) "Not enough (~${verdict!!.estimatedMinutes} min)" else "Отказ (~${verdict!!.estimatedMinutes} мин)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.danger
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(verdict!!.verdict, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }

                    if (errorMessage != null) {
                        NoesisCard(
                            containerColor = colors.accentFocus.copy(alpha = 0.12f),
                            borderColor = colors.accentFocus.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            if (!ByokLlmClient.hasApiConfigured(settings.byokBaseUrl, settings.byokApiKey)) {
                                Spacer(modifier = Modifier.height(10.dp))
                                NoesisSecondaryButton(
                                    text = if (isEn) "Open Settings" else "Открыть настройки",
                                    icon = Icons.Rounded.Settings,
                                    accent = colors.accentFocus,
                                    onClick = onOpenSettings,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (isEvaluating) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = colors.accentFocus, strokeWidth = 2.5.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (isEn) "Checking..." else "Проверка...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        NoesisPrimaryButton(
                            text = if (isEn) "Verify" else "Проверить",
                            icon = Icons.AutoMirrored.Rounded.Send,
                            enabled = effectiveGoal.isNotBlank() && (reportText.isNotBlank() || attachedBase64 != null),
                            containerColor = colors.accentStrategy,
                            contentColor = colors.onAccent,
                            onClick = {
                                haptics.tick()
                                isEvaluating = true
                                errorMessage = null
                                verdict = null
                                scope.launch {
                                    val res = AiProofJudge.evaluateProof(
                                        baseUrl = settings.byokBaseUrl,
                                        apiKey = settings.byokApiKey,
                                        model = settings.byokModel,
                                        goalTitle = effectiveGoal,
                                        userText = reportText,
                                        photoBase64Jpeg = attachedBase64,
                                        language = settings.effectiveAiLangCode(),
                                        languageDirective = settings.effectiveAiLanguageDirective()
                                    )
                                    isEvaluating = false
                                    res.onSuccess { v ->
                                        verdict = v
                                        if (v.approved) {
                                            haptics.unlock()
                                            val noteToSave = if (settings.aiSmartNotesEnabled && v.summaryNote.isNotBlank()) {
                                                v.summaryNote.trim()
                                            } else {
                                                reportText.take(160).ifBlank { "" }
                                            }
                                            val newId = app.repository.addActivityLogReturningId(
                                                title = effectiveGoal,
                                                notes = noteToSave,
                                                durationMinutes = maxOf(chosenDuration, v.estimatedMinutes).coerceAtLeast(25),
                                                dateIso = settings.todayDate().toString(),
                                                verifiedByAi = true
                                            )
                                            savedLogId = newId
                                            postNoteDraft = noteToSave
                                            if (!isTest) {
                                                app.repository.grantUnlockToken(targetPackage, targetName, "ai_judge")
                                            }
                                            celebrationMsg = if (isEn) "Earned!" else "Достойная работа!"
                                            unlockedSuccess = true
                                        } else {
                                            haptics.error()
                                            app.repository.recordGatekeeperEvent(targetPackage, targetName, "AI_REJECTED")
                                        }
                                    }.onFailure { err ->
                                        haptics.error()
                                        errorMessage = err.message ?: if (isEn) "Network error" else "Ошибка сети"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        CelebrationBurstOverlay(
            message = celebrationMsg,
            onFinished = { celebrationMsg = null }
        )
    }
}
