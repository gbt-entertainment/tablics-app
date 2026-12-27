package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.Lesson
import com.example.ui.localization.AppL10nServices
import com.example.ui.localization.Strings
import com.example.ui.theme.AppSkins
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.min
import kotlin.math.roundToInt

sealed class CompactWidgetState {
    data class Running(val subject: String, val minutesLeft: Int) : CompactWidgetState()
    data class Break(val nextSubject: String, val nextStartTime: String) : CompactWidgetState()
    data object Rest : CompactWidgetState()
}

private data class BubblesPalette(
    val bgStart: Int,
    val bgEnd: Int,
    val borderColor: Int,
    val statusText: Int,
    val subtitleText: Int
)

class BubblesCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_BUBBLES_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, BubblesCompactWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    for (id in ids) {
                        updateAppWidgetSync(context, appWidgetManager, id)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_BUBBLES_WIDGET = "com.example.tablics.ACTION_REFRESH_BUBBLES_WIDGET"
        private const val PREFS_NAME = "tablics_prefs"
        private const val KEY_ACTIVE_SKIN_ID = "active_skin_id"
        private const val KEY_THEME_MODE = "theme_mode"

        fun updateAllWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, BubblesCompactWidgetProvider::class.java)
                )
                if (ids == null || ids.isEmpty()) return
                val intent = Intent(context, BubblesCompactWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH_BUBBLES_WIDGET
                }
                context.sendBroadcast(intent)
            } catch (_: Exception) {
            }
        }

        internal fun computeCompactWidgetState(
            lessons: List<Lesson>,
            nowMinutes: Int
        ): CompactWidgetState {
            val validLessons = lessons
                .mapNotNull { lesson ->
                    val start = parseTimeToMinutes(lesson.startTime)
                    val end = parseTimeToMinutes(lesson.endTime)
                    if (end > start) Triple(lesson, start, end) else null
                }
                .sortedBy { it.second }

            val active = validLessons.firstOrNull { nowMinutes in it.second until it.third }
            if (active != null) {
                return CompactWidgetState.Running(
                    subject = active.first.subject,
                    minutesLeft = (active.third - nowMinutes).coerceAtLeast(0)
                )
            }

            val endingNow = validLessons.firstOrNull { nowMinutes == it.third }
            if (endingNow != null) {
                return CompactWidgetState.Running(
                    subject = endingNow.first.subject,
                    minutesLeft = 0
                )
            }

            val next = validLessons.firstOrNull { it.second > nowMinutes }
            if (next != null) {
                return CompactWidgetState.Break(
                    nextSubject = next.first.subject,
                    nextStartTime = next.first.startTime
                )
            }

            return CompactWidgetState.Rest
        }

        internal fun parseTimeToMinutes(timeStr: String): Int {
            val parts = timeStr.trim().split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: return -1
            val m = parts.getOrNull(1)?.toIntOrNull() ?: return -1
            return if (h in 0..23 && m in 0..59) h * 60 + m else -1
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                updateAppWidgetSync(context, appWidgetManager, appWidgetId)
            }
        }

        private suspend fun updateAppWidgetSync(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_bubbles_2x1)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 1000,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_bubbles_root, pendingIntent)

            val lang = Strings.currentLanguage(context)
            val state = try {
                val cal = Calendar.getInstance()
                val isoDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> 1
                    Calendar.TUESDAY -> 2
                    Calendar.WEDNESDAY -> 3
                    Calendar.THURSDAY -> 4
                    Calendar.FRIDAY -> 5
                    Calendar.SATURDAY -> 6
                    Calendar.SUNDAY -> 7
                    else -> 1
                }
                val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                val todayLessons = AppDatabase.getInstance(context).lessonDao().getLessonsForDaySync(isoDay)
                computeCompactWidgetState(todayLessons, nowMinutes)
            } catch (_: Exception) {
                CompactWidgetState.Rest
            }

            val palette = resolvePalette(context, state)
            val bgBitmap = createBubblesBackgroundBitmap(context, appWidgetManager, appWidgetId, palette)
            views.setImageViewBitmap(R.id.widget_bubbles_bg, bgBitmap)

            when (state) {
                is CompactWidgetState.Running -> {
                    views.setTextViewText(
                        R.id.widget_bubbles_status,
                        AppL10nServices.widgetBubblesRemaining(state.minutesLeft, lang)
                    )
                    if (state.subject.isNotBlank()) {
                        views.setTextViewText(R.id.widget_bubbles_subtitle, state.subject)
                        views.setViewVisibility(R.id.widget_bubbles_subtitle, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.widget_bubbles_subtitle, View.GONE)
                    }
                }
                is CompactWidgetState.Break -> {
                    views.setTextViewText(
                        R.id.widget_bubbles_status,
                        AppL10nServices.widgetBubblesBreak(lang)
                    )
                    val subtitle = listOf(state.nextStartTime, state.nextSubject)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    if (subtitle.isNotBlank()) {
                        views.setTextViewText(R.id.widget_bubbles_subtitle, subtitle)
                        views.setViewVisibility(R.id.widget_bubbles_subtitle, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.widget_bubbles_subtitle, View.GONE)
                    }
                }
                CompactWidgetState.Rest -> {
                    views.setTextViewText(
                        R.id.widget_bubbles_status,
                        AppL10nServices.widgetBubblesRest(lang)
                    )
                    views.setViewVisibility(R.id.widget_bubbles_subtitle, View.GONE)
                }
            }

            views.setTextColor(R.id.widget_bubbles_status, palette.statusText)
            views.setTextColor(R.id.widget_bubbles_subtitle, palette.subtitleText)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun resolvePalette(context: Context, state: CompactWidgetState): BubblesPalette {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val skinId = prefs.getString(KEY_ACTIVE_SKIN_ID, AppSkins.CLASSIC_INDIGO.id)
                ?: AppSkins.CLASSIC_INDIGO.id
            val skin = AppSkins.getSkinById(skinId)
            val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            val mode = try {
                ThemeMode.valueOf(modeName ?: ThemeMode.SYSTEM.name)
            } catch (_: Exception) {
                ThemeMode.SYSTEM
            }
            val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isDark = when (mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }
            val scheme = if (isDark) skin.darkColors else skin.lightColors

            val primary = scheme.primary.toArgb()
            val primaryContainer = scheme.primaryContainer.toArgb()
            val onPrimaryContainer = scheme.onPrimaryContainer.toArgb()
            val secondary = scheme.secondary.toArgb()
            val secondaryContainer = scheme.secondaryContainer.toArgb()
            val surface = scheme.surface.toArgb()
            val surfaceVariant = scheme.surfaceVariant.toArgb()
            val onSurface = scheme.onSurface.toArgb()
            val onSurfaceVariant = scheme.onSurfaceVariant.toArgb()

            return when (state) {
                is CompactWidgetState.Running -> BubblesPalette(
                    bgStart = blendColors(primaryContainer, primary, if (isDark) 0.22f else 0.14f),
                    bgEnd = blendColors(primaryContainer, surface, if (isDark) 0.18f else 0.28f),
                    borderColor = withAlpha(primary, if (isDark) 0.62f else 0.48f),
                    statusText = onPrimaryContainer,
                    subtitleText = withAlpha(onPrimaryContainer, 0.78f)
                )
                is CompactWidgetState.Break -> BubblesPalette(
                    bgStart = blendColors(secondaryContainer, surface, if (isDark) 0.35f else 0.45f),
                    bgEnd = surface,
                    borderColor = withAlpha(secondary, if (isDark) 0.50f else 0.38f),
                    statusText = onSurface,
                    subtitleText = onSurfaceVariant
                )
                CompactWidgetState.Rest -> BubblesPalette(
                    bgStart = surfaceVariant,
                    bgEnd = blendColors(surface, primaryContainer, if (isDark) 0.16f else 0.12f),
                    borderColor = withAlpha(primary, if (isDark) 0.32f else 0.24f),
                    statusText = onSurface,
                    subtitleText = onSurfaceVariant
                )
            }
        }

        private fun createBubblesBackgroundBitmap(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            palette: BubblesPalette
        ): Bitmap {
            val density = context.resources.displayMetrics.density
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widthDp = (options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160))
                .coerceIn(110, 320)
            val heightDp = (options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 64))
                .coerceIn(40, 140)

            val widthPx = (widthDp * density).roundToInt().coerceIn(220, 720)
            val heightPx = (heightDp * density).roundToInt().coerceIn(88, 320)
            val strokePx = (1.5f * density).coerceAtLeast(2f)
            val halfStroke = strokePx / 2f
            val cornerRadiusPx = min(32f * density, min(widthPx, heightPx) / 2f)

            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val rect = RectF(halfStroke, halfStroke, widthPx - halfStroke, heightPx - halfStroke)
            val innerRadius = (cornerRadiusPx - halfStroke).coerceAtLeast(0f)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    palette.bgStart, palette.bgEnd, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, innerRadius, innerRadius, fillPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                color = palette.borderColor
            }
            canvas.drawRoundRect(rect, innerRadius, innerRadius, borderPaint)

            return bitmap
        }

        private fun blendColors(from: Int, to: Int, ratio: Float): Int {
            val r = ratio.coerceIn(0f, 1f)
            val inv = 1f - r
            val a = (AndroidColor.alpha(from) * inv + AndroidColor.alpha(to) * r).roundToInt()
            val red = (AndroidColor.red(from) * inv + AndroidColor.red(to) * r).roundToInt()
            val green = (AndroidColor.green(from) * inv + AndroidColor.green(to) * r).roundToInt()
            val blue = (AndroidColor.blue(from) * inv + AndroidColor.blue(to) * r).roundToInt()
            return AndroidColor.argb(a, red, green, blue)
        }

        private fun withAlpha(color: Int, alphaFraction: Float): Int {
            val a = (255 * alphaFraction.coerceIn(0f, 1f)).roundToInt()
            return AndroidColor.argb(a, AndroidColor.red(color), AndroidColor.green(color), AndroidColor.blue(color))
        }
    }
}
