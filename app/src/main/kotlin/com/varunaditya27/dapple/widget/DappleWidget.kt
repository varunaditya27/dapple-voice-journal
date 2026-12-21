package com.varunaditya27.dapple.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import androidx.glance.ColorFilter
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.MainActivity
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.recording.isActive

/**
 * A shortcut, not a second recorder: a tap opens the app, and the app starts the shared
 * RecordingManager from a visible screen, which is what Android requires for the microphone.
 */
class DappleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val recording = (context.applicationContext as DappleApplication).container.recording.state.value.isActive
        val action = if (recording) MainActivity.ACTION_OPEN_RECORDING else MainActivity.ACTION_START_RECORDING
        val open = actionStartActivity(Intent(context, MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        provideContent {
            Row(
                GlanceModifier.fillMaxSize()
                    .background(ColorProvider(day = Palette.Vanilla, night = Palette.NightSurface))
                    .cornerRadius(28.dp)
                    .padding(8.dp)
                    .clickable(open),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    GlanceModifier.size(44.dp).background(ColorProvider(day = Palette.FlameDeep, night = Palette.FlameDeep)).cornerRadius(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        ImageProvider(R.drawable.ic_mic),
                        contentDescription = null,
                        modifier = GlanceModifier.size(24.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(day = Color.White, night = Color.White)),
                    )
                }
                Spacer(GlanceModifier.width(10.dp))
                Text(
                    context.getString(if (recording) R.string.widget_recording else R.string.widget_record),
                    style = TextStyle(
                        color = ColorProvider(day = Palette.Cocoa, night = Palette.NightText),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

class DappleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DappleWidget()
}
