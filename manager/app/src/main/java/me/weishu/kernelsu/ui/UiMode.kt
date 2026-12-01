package me.weishu.kernelsu.ui

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiMode(val value: String, val label: String) {
    Miuix("miuix", "Miuix"),
    Material("material", "Material"),
    Coui("coui", "COUI");

    companion object {
        @JvmStatic
        fun fromValue(value: String?): UiMode = entries.find { it.value == value } ?: Miuix

        val DEFAULT_VALUE = Miuix.value
    }
}

val LocalUiMode = staticCompositionLocalOf { UiMode.Miuix }
