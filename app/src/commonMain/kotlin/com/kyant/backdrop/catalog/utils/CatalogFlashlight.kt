package com.kyant.backdrop.catalog.utils

import androidx.compose.runtime.Composable
import com.kyant.backdrop.catalog.components.FlashlightSource

/** The device torch where there is one, otherwise an in-memory flashlight. */
@Composable
expect fun rememberCatalogFlashlight(): FlashlightSource
