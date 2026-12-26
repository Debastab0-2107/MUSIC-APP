package com.example.mymusic.widget

import com.example.mymusic.player.LastSession
import kotlin.math.ceil
import android.graphics.Typeface
import android.view.View
import android.graphics.BlurMaskFilter
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.widget.RemoteViews
import com.example.mymusic.MainActivity
import com.example.mymusic.R

internal class WidgetState(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val progress: Float,
    val arm: Float
)

/** Builds what the home-screen widget shows. */
internal object MusicWidget {

    /** What the text and buttons showed last, so ticks only redraw the record. */
    private var lastShown: String? = null

    // Must match the title area in widget_music.xml.
    private const val TITLE_WIDTH_DP = 80f
    private const val TITLE_HEIGHT_DP = 15f
    private const val TITLE_TEXT_DP = 11f
    private const val TITLE_GAP_DP = 22f

    fun show(context: Context, state: WidgetState) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = RemoteViews(context.packageName, R.layout.widget_music)
        views.setImageViewBitmap(R.id.widget_deck, drawDeck(state.art, state.progress, state.arm))

        // A full redraw would restart the sliding title, so send it only when something changed.
        val shown = "${state.title}|${state.artist}|${state.playing}|${ids.contentToString()}"
        if (shown == lastShown) {
            manager.partiallyUpdateAppWidget(ids, views)
            return
        }
        lastShown = shown

        setTitle(context, views, state.title)
        views.setTextViewText(R.id.widget_artist, state.artist)
        views.setImageViewResource(R.id.widget_play, if (state.playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        views.setContentDescription(R.id.widget_play, if (state.playing) "Pause" else "Play")
        views.setOnClickPendingIntent(R.id.widget_prev, command(context, MusicWidgetProvider.ACTION_PREVIOUS))
        views.setOnClickPendingIntent(R.id.widget_play, command(context, MusicWidgetProvider.ACTION_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.widget_next, command(context, MusicWidgetProvider.ACTION_NEXT))
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
        manager.updateAppWidget(ids, views)
    }

    /**
     * A short name is plain text. A long one is drawn as one strip and cut into slices as wide
     * as the title area; sliding the slices one after another scrolls it without stopping.
     */
    private fun setTitle(context: Context, views: RemoteViews, title: String) {
        val density = context.resources.displayMetrics.density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = TITLE_TEXT_DP * density
            typeface = Typeface.DEFAULT_BOLD
        }
        val width = (TITLE_WIDTH_DP * density).toInt()
        val height = (TITLE_HEIGHT_DP * density).toInt()
        val textWidth = paint.measureText(title)

        views.removeAllViews(R.id.widget_title_flipper)
        if (textWidth <= width - 4 * density) {
            views.setViewVisibility(R.id.widget_title_flipper, View.GONE)
            views.setViewVisibility(R.id.widget_title, View.VISIBLE)
            views.setTextViewText(R.id.widget_title, title)
            return
        }
        views.setViewVisibility(R.id.widget_title, View.GONE)
        views.setViewVisibility(R.id.widget_title_flipper, View.VISIBLE)
        views.setContentDescription(R.id.widget_title_flipper, title)

        // Capped so that an extremely long name cannot make the update too large.
        val slices = ceil((textWidth + TITLE_GAP_DP * density) / width).toInt().coerceIn(2, 12)
        val baseline = height / 2f - (paint.ascent() + paint.descent()) / 2f
        for (i in 0 until slices) {
            val slice = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(slice).drawText(title, -i * width.toFloat(), baseline, paint)
            val page = RemoteViews(context.packageName, R.layout.widget_title_page)
            page.setImageViewBitmap(R.id.widget_title_page, slice)
            views.addView(R.id.widget_title_flipper, page)
        }
    }

    /** The service is off. The buttons resume the last song; with no last song they open the app. */
    fun showIdle(context: Context) {
        lastShown = null
        val views = RemoteViews(context.packageName, R.layout.widget_music)
        val last = LastSession.lastSong(context)
        setTitle(context, views, last?.title ?: "My Music")
        views.setTextViewText(R.id.widget_artist, if (last != null) "Tap play to resume" else "Tap to choose a song")
        views.setImageViewBitmap(R.id.widget_deck, drawDeck(null, 0f, 0f))
        views.setImageViewResource(R.id.widget_play, R.drawable.ic_w_play)
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
        val buttons = listOf(
            R.id.widget_prev to MusicWidgetProvider.ACTION_PREVIOUS,
            R.id.widget_play to MusicWidgetProvider.ACTION_PLAY_PAUSE,
            R.id.widget_next to MusicWidgetProvider.ACTION_NEXT
        )
        for ((id, action) in buttons) {
            views.setOnClickPendingIntent(id, if (last != null) resume(context, action) else openApp(context))
        }
        update(context, views)
    }

    private fun update(context: Context, views: RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, views)
    }

