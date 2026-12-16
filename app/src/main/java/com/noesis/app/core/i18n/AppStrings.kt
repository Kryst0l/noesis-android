package com.noesis.app.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class AppStrings(
    val isRussian: Boolean,
    val tabFocus: String,
    val tabFaces: String,
    val tabChess: String,
    val tabBrowser: String,
    val tabPlanner: String,
    val tabNotes: String,
    val tabPractice: String,
    val tabBlocker: String,
    val settingsTitle: String,
    val streakLabel: String,
    val todayMinutesLabel: String,
    val impulsesStoppedLabel: String,
    val geminiSectionTitle: String,
    val addButton: String,
    val save: String,
    val cancel: String,
    val delete: String,
    val edit: String,
    val facesTitle: String,
    val chessTitle: String,
    val plannerTitle: String,
    val blockerTitle: String,
    val goalsTab: String,
    val logTab: String,
    val today: String,
    val yesterday: String,
    val dayBeforeYesterday: String,
    val themeLabel: String,
    val languageLabel: String,
    val timezoneLabel: String,
    val aiJudgeTitle: String
)

val StringsRu = AppStrings(
    isRussian = true,
    tabFocus = "Фокус",
    tabFaces = "Лица",
    tabChess = "Шахматы",
    tabBrowser = "Браузер",
    tabPlanner = "Дела",
    tabNotes = "Заметки",
    tabPractice = "Практика",
    tabBlocker = "Барьер",
    settingsTitle = "Настройки",
    streakLabel = "Серия",
    todayMinutesLabel = "Сегодня",
    impulsesStoppedLabel = "Отбито",
    geminiSectionTitle = "Gemini",
    addButton = "Добавить",
    save = "Сохранить",
    cancel = "Отмена",
    delete = "Удалить",
    edit = "Изменить",
    facesTitle = "Чтение лиц",
    chessTitle = "Шахматы",
    plannerTitle = "Дела",
    blockerTitle = "Барьер",
    goalsTab = "Цели",
    logTab = "Журнал",
    today = "Сегодня",
    yesterday = "Вчера",
    dayBeforeYesterday = "Позавчера",
    themeLabel = "Тема",
    languageLabel = "Язык",
    timezoneLabel = "Время (UTC)",
    aiJudgeTitle = "Проверка ИИ (API)"
)

val StringsEn = AppStrings(
    isRussian = false,
    tabFocus = "Focus",
    tabFaces = "Faces",
    tabChess = "Chess",
    tabBrowser = "Web",
    tabPlanner = "Tasks",
    tabNotes = "Notes",
    tabPractice = "Practice",
    tabBlocker = "Shield",
    settingsTitle = "Settings",
    streakLabel = "Streak",
    todayMinutesLabel = "Today",
    impulsesStoppedLabel = "Blocked",
    geminiSectionTitle = "Gemini",
    addButton = "Add",
    save = "Save",
    cancel = "Cancel",
    delete = "Delete",
    edit = "Edit",
    facesTitle = "Face Reading",
    chessTitle = "Chess",
    plannerTitle = "Tasks",
    blockerTitle = "Shield",
    goalsTab = "Goals",
    logTab = "Journal",
    today = "Today",
    yesterday = "Yesterday",
    dayBeforeYesterday = "2 days ago",
    themeLabel = "Theme",
    languageLabel = "Language",
    timezoneLabel = "Time (UTC)",
    aiJudgeTitle = "AI Verifier (API)"
)

val LocalAppStrings = staticCompositionLocalOf { StringsEn }

@Composable
fun appStrings(): AppStrings = LocalAppStrings.current
