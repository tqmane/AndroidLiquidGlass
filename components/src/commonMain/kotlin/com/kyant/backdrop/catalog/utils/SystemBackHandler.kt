package com.kyant.backdrop.catalog.utils

import androidx.compose.runtime.Composable

/** Handles the platform's system back gesture without drawing anything; a no-op where there is none. */
@Composable
internal expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)