    private fun resume(context: Context, action: String): PendingIntent = PendingIntent.getForegroundService(
        context,
        2,
        MusicWidgetProvider.resumeIntent(context, action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        1,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_OPEN_PLAYER, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun command(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, MusicWidgetProvider::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /**
     * A thick record with its shadow, and a tonearm that pivots from below. [arm] goes from
     * 0 (standing upright beside the record) to 1 (needle on it). Drawn on 380 x 320, with room
     * for the whole arm in both positions.
     */
    private fun drawDeck(art: Bitmap?, progress: Float, arm: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(380, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = 147f
        val cy = 149f
        val r = 146f

        fun fill(color: Int, x: Float, y: Float, radius: Float) {
            paint.shader = null
            paint.maskFilter = null
            paint.style = Paint.Style.FILL
            paint.color = color
            canvas.drawCircle(x, y, radius, paint)
        }
        fun stroke(color: Int, width: Float) {
            paint.shader = null
            paint.maskFilter = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = width
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = color
        }

        // Soft shadow and a visible edge make the record stand out from the card.
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(150, 0, 0, 0)
        paint.maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
        canvas.drawCircle(cx + 5f, cy + 14f, r, paint)
        fill(Color.rgb(70, 72, 78), cx, cy + 9f, r)
        fill(Color.rgb(12, 12, 14), cx, cy, r)

        stroke(Color.argb(32, 255, 255, 255), 1f)
        var groove = r * 0.56f
        while (groove < r - 4f) {
            canvas.drawCircle(cx, cy, groove, paint)
            groove += 6f
        }
        paint.strokeWidth = r * 0.46f
        paint.shader = SweepGradient(
            cx, cy,
            intArrayOf(0x00FFFFFF, 0x45FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x45FFFFFF, 0x00FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.12f, 0.25f, 0.5f, 0.62f, 0.75f, 1f)
        )
        canvas.drawCircle(cx, cy, r * 0.75f, paint)
        stroke(Color.argb(150, 210, 212, 218), 2.5f)
        canvas.drawCircle(cx, cy, r - 1f, paint)

        // Cover art label and spindle.
        val label = r * 0.50f
        if (art != null) {
            val scale = 2f * label / minOf(art.width, art.height)
            val shader = BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            shader.setLocalMatrix(Matrix().apply {
                setScale(scale, scale)
                postTranslate(cx - art.width * scale / 2f, cy - art.height * scale / 2f)
            })
            paint.style = Paint.Style.FILL
            paint.color = Color.BLACK
            paint.shader = shader
            canvas.drawCircle(cx, cy, label, paint)
        } else {
            fill(Color.rgb(230, 207, 154), cx, cy, label)
        }
        stroke(Color.rgb(205, 207, 212), 3f)
        canvas.drawCircle(cx, cy, label, paint)
        fill(Color.rgb(225, 227, 230), cx, cy, 8f)
        fill(Color.rgb(60, 62, 66), cx, cy, 3f)

        // Song progress around the edge.
        val ring = RectF(cx - r + 6f, cy - r + 6f, cx + r - 6f, cy + r - 6f)
        stroke(Color.rgb(255, 181, 71), 6f)
        canvas.drawArc(ring, -90f, 360f * progress, false, paint)

        // Tonearm pivot, at the bottom right of the record.
        val px = 322f
        val py = 268f
        fill(Color.argb(90, 0, 0, 0), px, py + 5f, 30f)
        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.shader = LinearGradient(px - 28f, py - 28f, px + 28f, py + 28f, Color.WHITE, Color.rgb(80, 82, 88), Shader.TileMode.CLAMP)
        canvas.drawCircle(px, py, 28f, paint)
        fill(Color.rgb(50, 52, 56), px, py, 18f)

        // Degrees left of upright: -4 is parked; on the record it creeps inward with the song.
        val onRecord = 24f + 10f * progress
        val angle = -4f + (onRecord + 4f) * arm

        canvas.save()
        canvas.rotate(-angle, px, py)
        stroke(Color.rgb(190, 192, 198), 22f)
        canvas.drawLine(px, py + 10f, px, py + 32f, paint)   // counterweight
        val tube = android.graphics.Path().apply {
            moveTo(px, py)
            cubicTo(px + 16f, py - 60f, px + 16f, py - 130f, px, py - 186f)
            lineTo(px, py - 204f)
        }
        stroke(Color.rgb(70, 72, 80), 13f)
        canvas.drawPath(tube, paint)
        stroke(Color.rgb(232, 234, 237), 8f)
        canvas.drawPath(tube, paint)
        // Head with two dark slots.
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(222, 224, 229)
        canvas.drawRoundRect(RectF(px - 16f, py - 236f, px + 16f, py - 194f), 7f, 7f, paint)
        stroke(Color.rgb(70, 72, 80), 2f)
        canvas.drawRoundRect(RectF(px - 16f, py - 236f, px + 16f, py - 194f), 7f, 7f, paint)
        stroke(Color.rgb(40, 42, 46), 5f)
        canvas.drawLine(px - 6f, py - 226f, px - 6f, py - 212f, paint)
        canvas.drawLine(px + 6f, py - 226f, px + 6f, py - 212f, paint)
        canvas.restore()

        fill(Color.rgb(235, 236, 239), px, py, 11f)
        fill(Color.rgb(70, 72, 76), px, py, 4f)
        return bitmap
    }
}