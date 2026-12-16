package com.noesis.app.core.security

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noesis.app.core.designsystem.NoesisTextStyles
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.data.local.UserSettings
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Anti-Impulse Settings Guard for NOESIS:
 * - Free during initial setup (`blockerLockActivated == false`).
 * - Once activated, protects ONLY service-blocking controls so muscle memory / dopamine withdrawal
 *   cannot disable the blocker in 1 second.
 * - Combines a Master Key (default documented in GitHub README: `NOESIS-GITHUB-FOCUS`, customizable)
 *   WITH a fresh random unmemorizable anti-autopilot code generated on every unlock!
 * - Includes a 15-minute cooldown safe reset if a user forgets their custom key.
 */
object BlockerPasswordGuard {

    const val DEFAULT_GITHUB_KEY = "NOESIS-GITHUB-FOCUS"
    const val RESET_COOLDOWN_MS = 15L * 60_000L
    private const val SESSION_UNLOCK_MS = 3L * 60_000L

    private val challengeAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"

    @Volatile
    private var unlockedUntilEpochMs: Long = 0L

    fun isSessionUnlocked(nowMs: Long = System.currentTimeMillis()): Boolean = nowMs < unlockedUntilEpochMs

    fun markSessionUnlocked(nowMs: Long = System.currentTimeMillis()) {
        unlockedUntilEpochMs = nowMs + SESSION_UNLOCK_MS
    }

    fun lockSessionImmediately() {
        unlockedUntilEpochMs = 0L
    }

    fun needsUnlock(settings: UserSettings, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!settings.blockerLockActivated) return false
        return !isSessionUnlocked(nowMs)
    }

    /**
     * Generates a fresh unmemorizable 9-character mixed-case friction code (`X7m-K4q-R9p`).
     */
    fun generateFrictionChallenge(): String {
        fun chunk(): String = (1..3).map { challengeAlphabet[Random.nextInt(challengeAlphabet.length)] }.joinToString("")
        return "${chunk()}-${chunk()}-${chunk()}"
    }

    fun normalizeKey(raw: String): String = raw.trim().replace(" ", "").uppercase()

    fun normalizeChallenge(raw: String): String = raw.trim().replace("-", "").replace(" ", "")

    fun verifyUnlock(
        enteredMasterKey: String,
        expectedMasterKey: String,
        enteredChallenge: String,
        expectedChallenge: String
    ): Boolean {
        val cleanExpectedKey = normalizeKey(expectedMasterKey.ifBlank { DEFAULT_GITHUB_KEY })
        val keyMatches = normalizeKey(enteredMasterKey) == cleanExpectedKey
        val challengeMatches = normalizeChallenge(enteredChallenge) == normalizeChallenge(expectedChallenge)
        return keyMatches && challengeMatches
    }

    fun isResetReady(settings: UserSettings, nowMs: Long = System.currentTimeMillis()): Boolean {
        return settings.passwordResetUnlockAtMs > 0L && nowMs >= settings.passwordResetUnlockAtMs
    }

    fun resetRemainingSec(settings: UserSettings, nowMs: Long = System.currentTimeMillis()): Long {
        if (settings.passwordResetUnlockAtMs <= 0L) return 0L
        return ((settings.passwordResetUnlockAtMs - nowMs) / 1000L).coerceAtLeast(0L)
    }
}

@Composable
fun BlockerGuardDialog(
    settings: UserSettings,
    isRussian: Boolean,
    onStartCooldownReset: () -> Unit,
    onCompleteCooldownReset: () -> Unit,
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    val colors = NoesisThemeTokens.colors
    var challenge by remember { mutableStateOf(BlockerPasswordGuard.generateFrictionChallenge()) }
    var masterInput by remember { mutableStateOf("") }
    var challengeInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(settings.passwordResetUnlockAtMs) {
        while (settings.passwordResetUnlockAtMs > 0L) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val isUsingDefaultKey = BlockerPasswordGuard.normalizeKey(settings.blockerMasterKey) ==
        BlockerPasswordGuard.normalizeKey(BlockerPasswordGuard.DEFAULT_GITHUB_KEY)
    val resetPending = settings.passwordResetUnlockAtMs > 0L
    val resetReady = BlockerPasswordGuard.isResetReady(settings, nowMs)
    val remainingSec = BlockerPasswordGuard.resetRemainingSec(settings, nowMs)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface1,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.accentFocus, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRussian) "Защита от импульса" else "Impulse Guard",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isUsingDefaultKey) {
                        if (isRussian) "Ключ по умолчанию указан в README на GitHub (его можно сменить в Настройках)."
                        else "The default key is documented in the GitHub README (editable in Settings)."
                    } else {
                        if (isRussian) "Введите ваш мастер-ключ и одноразовый код ниже (меняется каждый раз)."
                        else "Enter your master key and the one-time anti-autopilot code below."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                // Non-copyable dynamic challenge box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = challenge,
                        style = NoesisTextStyles.TabularMetric.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 18.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.accentStrategy,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            challenge = BlockerPasswordGuard.generateFrictionChallenge()
                            challengeInput = ""
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = masterInput,
                    onValueChange = { masterInput = it; errorText = null },
                    label = { Text(if (isRussian) "Мастер-ключ" else "Master Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = challengeInput,
                    onValueChange = { challengeInput = it; errorText = null },
                    label = { Text(if (isRussian) "Код с экрана (с учётом регистра)" else "Exact code above (case-sensitive)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(text = errorText!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                }

                // Safe 15-minute cooldown recovery if custom password forgotten
                if (!isUsingDefaultKey) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        when {
                            resetReady -> {
                                TextButton(onClick = onCompleteCooldownReset, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (isRussian) "Сбросить ключ на GitHub-стандарт" else "Reset key to GitHub default",
                                        color = colors.accentChess,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            resetPending -> {
                                val mm = remainingSec / 60
                                val ss = (remainingSec % 60).toString().padStart(2, '0')
                                Text(
                                    text = if (isRussian) "Безопасный сброс откроется через $mm:$ss" else "Safe reset unlocks in $mm:$ss",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentFocus
                                )
                            }
                            else -> {
                                TextButton(onClick = onStartCooldownReset) {
                                    Text(
                                        text = if (isRussian) "Забыли свой ключ? Сброс через 15 мин" else "Forgot key? 15-min cooldown reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val ok = BlockerPasswordGuard.verifyUnlock(
                        enteredMasterKey = masterInput,
                        expectedMasterKey = settings.blockerMasterKey,
                        enteredChallenge = challengeInput,
                        expectedChallenge = challenge
                    )
                    if (ok) {
                        BlockerPasswordGuard.markSessionUnlocked()
                        onVerified()
                    } else {
                        errorText = if (isRussian) "Неверный ключ или код (учитывайте регистр)" else "Invalid key or code (case-sensitive)"
                        challenge = BlockerPasswordGuard.generateFrictionChallenge()
                        challengeInput = ""
                    }
                }
            ) {
                Text(if (isRussian) "Открыть (3 мин)" else "Unlock (3 min)", color = colors.accentStrategy, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isRussian) "Отмена" else "Cancel", color = colors.textSecondary)
            }
        }
    )
}
