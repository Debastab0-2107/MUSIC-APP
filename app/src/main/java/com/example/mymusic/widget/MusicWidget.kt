package com.example.mymusic.widget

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

    fun show(context: Context, state: WidgetState) {
        val views = RemoteViews(context.packageName, R.layout.widget_music)
        views.setTextViewText(R.id.widget_title, state.title)
        views.setTextViewText(R.id.widget_artist, state.artist)
        views.setImageViewBitmap(R.id.widget_deck, drawDeck(state.art, state.progress, state.arm))
        views.setImageViewResource(R.id.widget_play, if (state.playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
        views.setContentDescription(R.id.widget_play, if (state.playing) "Pause" else "Play")
        views.setOnClickPendingIntent(R.id.widget_prev, command(context, MusicWidgetProvider.ACTION_PREVIOUS))
        views.setOnClickPendingIntent(R.id.widget_play, command(context, MusicWidgetProvider.ACTION_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.widget_next, command(context, MusicWidgetProvider.ACTION_NEXT))
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
        update(context, views)
    }

    /** Nothing is playing and the service is off, so every button opens the app. */
    fun showIdle(context: Context) {
        val views = RemoteViews(context.packageName, R.layout.widget_music)
        views.setTextViewText(R.id.widget_title, "My Music")
        views.setTextViewText(R.id.widget_artist, "Tap to choose a song")
        views.setImageViewBitmap(R.id.widget_deck, drawDeck(null, 0f, 0f))
        views.setImageViewResource(R.id.widget_play, R.drawable.ic_w_play)
        for (id in listOf(R.id.widget_root, R.id.widget_prev, R.id.widget_play, R.id.widget_next)) {
            views.setOnClickPendingIntent(id, openApp(context))
        }
        update(context, views)
    }

    private fun update(context: Context, views: RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicWidgetProvider::class.java))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, views)
    }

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

    /** Record, progress ring and tonearm, drawn on a 320 x 320 picture. */
    private fun drawDeck(art: Bitmap?, progress: Float, arm: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = 148f
        val cy = 166f
        val r = 124f

        fun fill(color: Int, x: Float, y: Float, radius: Float) {
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = color
            canvas.drawCircle(x, y, radius, paint)
        }
        fun stroke(color: Int, width: Float) {
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = width
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = color
        }

        // Well, record and grooves.
        fill(Color.argb(90, 0, 0, 0), cx, cy + 5f, r + 14f)
        fill(Color.rgb(96, 98, 102), cx, cy, r + 13f)
        fill(Color.rgb(12, 12, 14), cx, cy, r)
        stroke(Color.argb(28, 255, 255, 255), 1f)
        var groove = r * 0.58f
        while (groove < r - 4f) {
            canvas.drawCircle(cx, cy, groove, paint)
            groove += 5f
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.45f
        paint.shader = SweepGradient(
            cx, cy,
            intArrayOf(0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x30FFFFFF, 0x00FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.12f, 0.25f, 0.5f, 0.62f, 0.75f, 1f)
        )
        canvas.drawCircle(cx, cy, r * 0.76f, paint)

        // Album art label and spindle.
        val label = r * 0.54f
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

        // Progress ring around the record.
        val ring = RectF(cx - r - 8f, cy - r - 8f, cx + r + 8f, cy + r + 8f)
        stroke(Color.argb(70, 255, 255, 255), 7f)
        canvas.drawOval(ring, paint)
        stroke(Color.rgb(255, 181, 71), 7f)
        canvas.drawArc(ring, -90f, 360f * progress, false, paint)

        // Tonearm: swings in from the right edge as arm goes from 0 to 1.
        val px = 280f
        val py = 44f
        fill(Color.argb(90, 0, 0, 0), px, py + 4f, 32f)
        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.shader = LinearGradient(px - 30f, py - 30f, px + 30f, py + 30f, Color.WHITE, Color.rgb(80, 82, 88), Shader.TileMode.CLAMP)
        canvas.drawCircle(px, py, 30f, paint)
        fill(Color.rgb(50, 52, 56), px, py, 19f)

        canvas.save()
        canvas.rotate(-21f * (1f - arm), px, py)
        val tube = android.graphics.Path().apply {
            moveTo(px, py)
            cubicTo(296f, 100f, 296f, 150f, 278f, 184f)
            lineTo(236f, 226f)
        }
        stroke(Color.rgb(90, 93, 100), 13f)
        canvas.drawPath(tube, paint)
        stroke(Color.rgb(232, 234, 237), 8f)
        canvas.drawPath(tube, paint)
        stroke(Color.rgb(190, 192, 198), 22f)
        canvas.drawLine(px - 3f, py - 16f, px - 8f, py - 36f, paint)
        stroke(Color.rgb(215, 217, 222), 24f)
        paint.strokeCap = Paint.Cap.BUTT
        canvas.drawLine(241f, 221f, 214f, 248f, paint)
        fill(Color.rgb(30, 31, 34), 219f, 243f, 7f)
        canvas.restore()

        fill(Color.rgb(235, 236, 239), px, py, 11f)
        fill(Color.rgb(70, 72, 76), px, py, 4f)
        return bitmap
    }
}