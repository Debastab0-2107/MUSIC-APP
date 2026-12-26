package com.example.mymusic.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.BitmapShader
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.mymusic.MainActivity
import com.example.mymusic.R
import com.example.mymusic.player.LastSession
import kotlin.math.ceil
import kotlin.math.min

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

    private const val TITLE_GAP_DP = 22f

    /**
     * Where everything sits, in dp, for one widget of a given size.
     * The big record is on the left and pops out above the card; the card is lower right;
     * the tonearm pivots just right of the record; the text sits to the right of the arm.
     */
    private class Geo(val w: Float, val h: Float) {
        val compact = h < 100f                           // a one-row widget: smaller text and buttons
        val showPrev = w >= 175f                         // 2 columns: only play and next; 3-4 columns: all three
        val edge = 1.5f                                  // the record and card sit right on the widget border
        val r = min((h - 2f * edge) / 2.30f, w * (if (w < 135f) 0.20f else 0.24f))  // record radius (bigger = smaller number above)
        val cx = edge + r
        val cy = edge + r
        val cardTop = cy - 0.60f * r                     // the record sticks out above this line
        val cardBottom = h - edge
        val cardLeft = cx + 0.10f * r                    // starts behind the record
        val cardRight = w - edge
        val px = cx + 1.38f * r                          // tonearm pivot
        val py = cy + 0.92f * r
        val textLeft = px + (if (compact) 0.30f else 0.42f) * r
        val contentWidth = (cardRight - (if (compact) 6f else 8f) - textLeft).coerceAtLeast(40f)

        // Text and button sizes (dp).
        val titleH = if (compact) 13f else 20f
        val titleText = if (!compact) 14f else if (w >= 220f) 12.5f else if (w >= 135f) 10.5f else 9.5f
        val artistText = if (!compact) 10f else if (w >= 220f) 9.5f else 8f
        val buttonH = if (compact) 24f else 34f
        val buttonGap = if (compact) 2f else 6f
        val buttonPad = if (compact) 4f else 6f
        val padTop = if (compact) 3f else 6f
        val padBottom = if (compact) 3f else 6f
    }

    // Card colours (top, bottom, edge). They follow the cover of the song that is playing.
    private val defaultCard = Triple(Color.rgb(34, 38, 52), Color.rgb(16, 18, 26), Color.rgb(96, 104, 130))
    private var tintArt: Bitmap? = null
    private var tintCache = defaultCard

    private fun cardColors(art: Bitmap?): Triple<Int, Int, Int> {
        if (art == null) return defaultCard
        if (art === tintArt) return tintCache
        val small = Bitmap.createScaledBitmap(art, 12, 12, true)
        val hsv = FloatArray(3)
        var hx = 0.0
        var hy = 0.0
        var sSum = 0f
        var wSum = 0f
        for (x in 0 until 12) for (y in 0 until 12) {
            Color.colorToHSV(small.getPixel(x, y), hsv)
            val weight = hsv[1] * hsv[2] + 0.02f
            val rad = Math.toRadians(hsv[0].toDouble())
            hx += kotlin.math.cos(rad) * weight
            hy += kotlin.math.sin(rad) * weight
            sSum += hsv[1] * weight
            wSum += weight
        }
        val hue = ((Math.toDegrees(kotlin.math.atan2(hy, hx)) + 360.0) % 360.0).toFloat()
        val sat = (sSum / wSum).coerceIn(0.25f, 0.75f)
        val result = Triple(
            Color.HSVToColor(floatArrayOf(hue, sat, 0.40f)),
            Color.HSVToColor(floatArrayOf(hue, sat, 0.20f)),
            Color.HSVToColor(floatArrayOf(hue, sat * 0.5f, 0.78f))
        )
        tintArt = art
        tintCache = result
        return result
    }

    private fun geoFor(context: Context, manager: AppWidgetManager, id: Int): Geo {
        val o = manager.getAppWidgetOptions(id)
        val land = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var w = if (land) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        var h = if (land) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        if (w <= 0) w = 300
        if (h <= 0) h = 150
        return Geo(w.toFloat(), h.toFloat())
    }

    private fun widgetIds(context: Context): Pair<AppWidgetManager, IntArray> {
        val manager = AppWidgetManager.getInstance(context)
        return manager to manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
    }

    /** Puts the text and buttons inside the card, right of the tonearm, and sizes them for this widget. */
    private fun place(context: Context, views: RemoteViews, g: Geo) {
        val d = context.resources.displayMetrics.density
        val dip = TypedValue.COMPLEX_UNIT_DIP
        views.setViewPadding(
            R.id.widget_content,
            (g.textLeft * d).toInt(),
            ((g.cardTop + g.padTop) * d).toInt(),
            ((g.w - g.cardRight + (if (g.compact) 6f else 8f)) * d).toInt(),
            ((g.h - g.cardBottom + g.padBottom) * d).toInt()
        )
        views.setViewLayoutHeight(R.id.widget_title_box, g.titleH, dip)
        views.setTextViewTextSize(R.id.widget_title, dip, g.titleText)
        views.setTextViewTextSize(R.id.widget_artist, dip, g.artistText)
        views.setViewLayoutHeight(R.id.widget_buttons, g.buttonH, dip)
        views.setViewLayoutWidth(R.id.widget_play, g.buttonH, dip)
        views.setViewLayoutMargin(R.id.widget_buttons, RemoteViews.MARGIN_TOP, g.buttonGap, dip)
        val bp = (g.buttonPad * d).toInt()
        views.setViewPadding(R.id.widget_prev, bp, bp, bp, bp)
        views.setViewPadding(R.id.widget_next, bp, bp, bp, bp)
        views.setViewLayoutWidth(R.id.widget_prev, g.buttonH, dip)
        views.setViewLayoutWidth(R.id.widget_next, g.buttonH, dip)
        // Narrow (2 columns): no previous button, only play/pause and next.
        views.setViewVisibility(R.id.widget_prev, if (g.showPrev) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_sp_a, if (g.showPrev) View.VISIBLE else View.GONE)
    }

    fun show(context: Context, state: WidgetState) {
        val (manager, ids) = widgetIds(context)
        if (ids.isEmpty()) return
        val geos = ids.map { geoFor(context, manager, it) }

        // A full redraw would restart the sliding title, so send it only when something changed.
        val shown = "${state.title}|${state.artist}|${state.playing}|" +
                ids.indices.joinToString { "${ids[it]}:${geos[it].w.toInt()}x${geos[it].h.toInt()}" }
        val full = shown != lastShown
        lastShown = shown

        ids.forEachIndexed { i, id ->
            val g = geos[i]
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            views.setImageViewBitmap(R.id.widget_deck, drawDeck(context, g, state.art, state.progress, state.arm))
            if (!full) {
                manager.partiallyUpdateAppWidget(id, views)
                return@forEachIndexed
            }
            place(context, views, g)
            setTitle(context, views, state.title, g)
            views.setTextViewText(R.id.widget_artist, state.artist)
            views.setImageViewResource(R.id.widget_play, if (state.playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
            views.setContentDescription(R.id.widget_play, if (state.playing) "Pause" else "Play")
            views.setOnClickPendingIntent(R.id.widget_prev, command(context, MusicWidgetProvider.ACTION_PREVIOUS))
            views.setOnClickPendingIntent(R.id.widget_play, command(context, MusicWidgetProvider.ACTION_PLAY_PAUSE))
            views.setOnClickPendingIntent(R.id.widget_next, command(context, MusicWidgetProvider.ACTION_NEXT))
            views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
            manager.updateAppWidget(id, views)
        }
    }

    /**
     * A short name is plain text. A long one is drawn as one strip and cut into slices as wide
     * as the title area; sliding the slices one after another scrolls it without stopping.
     */
    private fun setTitle(context: Context, views: RemoteViews, title: String, g: Geo) {
        val density = context.resources.displayMetrics.density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = g.titleText * density
            typeface = Typeface.DEFAULT_BOLD
        }
        val width = (g.contentWidth * density).toInt().coerceAtLeast(1)
        val height = (g.titleH * density).toInt().coerceAtLeast(1)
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
        val (manager, ids) = widgetIds(context)
        if (ids.isEmpty()) return
        val last = LastSession.lastSong(context)
        for (id in ids) {
            val g = geoFor(context, manager, id)
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            place(context, views, g)
            setTitle(context, views, last?.title ?: "My Music", g)
            views.setTextViewText(R.id.widget_artist, if (last != null) "Tap play to resume" else "Tap to choose a song")
            views.setImageViewBitmap(R.id.widget_deck, drawDeck(context, g, null, 0f, 0f))
            views.setImageViewResource(R.id.widget_play, R.drawable.ic_w_play)
            views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
            val buttons = listOf(
                R.id.widget_prev to MusicWidgetProvider.ACTION_PREVIOUS,
                R.id.widget_play to MusicWidgetProvider.ACTION_PLAY_PAUSE,
                R.id.widget_next to MusicWidgetProvider.ACTION_NEXT
            )
            for ((viewId, action) in buttons) {
                views.setOnClickPendingIntent(viewId, if (last != null) resume(context, action) else openApp(context))
            }
            manager.updateAppWidget(id, views)
        }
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
     * Paints the whole picture in dp units (then scaled to pixels): the card, the big
     * record that stands out above it with the song's cover as its label, and the tonearm.
     * [arm] goes from 0 (paused: arm stands up beside the record) to 1 (playing: needle on the record).
     */
    private fun drawDeck(context: Context, g: Geo, art: Bitmap?, progress: Float, arm: Float): Bitmap {
        val s = min(context.resources.displayMetrics.density, 2.2f)
        val bitmap = Bitmap.createBitmap(
            (g.w * s).toInt().coerceAtLeast(1),
            (g.h * s).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.scale(s, s)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = g.r
        val cx = g.cx
        val cy = g.cy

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

        // ── The card (lower right), partly hidden behind the record. Its colour follows the cover.
        val card = RectF(g.cardLeft, g.cardTop, g.cardRight, g.cardBottom)
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = Color.argb(110, 0, 0, 0)
        paint.maskFilter = BlurMaskFilter(4f * s, BlurMaskFilter.Blur.NORMAL)
        canvas.drawRoundRect(RectF(card).apply { offset(0f, 2f) }, 12f, 12f, paint)
        paint.maskFilter = null
        val (cardTopColor, cardBottomColor, cardEdgeColor) = cardColors(art)
        paint.shader = LinearGradient(0f, card.top, 0f, card.bottom, cardTopColor, cardBottomColor, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(card, 12f, 12f, paint)
        stroke(cardEdgeColor, 1.5f)
        canvas.drawRoundRect(card, 12f, 12f, paint)

        // ── The record: shadow and a lighter rim make it look raised above the card.
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = Color.argb(160, 0, 0, 0)
        paint.maskFilter = BlurMaskFilter(0.10f * r * s, BlurMaskFilter.Blur.NORMAL)
        canvas.drawCircle(cx + 0.04f * r, cy + 0.10f * r, r, paint)
        fill(Color.rgb(70, 72, 78), cx, cy + 0.06f * r, r)
        fill(Color.rgb(12, 12, 14), cx, cy, r)

        stroke(Color.argb(32, 255, 255, 255), 0.5f)
        var groove = r * 0.56f
        while (groove < r - 0.03f * r) {
            canvas.drawCircle(cx, cy, groove, paint)
            groove += 0.04f * r
        }
        // Two soft bands of light across the record.
        paint.strokeWidth = r * 0.46f
        paint.shader = SweepGradient(
            cx, cy,
            intArrayOf(0x00FFFFFF, 0x45FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x45FFFFFF, 0x00FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.12f, 0.25f, 0.5f, 0.62f, 0.75f, 1f)
        )
        canvas.drawCircle(cx, cy, r * 0.75f, paint)
        stroke(Color.argb(150, 210, 212, 218), 1.2f)
        canvas.drawCircle(cx, cy, r - 0.6f, paint)

        // The cover of the song as the label, then the spindle.
        val label = r * 0.50f
        if (art != null) {
            val scale = 2f * label / min(art.width, art.height)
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
        stroke(Color.rgb(205, 207, 212), 1.5f)
        canvas.drawCircle(cx, cy, label, paint)
        fill(Color.rgb(225, 227, 230), cx, cy, 0.055f * r)
        fill(Color.rgb(60, 62, 66), cx, cy, 0.02f * r)

        // Song progress around the edge.
        val ring = RectF(cx - r + 0.04f * r, cy - r + 0.04f * r, cx + r - 0.04f * r, cy + r - 0.04f * r)
        stroke(Color.rgb(255, 181, 71), (0.045f * r).coerceAtLeast(2f))
        canvas.drawArc(ring, -90f, 360f * progress, false, paint)

        // ── The tonearm. u is its size relative to the record.
        val u = r / 58f
        val px = g.px
        val py = g.py
        val len = 1.75f * r

        fill(Color.argb(90, 0, 0, 0), px, py + 2f * u, 11f * u)
        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.shader = LinearGradient(px - 10f * u, py - 10f * u, px + 10f * u, py + 10f * u, Color.WHITE, Color.rgb(80, 82, 88), Shader.TileMode.CLAMP)
        canvas.drawCircle(px, py, 10f * u, paint)
        fill(Color.rgb(50, 52, 56), px, py, 6.5f * u)

        // Degrees left of upright: -4 is parked (standing up); playing, it lies on the record and creeps inward.
        val onRecord = 28f + 6f * progress
        val angle = -4f + (onRecord + 4f) * arm

        canvas.save()
        canvas.rotate(-angle, px, py)
        stroke(Color.rgb(190, 192, 198), 8f * u)
        canvas.drawLine(px, py + 3f * u, px, py + 13f * u, paint)            // counterweight
        val tube = Path().apply {
            moveTo(px, py)
            cubicTo(px + 6f * u, py - 0.33f * len, px + 6f * u, py - 0.70f * len, px, py - 0.93f * len)
            lineTo(px, py - len + 14f * u)
        }
        stroke(Color.rgb(70, 72, 80), 5f * u)
        canvas.drawPath(tube, paint)
        stroke(Color.rgb(232, 234, 237), 3.2f * u)
        canvas.drawPath(tube, paint)
        // Head with two dark slots.
        val head = RectF(px - 6.5f * u, py - len, px + 6.5f * u, py - len + 17f * u)
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = Color.rgb(222, 224, 229)
        canvas.drawRoundRect(head, 3f * u, 3f * u, paint)
        stroke(Color.rgb(70, 72, 80), 0.8f * u)
        canvas.drawRoundRect(head, 3f * u, 3f * u, paint)
        stroke(Color.rgb(40, 42, 46), 2f * u)
        canvas.drawLine(px - 2.4f * u, py - len + 4f * u, px - 2.4f * u, py - len + 12f * u, paint)
        canvas.drawLine(px + 2.4f * u, py - len + 4f * u, px + 2.4f * u, py - len + 12f * u, paint)
        canvas.restore()

        fill(Color.rgb(235, 236, 239), px, py, 4.5f * u)
        fill(Color.rgb(70, 72, 76), px, py, 1.8f * u)
        return bitmap
    }
}