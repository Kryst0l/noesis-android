package com.noesis.app.core

import android.content.Context

/**
 * Backward-compatible Gemini launcher — delegates to the shared cross-profile AI launcher
 * (Personal + Work Profile aware, honors the user's profile preference).
 */
object GeminiLauncher {
    fun launchWithPrompt(
        context: Context,
        promptText: String,
        specificChatUrl: String = "",
        isRussian: Boolean = true,
        profilePref: String = "auto"
    ) {
        AiAssistantLauncher.launchWithPrompt(
            context = context,
            providerId = AiAppProvider.GEMINI.id,
            promptText = promptText,
            specificChatUrl = specificChatUrl,
            isRussian = isRussian,
            profilePref = profilePref
        )
    }
}
