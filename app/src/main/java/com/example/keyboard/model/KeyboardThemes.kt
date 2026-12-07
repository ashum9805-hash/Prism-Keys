package com.example.keyboard.model

import androidx.compose.ui.graphics.Color
import com.example.data.prefs.KeyboardSettings

data class KeyboardThemeSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val background: Color,
    val surfaceBar: Color,
    val keyBackground: Color,
    val keyPressed: Color,
    val keySpecialBackground: Color,
    val accent: Color,
    val onAccent: Color,
    val keyText: Color,
    val keySubText: Color,
    val keyBorder: Color,
    val glideTrail: Color,
    val isDark: Boolean
)

object KeyboardThemes {
    val presets: List<KeyboardThemeSpec> = listOf(
        KeyboardThemeSpec(
            id = "prism_midnight",
            name = "Prism Midnight",
            tagline = "Deep cosmic slate with luminous cyan refraction",
            background = Color(0xFF0E111E),
            surfaceBar = Color(0xFF15192B),
            keyBackground = Color(0xFF1E243C),
            keyPressed = Color(0xFF2D3759),
            keySpecialBackground = Color(0xFF171C30),
            accent = Color(0xFF38BDF8),
            onAccent = Color(0xFF062030),
            keyText = Color(0xFFF1F5F9),
            keySubText = Color(0xFF94A3B8),
            keyBorder = Color(0xFF2E3756),
            glideTrail = Color(0xFF38BDF8),
            isDark = true
        ),
        KeyboardThemeSpec(
            id = "sakura_mist",
            name = "Sakura Mist",
            tagline = "Soft blush ceramic with warm rose-coral keys",
            background = Color(0xFFFCEEF2),
            surfaceBar = Color(0xFFF8E1E8),
            keyBackground = Color(0xFFFFFFFF),
            keyPressed = Color(0xFFF9D0DC),
            keySpecialBackground = Color(0xFFF3D5DF),
            accent = Color(0xFFE11D48),
            onAccent = Color.White,
            keyText = Color(0xFF3B1522),
            keySubText = Color(0xFF8C5A6A),
            keyBorder = Color(0xFFEBC2CF),
            glideTrail = Color(0xFFF43F5E),
            isDark = false
        ),
        KeyboardThemeSpec(
            id = "cyber_neon",
            name = "Cyber Neon",
            tagline = "OLED obsidian with electric lime & magenta edges",
            background = Color(0xFF050509),
            surfaceBar = Color(0xFF0D0D18),
            keyBackground = Color(0xFF141426),
            keyPressed = Color(0xFF261C42),
            keySpecialBackground = Color(0xFF1A102B),
            accent = Color(0xFF22F59A),
            onAccent = Color(0xFF042616),
            keyText = Color(0xFFF8FAFC),
            keySubText = Color(0xFFA78BFA),
            keyBorder = Color(0xFF4C1D95),
            glideTrail = Color(0xFFEC4899),
            isDark = true
        ),
        KeyboardThemeSpec(
            id = "nordic_frost",
            name = "Nordic Frost",
            tagline = "Crisp arctic porcelain with glacier cobalt",
            background = Color(0xFFE9EFF6),
            surfaceBar = Color(0xFFDCE5F0),
            keyBackground = Color(0xFFFFFFFF),
            keyPressed = Color(0xFFD5E4F7),
            keySpecialBackground = Color(0xFFD4DFEC),
            accent = Color(0xFF2563EB),
            onAccent = Color.White,
            keyText = Color(0xFF0F172A),
            keySubText = Color(0xFF64748B),
            keyBorder = Color(0xFFCBD5E1),
            glideTrail = Color(0xFF3B82F6),
            isDark = false
        ),
        KeyboardThemeSpec(
            id = "amber_mechanical",
            name = "Amber Mech",
            tagline = "Tactile PBT charcoal keycaps with burnt orange legends",
            background = Color(0xFF191716),
            surfaceBar = Color(0xFF221F1D),
            keyBackground = Color(0xFF2E2A27),
            keyPressed = Color(0xFF423B36),
            keySpecialBackground = Color(0xFF24201E),
            accent = Color(0xFFF97316),
            onAccent = Color(0xFF240F02),
            keyText = Color(0xFFFAF5F0),
            keySubText = Color(0xFFA89F96),
            keyBorder = Color(0xFF443D38),
            glideTrail = Color(0xFFFB923C),
            isDark = true
        ),
        KeyboardThemeSpec(
            id = "matcha_cream",
            name = "Matcha Cream",
            tagline = "Botanical sage backdrop with ivory keys and espresso ink",
            background = Color(0xFFE6EFE5),
            surfaceBar = Color(0xFFD8E6D6),
            keyBackground = Color(0xFFFAFDF9),
            keyPressed = Color(0xFFCDE2C9),
            keySpecialBackground = Color(0xFFCDE0CA),
            accent = Color(0xFF15803D),
            onAccent = Color.White,
            keyText = Color(0xFF1C2B1E),
            keySubText = Color(0xFF566E58),
            keyBorder = Color(0xFFBDD3BA),
            glideTrail = Color(0xFF22C55E),
            isDark = false
        ),
        KeyboardThemeSpec(
            id = "oceanic_abyss",
            name = "Oceanic Abyss",
            tagline = "Midnight marine gradient with seafoam teal",
            background = Color(0xFF071923),
            surfaceBar = Color(0xFF0B2330),
            keyBackground = Color(0xFF113142),
            keyPressed = Color(0xFF1A465C),
            keySpecialBackground = Color(0xFF0D2736),
            accent = Color(0xFF2DD4BF),
            onAccent = Color(0xFF042420),
            keyText = Color(0xFFECFEFF),
            keySubText = Color(0xFF7DD3FC),
            keyBorder = Color(0xFF1E4C63),
            glideTrail = Color(0xFF2DD4BF),
            isDark = true
        )
    )

    fun resolve(settings: KeyboardSettings): KeyboardThemeSpec {
        if (settings.activeThemeId == "custom") {
            val bg = Color(settings.customBgHex)
            val key = Color(settings.customKeyHex)
            val accent = Color(settings.customAccentHex)
            val text = Color(settings.customTextHex)
            val isDark = (bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f) < 0.5f
            return KeyboardThemeSpec(
                id = "custom",
                name = "Custom Studio",
                tagline = "Personalized palette & tactile tuning",
                background = bg,
                surfaceBar = if (isDark) blend(bg, Color.White, 0.05f) else blend(bg, Color.Black, 0.04f),
                keyBackground = key,
                keyPressed = blend(key, accent, 0.25f),
                keySpecialBackground = if (isDark) blend(key, Color.Black, 0.22f) else blend(key, Color.Black, 0.08f),
                accent = accent,
                onAccent = if ((accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) < 0.55f) Color.White else Color(0xFF0F172A),
                keyText = text,
                keySubText = text.copy(alpha = 0.65f),
                keyBorder = blend(key, text, 0.16f),
                glideTrail = accent,
                isDark = isDark
            )
        }
        return presets.firstOrNull { it.id == settings.activeThemeId } ?: presets.first()
    }

    private fun blend(c1: Color, c2: Color, ratio: Float): Color {
        val inv = 1f - ratio
        return Color(
            red = c1.red * inv + c2.red * ratio,
            green = c1.green * inv + c2.green * ratio,
            blue = c1.blue * inv + c2.blue * ratio,
            alpha = 1f
        )
    }
}
