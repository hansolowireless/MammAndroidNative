package com.mamm.mammapps.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf

val LocalIsTV = compositionLocalOf { false }

/** Expone a la UI si es TV. El valor viene de DeviceModule (@IsTVQualifier) a través de MainActivity. */
@Composable
fun DeviceProvider(isTV: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsTV provides isTV) {
        content()
    }
}
