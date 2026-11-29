package com.kyant.backdrop.catalog.utils

import androidx.compose.runtime.Composable
import com.kyant.backdrop.catalog.components.FlashlightSource
import com.kyant.backdrop.catalog.components.rememberCameraTorchSource
import com.kyant.backdrop.catalog.components.rememberFlashlightSource

@Composable
actual fun rememberCatalogFlashlight(): FlashlightSource {
    val torch = rememberCameraTorchSource()
    val fallback = rememberFlashlightSource()
    return if (torch.isAvailable) torch else fallback
}
