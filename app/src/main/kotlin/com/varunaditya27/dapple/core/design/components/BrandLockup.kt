package com.varunaditya27.dapple.core.design.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.R

@Composable
fun BrandLockup(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.brand_mark), contentDescription = null, modifier = Modifier.size(132.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onBackground)
        Canvas(Modifier.width(132.dp).height(12.dp)) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.75f)
                quadraticTo(size.width * 0.5f, size.height * 0.1f, size.width, size.height * 0.45f)
            }
            drawPath(path, Palette.Butter, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.tagline),
            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
