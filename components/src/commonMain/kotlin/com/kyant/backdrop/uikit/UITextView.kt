package com.kyant.backdrop.uikit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.catalog.components.GlassColors
import com.kyant.backdrop.catalog.components.isGlassDark
import com.kyant.shapes.RoundedRectangle

@Composable
fun UITextView(
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isEditable: Boolean = true,
    isScrollEnabled: Boolean = true,
    minHeight: Dp = 120.dp,
) {
    val scrollState = rememberScrollState()
    val background = if (isGlassDark()) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val maxHeight = if (isScrollEnabled) maxOf(minHeight, 320.dp) else Dp.Infinity
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight, max = maxHeight)
            .clip(RoundedRectangle(10.dp))
            .background(background),
    ) {
        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = (minHeight - 28.dp).coerceAtLeast(0.dp))
                .then(if (isScrollEnabled) Modifier.verticalScroll(scrollState) else Modifier)
                .padding(14.dp),
            enabled = isEditable,
            singleLine = false,
            textStyle = TextStyle(GlassColors.label(), 17.sp, lineHeight = 24.sp),
            cursorBrush = SolidColor(GlassColors.accent()),
            decorationBox = { innerTextField ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = (minHeight - 28.dp).coerceAtLeast(0.dp)),
                    contentAlignment = Alignment.TopStart,
                ) {
                    if (text.isEmpty() && placeholder != null) {
                        BasicText(
                            placeholder,
                            style = TextStyle(GlassColors.secondaryLabel(), 17.sp, lineHeight = 24.sp),
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}
