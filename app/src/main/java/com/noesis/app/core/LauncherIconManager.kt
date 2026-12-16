package com.noesis.app.core

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color

enum class LauncherIconStyle(
    val id: String,
    val aliasClassName: String,
    val labelRu: String,
    val labelEn: String,
    val bgPreview: Color,
    val accentPreview: Color
) {
    DEFAULT("default", "com.noesis.app.LauncherDefault", "Графит", "Graphite", Color(0xFF111827), Color(0xFF3B82F6)),
    BLACK("black", "com.noesis.app.LauncherBlack", "Чёрная", "Pure Black", Color(0xFF000000), Color(0xFFFFFFFF)),
    SKY("sky", "com.noesis.app.LauncherSky", "Голубая", "Sky Blue", Color(0xFFE0F2FE), Color(0xFF0284C7)),
    ONYX("onyx", "com.noesis.app.LauncherOnyx", "Оникс", "Onyx Gold", Color(0xFF050507), Color(0xFFF59E0B)),
    LIGHT("light", "com.noesis.app.LauncherLight", "Светлая", "Minimal Light", Color(0xFFF8FAFC), Color(0xFF2563EB)),
    GLASS("glass", "com.noesis.app.LauncherGlass", "Сапфир", "Sapphire", Color(0xFF1D4ED8), Color(0xFF93C5FD)),
    LATTE("latte", "com.noesis.app.LauncherLatte", "Латте", "Latte", Color(0xFFF6F1EA), Color(0xFF33261E));

    companion object {
        fun fromId(id: String): LauncherIconStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object LauncherIconManager {

    fun applyIcon(context: Context, styleId: String) {
        val target = LauncherIconStyle.fromId(styleId)
        val pm = context.packageManager
        val pkg = context.packageName
        // Enable target first so the app always has at least one active launcher component
        runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(pkg, target.aliasClassName),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        LauncherIconStyle.entries.forEach { other ->
            if (other != target) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, other.aliasClassName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
