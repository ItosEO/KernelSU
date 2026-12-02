package me.weishu.kernelsu.ui

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiMode(val value: String, val label: String) {
    Miuix("miuix", "Miuix"),
    Material("material", "Material"),
    Coui("coui", "COUI");

    companion object {
        val DEFAULT = Coui

        @JvmStatic
        fun fromValue(value: String?): UiMode = entries.find { it.value == value } ?: DEFAULT
    }
}

val LocalUiMode = staticCompositionLocalOf { UiMode.DEFAULT }
