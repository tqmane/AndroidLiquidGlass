package com.kyant.backdrop.catalog.utils

import androidx.compose.runtime.Composable
import com.kyant.backdrop.catalog.components.FlashlightSource
import com.kyant.backdrop.catalog.components.rememberFlashlightSource

@Composable
actual fun rememberCatalogFlashlight(): FlashlightSource = rememberFlashlightSource()
