package com.varunaditya27.dapple.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.core.design.Palette

/** The yellow stroke under the wordmark on the brand board, reused under screen titles. */
@Composable
fun BrushStroke(modifier: Modifier = Modifier, length: Dp = 72.dp) {
    Canvas(modifier.width(length).height(10.dp)) {
        val path = Path().apply {
            moveTo(0f, size.height * 0.8f)
            quadraticTo(size.width * 0.5f, size.height * 0.05f, size.width, size.height * 0.4f)
        }
        drawPath(path, Palette.Butter, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
    }
}
