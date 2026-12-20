package app.uuob.calendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import app.uuob.kit.UuobAlerts
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * The "Up next" widget: today and tomorrow side by side, the same hours of
 * both (from just before now), with what is coming up in Calendar (see
 * Upcoming for where the list comes from): events as blocks as long as they
 * last, a red line at the time now, and events for the whole day as a chip
 * above each day. It is drawn as one picture; a tap opens
 * Calendar. Drawn again when the list changes, the clock or time zone
 * changes, when Calendar goes to the background, and at every minute on the
 * clock while the phone is awake (and as soon as it wakes, if one passed
 * while it slept): the line for now is labelled to the minute.
 */
class UpNext : AppWidgetProvider() {
  companion object {
    private const val REDRAW = "app.uuob.calendar.REDRAW"
    private const val STEP = 60 * 1000L

    fun refresh(ctx: Context) {
      val m = AppWidgetManager.getInstance(ctx)
      val ids = m.getAppWidgetIds(ComponentName(ctx, UpNext::class.java))
      for (id in ids) draw(ctx, m, id)
      tick(ctx, ids.isNotEmpty())
    }

    /**
     * The next redraw, at the next minute on the clock (the line for now
     * moves). It never wakes the phone: one due while it slept comes as soon as
     * it wakes. "Allow while idle": Android holds back plain alarms of an app
     * that isn't open (a few an hour at most), which left the line minutes
     * behind; these have their own, larger allowance.
     */
    private fun tick(ctx: Context, on: Boolean) {
      val again = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, UpNext::class.java).setAction(REDRAW), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
      val am = ctx.getSystemService(AlarmManager::class.java)
      if (!on) return am.cancel(again)
      val next = (System.currentTimeMillis() / STEP + 1) * STEP
      if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC, next, again)
      else am.setAndAllowWhileIdle(AlarmManager.RTC, next, again)
    }

    private fun draw(ctx: Context, m: AppWidgetManager, id: Int) {
      val o = m.getAppWidgetOptions(id)
      val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: 320
      val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: 180
      // Drawn light and dark: the phone shows the one for its mode, also after it changes.
      val t = Timeline(ctx, w, h, night = false)
      val views = RemoteViews(ctx.packageName, R.layout.widget_up_next)
      views.setImageViewBitmap(R.id.timeline_day, t.bitmap)
      views.setImageViewBitmap(R.id.timeline_night, Timeline(ctx, w, h, night = true).bitmap)
      val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      views.setOnClickPendingIntent(R.id.widget, PendingIntent.getActivity(ctx, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
      m.updateAppWidget(id, views)
    }
  }

  override fun onUpdate(ctx: Context, m: AppWidgetManager, ids: IntArray) {
    Upcoming.askIfNone(ctx)
    for (id in ids) draw(ctx, m, id)
    tick(ctx, true)
  }

  override fun onAppWidgetOptionsChanged(ctx: Context, m: AppWidgetManager, id: Int, options: Bundle) = draw(ctx, m, id)

  override fun onDisabled(ctx: Context) = tick(ctx, false)

  override fun onReceive(ctx: Context, intent: Intent) {
    when (intent.action) {
      REDRAW, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> refresh(ctx)
      else -> super.onReceive(ctx, intent)
    }
  }
}

/**
 * The picture, `wDp` × `hDp`: a band on top (each day, and its all-day
 * events) and then the hours from just before now, all of the same height,
 * with a column for today and one for tomorrow.
 */
private class Timeline(val ctx: Context, wDp: Int, hDp: Int, val night: Boolean) {
  val d = ctx.resources.displayMetrics.density
  // UUOB's colours (uuob/ui/tokens.css; the background is res/values*/widget_colors.xml).
  val text = (if (night) 0xFFF5F5F7 else 0xFF1D1D1F).toInt()
  val text2 = alpha(text, 0.62f)
  val accent = (if (night) 0xFF0A84FF else 0xFF007AFF).toInt()
  val red = (if (night) 0xFFFF453A else 0xFFFF3B30).toInt()
  val bitmap: Bitmap = Bitmap.createBitmap((wDp * d).toInt(), (hDp * d).toInt(), Bitmap.Config.ARGB_8888)

  fun dp(v: Float) = v * d
  fun sp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, ctx.resources.displayMetrics)
  fun paint(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = sp(size)
    this.color = color
    typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
  }
  fun alpha(c: Int, a: Float) = Color.argb((a * 255).toInt(), Color.red(c), Color.green(c), Color.blue(c))
  /** `c` lightly over the widget's background, solid (the hour lines don't show through). */
  val bg = (if (night) 0xFF1C1C1F else 0xFFFFFFFF).toInt()
  fun tinted(c: Int): Int {
    val mix = { a: Int, b: Int -> (a * tint + b * (1 - tint)).toInt() }
    return Color.rgb(mix(Color.red(c), Color.red(bg)), mix(Color.green(c), Color.green(bg)), mix(Color.blue(c), Color.blue(bg)))
  }
  fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

  /** The calendar colours (uuob/ui/tokens.css), light and dark. */
  fun color(name: String): Int = when (name) {
    "red" -> if (night) 0xFFFF453A else 0xFFFF3B30
    "orange" -> if (night) 0xFFFF9F0A else 0xFFFF9500
    "yellow" -> if (night) 0xFFFFD60A else 0xFFFFCC00
    "green" -> if (night) 0xFF30D158 else 0xFF34C759
    "teal" -> if (night) 0xFF40C8E0 else 0xFF30B0C7
    "purple" -> if (night) 0xFFBF5AF2 else 0xFFAF52DE
    "pink" -> if (night) 0xFFFF375F else 0xFFFF2D55
    else -> if (night) 0xFF0A84FF else 0xFF007AFF
  }.toInt()

  val tint = if (night) 0.32f else 0.2f

  init {
    val c = Canvas(bitmap)
    val hour12 = Upcoming.hour12(ctx)
    val now = System.currentTimeMillis()
    val midnight = { daysOn: Int -> Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
      add(Calendar.DATE, daysOn)
    }.timeInMillis }
    val items = Upcoming.items(ctx).filter { it.end == null || it.end > now }

    // Bands: the top one (the days and their all-day events), then an hour each (about 46dp).
    val bands = (hDp / 46).coerceIn(4, 15)
    val band = bitmap.height.toFloat() / bands
    val hours = bands - 1
    // The hours shown, the same in both days: from just before now, but not past midnight
    // (late in the evening it shows the day's last hours).
    val nowCal = Calendar.getInstance().apply { timeInMillis = now }
    val nowHour = nowCal.get(Calendar.HOUR_OF_DAY) - (if (hours >= 4 && nowCal.get(Calendar.MINUTE) < 30) 1 else 0)
    val firstHour = nowHour.coerceIn(0, maxOf(0, 24 - hours))
    val shown = minOf(hours, 24)
    /** When day `day` (0 today, 1 tomorrow) shows hour `h` on the clock (24: its end), also on a daylight saving day. */
    val at = { day: Int, h: Int -> Calendar.getInstance().apply {
      timeInMillis = midnight(day); set(Calendar.HOUR_OF_DAY, h)
    }.timeInMillis }

    val pad = dp(14f)
    val left = pad + dp(if (hour12) 50f else 40f)
    val right = bitmap.width - pad
    val gap = dp(6f)
    val colW = (right - left - gap) / 2

    // The hours: a label each, and a line across both days.
    val line = Paint().apply { color = alpha(text, 0.12f); strokeWidth = dp(1f) }
    val hourPaint = paint(12f, text2)
    val yNow = band + (now - at(0, firstHour)) / 3_600_000f * band
    for (i in 0 until shown) {
      val h = firstHour + i
      val label = when {
        hour12 && h == 12 -> "noon"
        hour12 -> "${(h + 11) % 12 + 1} ${if (h < 12) "AM" else "PM"}"
        else -> "$h:00"
      }
      val ly = band + i * band
      // An hour's label gives way to the time now when they would overlap.
      if (kotlin.math.abs(ly - yNow) > dp(16f)) c.drawText(label, pad, ly + hourPaint.textSize / 3, hourPaint)
      c.drawLine(left, ly, right, ly, line)
    }
    // A line between today and tomorrow, from the days' names down to the bottom.
    val mid = left + colW + gap / 2
    c.drawLine(mid, dp(6f), mid, band + shown * band, line)

    for (day in 0..1) {
      val x0 = left + day * (colW + gap)
      val x1 = x0 + colW
      val dayStart = midnight(day)
      val dayEnd = midnight(day + 1)
      val from = at(day, firstHour)
      val to = at(day, firstHour + shown)
      val y = { t: Long -> band + (t - from) / 3_600_000f * band }

      // The top band: the day, then a chip for its first all-day event (and how many more).
      val dayPaint = paint(13f, if (day == 0) accent else text2, bold = true)
      val name = SimpleDateFormat("EEE d", Locale.getDefault()).format(dayStart).uppercase(Locale.getDefault())
      c.drawText(name, x0 + dp(4f), band / 2 + dayPaint.textSize / 3, dayPaint)
      val chips = items.filter { !it.timed && it.start < dayEnd && (it.end ?: Long.MAX_VALUE) > dayStart }
      val chipPaint = paint(12f, text)
      val chipH = minOf(dp(24f), band - dp(8f))
      val cx = x0 + dp(4f) + dayPaint.measureText(name) + dp(8f)
      if (chips.isNotEmpty()) {
        val more = if (chips.size > 1) "+${chips.size - 1}" else ""
        val moreW = if (more.isEmpty()) 0f else chipPaint.measureText(more) + dp(6f)
        val room = x1 - cx - moreW
        if (room >= dp(44f)) {
          val label = TextUtils.ellipsize(chips[0].title, chipPaint, room - dp(14f), TextUtils.TruncateAt.END).toString()
          val r = RectF(cx, (band - chipH) / 2, cx + chipPaint.measureText(label) + dp(14f), (band + chipH) / 2)
          c.drawRoundRect(r, dp(7f), dp(7f), fill(tinted(color(chips[0].color))))
          c.drawText(label, cx + dp(7f), r.centerY() + chipPaint.textSize / 3, chipPaint)
          if (more.isNotEmpty()) c.drawText(more, r.right + dp(6f), band / 2 + chipPaint.textSize / 3, paint(12f, text2))
        } else c.drawText("+${chips.size}", cx, band / 2 + chipPaint.textSize / 3, paint(12f, text2))
      }

      // Events (one without an end as half an hour), stacked like sheets of paper where they
      // overlap, as in Calendar: each over the ones still on when it starts (at least 15 minutes
      // each), a level further right, and moved down just past their titles as far as its own
      // length allows. Earliest first, shorter first on a tie, so the longer one lies on top.
      // The order and who lies over whom go by the real times (as in Calendar); where a sheet is
      // drawn starts at the top of the hours shown at the earliest.
      class Block(val item: Upcoming.Item, val end: Long) { val a = maxOf(item.start, from); var depth = 0; var shift = 0f }
      val blocks = items.filter { it.timed }
        .map { Block(it, it.end ?: (it.start + 30 * 60_000L)) }
        .filter { it.end > from && it.item.start < to }
        .sortedWith(compareBy({ it.item.start }, { it.end }))
      val timePaint = paint(11f, text2)
      val titlePaint = paint(13f, text, bold = true)
      // A title's line (what a sheet on top moves down past), and the shortest a sheet is drawn.
      val title = dp(4f) + titlePaint.textSize * 1.25f
      val shortest = titlePaint.textSize + dp(8f)
      for ((k, bl) in blocks.withIndex()) {
        val under = blocks.subList(0, k).filter { maxOf(it.end, it.item.start + 15 * 60_000L) > bl.item.start }
        bl.depth = under.maxOfOrNull { it.depth + 1 } ?: 0
        // Its whole length counts, also past the hours shown (the part below is cut off).
        val room = maxOf(0f, y(bl.end) - y(bl.a) - dp(2f) - shortest)
        bl.shift = minOf(room, maxOf(0f, under.maxOfOrNull { y(it.a) + it.shift + title - y(bl.a) } ?: 0f))
      }
      val bottom = band + shown * band
      // About 14dp a level at first, every level still apart, never past 55% of the day (as in Calendar).
      val cap = colW * 0.55f
      for (bl in blocks) {
        val col = color(bl.item.color)
        val indent = if (bl.depth > 0 && cap > 0) cap * (1 - kotlin.math.exp(-dp(14f) * bl.depth / cap)) else 0f
        val height = maxOf(shortest, y(bl.end) - y(bl.a) - dp(2f) - bl.shift)
        // Past the hours shown it is cut off (a sheet moved down there may not show at all),
        // so the title of the earlier one above it stays readable.
        val top = y(bl.a) + dp(1f) + bl.shift
        if (top >= bottom - dp(2f)) continue
        val r = RectF(x0 + dp(2f) + indent, top, x1 - dp(2f), minOf(top + height, bottom))
        // Solid, so a sheet on top hides the ones under it; one on top has a light shadow and an edge of the background.
        val deep = bl.depth > 0
        c.drawRoundRect(r, dp(5f), dp(5f), fill(tinted(col)).apply { if (deep) setShadowLayer(dp(2f), 0f, dp(1f), alpha(Color.BLACK, 0.28f)) })
        c.save()
        c.clipRect(r)
        c.drawRect(r.left, r.top, r.left + dp(3f), r.bottom, fill(col))
        val tx = r.left + dp(7f)
        val room = r.right - tx - dp(3f)
        val time = Upcoming.clock(bl.item.start, hour12)
        if (r.height() >= titlePaint.textSize + timePaint.textSize + dp(10f)) {
          c.drawText(TextUtils.ellipsize(bl.item.title, titlePaint, room, TextUtils.TruncateAt.END).toString(), tx, r.top + dp(4f) + titlePaint.textSize, titlePaint)
          c.drawText(TextUtils.ellipsize(time, timePaint, room, TextUtils.TruncateAt.END).toString(), tx, r.top + dp(7f) + titlePaint.textSize + timePaint.textSize, timePaint)
        } else {
          c.drawText(TextUtils.ellipsize(bl.item.title, titlePaint, room, TextUtils.TruncateAt.END).toString(), tx, r.centerY() + titlePaint.textSize / 3, titlePaint)
        }
        c.restore()
        if (deep) {
          val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(1f); color = bg }
          val half = dp(0.5f)
          c.drawRoundRect(RectF(r.left + half, r.top + half, r.right - half, r.bottom - half), dp(5f), dp(5f), edge)
        }
      }
    }

    // Now: a red line with a dot across today, and the time, if it is in the hours shown.
    if (yNow >= band && yNow <= bitmap.height) {
      val nowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red; strokeWidth = dp(1.5f) }
      c.drawLine(left, yNow, left + colW, yNow, nowPaint)
      c.drawCircle(left, yNow, dp(4f), nowPaint)
      val clockPaint = paint(12f, red, bold = true)
      c.drawText(Upcoming.clock(now, hour12).replace(" ", "\u2009"), pad, yNow + clockPaint.textSize / 3, clockPaint)
    }
  }
}
