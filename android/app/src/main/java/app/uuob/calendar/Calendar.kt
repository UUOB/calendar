package app.uuob.calendar

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import kotlin.math.abs
import kotlin.math.exp
import kotlinx.coroutines.CoroutineScope
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import app.uuob.calendar.core.ago
import app.uuob.calendar.core.alertOptions
import app.uuob.calendar.core.asksScope
import app.uuob.calendar.core.beforeLabel
import app.uuob.calendar.core.card
import app.uuob.calendar.core.deleteCalendar
import app.uuob.calendar.core.deleteEvent
import app.uuob.calendar.core.dueSubscriptions
import app.uuob.calendar.core.editEvent
import app.uuob.calendar.core.exportCalendar
import app.uuob.calendar.core.importFiles
import app.uuob.calendar.core.moveCursor
import app.uuob.calendar.core.moveOldCalendars
import app.uuob.calendar.core.moveStart
import app.uuob.calendar.core.newEvent
import app.uuob.calendar.core.readFile
import app.uuob.calendar.core.saveCalendar
import app.uuob.calendar.core.saveDefaultAlert
import app.uuob.calendar.core.saveEmails
import app.uuob.calendar.core.saveDateFormat
import app.uuob.calendar.core.saveEvent
import app.uuob.calendar.core.saveSwitch
import app.uuob.calendar.core.switchWithList
import app.uuob.calendar.core.saveViewPrefs
import app.uuob.calendar.core.screen
import app.uuob.calendar.core.setAnswer
import app.uuob.calendar.core.setOwnAlert
import app.uuob.calendar.core.subscribe
import app.uuob.calendar.core.upcomingList
import app.uuob.calendar.core.refresh as refreshLink
import app.uuob.client.friendlyDate
import app.uuob.client.today
import app.uuob.kit.LocalDrawerMode
import app.uuob.kit.ColorSwatches
import app.uuob.kit.DateField
import app.uuob.kit.Narrow
import app.uuob.kit.PlusButton
import app.uuob.kit.Select
import app.uuob.kit.SheetTitle
import app.uuob.kit.Toast
import app.uuob.kit.pageFrame
import app.uuob.kit.Btn
import app.uuob.kit.BtnKind
import app.uuob.kit.Check
import app.uuob.kit.NumberWheel
import app.uuob.kit.IconRow
import app.uuob.kit.DetailSheet
import app.uuob.kit.EditSheet
import app.uuob.kit.Shortcuts
import app.uuob.kit.ShortcutsHost
import app.uuob.kit.SidebarScaffold
import app.uuob.kit.SettingsFoot
import app.uuob.kit.ProvideText
import app.uuob.kit.WebSwitch
import app.uuob.kit.SidebarRow
import app.uuob.kit.tint
import app.uuob.kit.TintKind
import app.uuob.kit.WebSheet
import app.uuob.kit.Colors
import app.uuob.kit.Icon24
import app.uuob.kit.IconBtn
import app.uuob.kit.Edge
import app.uuob.kit.SidebarAdd
import app.uuob.kit.ConfirmActions
import app.uuob.kit.FormActions
import app.uuob.kit.inkShift
import app.uuob.kit.Pill
import app.uuob.kit.SectionLabel
import app.uuob.kit.SidebarLabel
import app.uuob.kit.LocalSidebarToggle
import app.uuob.kit.leadShift
import app.uuob.kit.TitleRowHeight
import app.uuob.kit.Segmented
import app.uuob.kit.titleSize
import app.uuob.kit.titleSpacing
import app.uuob.kit.SettingsGroup
import app.uuob.kit.SettingsRow
import app.uuob.kit.SettingsSheet
import app.uuob.kit.Stack
import app.uuob.kit.TimeField
import app.uuob.kit.Tokens
import app.uuob.kit.Uuob
import app.uuob.kit.UuobSettings
import app.uuob.kit.WebField
import app.uuob.kit.WebSheet
import app.uuob.kit.objects
import app.uuob.kit.text
import app.uuob.kit.userMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Height of an hour in the grid. */
private val HOUR = 52.dp
private val COLORS = listOf("blue", "red", "orange", "yellow", "green", "teal", "purple", "pink")
private val VIEWS = listOf("1d" to "1 day", "2d" to "2 days", "3d" to "3 days", "4d" to "4 days", "5d" to "5 days", "6d" to "6 days", "1w" to "Week", "month" to "Month", "year" to "Year")

private fun JSONObject.arr(k: String): List<JSONObject> = objects(optJSONArray(k)?.toString())
private fun JSONObject.strs(k: String): List<String> = optJSONArray(k)?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()

/**
 * Calendar's state: every event, calendar and preference, kept live from
 * UUOB. What the screen shows comes from the core (core/src/app.rs,
 * `screen`); this reads, writes and remembers what the user is looking at.
 */
class CalendarModel(private val ctx: Context) {
  private val client get() = Uuob.client
  var data by mutableStateOf(JSONObject())
  var tasks by mutableStateOf("[]")
  /** The view on screen, kept on this device: Calendar opens on the one last used. */
  private val viewPrefs = ctx.getSharedPreferences("view", Context.MODE_PRIVATE)
  private var shownView by mutableStateOf(viewPrefs.getString("view", "") ?: "")
  /** The view shown; another one lets go of what was spread (no frame of it in the new view). */
  var view: String
    get() = shownView
    set(v) { if (v != shownView) unspread(); shownView = v }
  private var shownCursor by mutableStateOf(today())
  /** The day shown; another one lets go of what was spread. */
  var cursor: String
    get() = shownCursor
    set(v) { if (v != shownCursor) unspread(); shownCursor = v }
  /** The day spread out, its events side by side on a sheet over the days beside it (swipe sideways, or tap its date), until swiped back, Back, a tap beside it, or another day. */
  var spread by mutableStateOf<Spread?>(null)
  /** The days on screen that can spread out (overlapping events with room for their lanes). */
  var spreadable by mutableStateOf<Set<String>>(emptySet())
  /** The spring now moving `spread`, if any: a new one (or a drag) stops it. */
  var spreadJob: Job? = null
  var narrow by mutableStateOf(true)
  var hidden by mutableStateOf<List<String>?>(null)
  var showTasks by mutableStateOf<Boolean?>(null)
  var views by mutableStateOf<JSONObject?>(null)
  var now by mutableLongStateOf(System.currentTimeMillis())
  var eventsKnown by mutableStateOf(false)
  var prefsKnown by mutableStateOf(false)
  /** Changes to the view settings not yet saved, and a count of every change:
   *  a reload keeps what is on screen until the stored settings catch up. */
  private val prefsSaving = java.util.concurrent.atomic.AtomicInteger()
  private val prefsEdits = java.util.concurrent.atomic.AtomicInteger()
  private val prefsLock = Mutex()
  var note by mutableStateOf("")
  // What is open.
  var card by mutableStateOf<JSONObject?>(null)
  var editor by mutableStateOf<JSONObject?>(null)
  var scopeAsk by mutableStateOf<String?>(null)
  var calSheet by mutableStateOf<JSONObject?>(null)
  var calsOpen by mutableStateOf(false)
  var settingsOpen by mutableStateOf(false)
  var subscribing by mutableStateOf(false)
  var importItems by mutableStateOf<List<JSONObject>?>(null)
  var importResult by mutableStateOf<JSONObject?>(null)
  var busy by mutableStateOf("")
  private var refreshedOnce = false
  private var reloading: Job? = null
  private var upcomingJob: Job? = null

  private val main get() = data.arr("containers").firstOrNull { it.optBoolean("main") }?.optString("id") ?: "calendar"
  val events get() = data.optJSONArray("events")?.toString() ?: "[]"

  fun state(): JSONObject {
    val st = JSONObject(data.toString())
    st.put("view", view).put("cursor", cursor).put("narrow", narrow).put("year_ok", true)
      .put("sunday_first", UuobSettings.sundayFirst).put("hour12", UuobSettings.hour12).put("now", now)
      .put("tasks", JSONArray(tasks))
    hidden?.let { st.put("hidden", JSONArray(it)) }
    showTasks?.let { st.put("show_tasks", it) }
    views?.let { st.put("views", it) }
    return st
  }

  val screen by derivedStateOf { JSONObject(screen(state().toString())) }
  private fun range(): Pair<String, String> = screen.strs("days").let { (it.firstOrNull() ?: cursor) to (it.lastOrNull() ?: cursor) }
  val emails get() = JSONArray(screen.strs("emails")).toString()

  suspend fun start() {
    // What was seen last, at once; then UUOB's.
    data = JSONObject()
      .put("events", JSONArray(client.cachedAll("events"))).put("infos", JSONArray(client.cachedAll("calendar")))
      .put("containers", JSONArray(client.cachedContainers() ?: "[]"))
      .put("first", objects(client.cached("calendars", null)).firstOrNull { it.optString("id") == "personal" } ?: JSONObject.NULL)
      .put("prefs", JSONArray(client.cached("prefs", null) ?: "[]")).put("answers", JSONArray(client.cached("answers", null) ?: "[]"))
      .put("alerts", JSONArray(client.cached("alerts", null) ?: "[]")).put("subs", JSONArray(client.cached("subscriptions", null) ?: "[]"))
    Uuob.scope.launch { runCatching { moveOldCalendars(client) } }
    reload()
    Uuob.events.collect { e ->
      if (e.optString("type") == "changed" || (e.optString("type") == "state" && e.optString("state") == "connected")) {
        reloading?.cancel()
        reloading = Uuob.scope.launch { delay(150); reload() }
      }
    }
  }

  suspend fun reload() {
    val edits = prefsEdits.get()
    val d = JSONObject(data.toString())
    runCatching { d.put("containers", JSONArray(client.containers())) }
    val all = JSONObject(client.all("events"))
    d.put("events", all.getJSONArray("records"))
    d.put("infos", JSONObject(client.all("calendar")).getJSONArray("records"))
    runCatching { objects(client.load("calendars", null)).firstOrNull { it.optString("id") == "personal" }?.let { d.put("first", it) } }
    var prefsRead = false
    for ((k, c) in listOf("prefs" to "prefs", "answers" to "answers", "alerts" to "alerts", "subs" to "subscriptions")) {
      runCatching {
        d.put(k, JSONArray(client.load(c, null)))
        if (k == "prefs") prefsRead = true
      }
    }
    data = d
    if (all.optBoolean("complete")) eventsKnown = true
    if (prefsRead) {
      val first = !prefsKnown
      prefsKnown = true
      // What was read may be older than a tick made since (a change notice for
      // the first of several quick clicks): keep that until it's saved.
      if (prefsSaving.get() == 0 && edits == prefsEdits.get()) {
        hidden = null
        views = null
      }
      if (first && JSONObject(app.uuob.calendar.core.prefsOf(d.getJSONArray("prefs").toString())).optBoolean("show_tasks")) {
        runCatching { tasks = client.load("tasks", "tasks") }
      }
    }
    scheduleUpcoming()
    // Calendar links are read again when the app opens, at most every few hours.
    if (!refreshedOnce && prefsRead) {
      refreshedOnce = true
      val due = objects(dueSubscriptions(d.getJSONArray("subs").toString(), d.getJSONArray("containers").toString()))
      for (sub in due) runCatching { refreshLink(client, sub.optString("id"), sub.optString("url"), events, emails) }
    }
  }

  /** What is coming up is written 1.5 s after the last change, once everything has been read. */
  fun scheduleUpcoming() {
    if (!eventsKnown || !prefsKnown) return
    upcomingJob?.cancel()
    upcomingJob = Uuob.scope.launch {
      delay(1500)
      client.upcoming(upcomingList(state().toString()))
    }
  }

  /** A new calendar, in the next colour. */
  fun newCalendar() {
    val n = screen.arr("calendars").size
    calSheet = JSONObject().put("name", "").put("color", COLORS[(n + 1) % COLORS.size])
  }

  /** Saves a change to the view settings, after any still being saved, in the order made. */
  private fun savePrefs(work: suspend () -> Unit) {
    prefsEdits.incrementAndGet()
    prefsSaving.incrementAndGet()
    Uuob.scope.launch(start = CoroutineStart.UNDISPATCHED) {
      try {
        prefsLock.withLock { work() }
      } catch (e: Exception) {
        note = e.userMessage
      } finally {
        prefsSaving.decrementAndGet()
      }
    }
  }

  fun launch(work: suspend () -> Unit) {
    Uuob.scope.launch {
      try {
        work()
      } catch (e: Exception) {
        note = e.userMessage
      }
    }
  }

  fun show(v: String) {
    view = v
    keepView()
  }

  private fun keepView() = viewPrefs.edit().putString("view", view).apply()

  fun move(dir: Long) {
    cursor = moveCursor(screen.optString("view"), cursor, dir, UuobSettings.sundayFirst)
  }

  fun day(d: String) {
    cursor = d
    view = screen.optString("dayView")
    keepView()
  }

  fun open(key: String) {
    val (from, to) = range()
    card = JSONObject(card(state().toString(), key, from, to)).takeIf { it.length() > 0 }
  }

  fun edit(key: String) {
    val (from, to) = range()
    card = null
    editor = JSONObject(editEvent(state().toString(), key, from, to))
  }

  fun newEventOn(date: String?, start: String? = null, end: String? = null) {
    val d = date ?: today().let { t ->
      val days = screen.strs("days")
      if (screen.optString("view") == "month" || t in days) t else days.firstOrNull() ?: t
    }
    editor = JSONObject(newEvent(state().toString(), d, start, end))
  }

  fun save(ed: JSONObject, scope: String?) {
    val series = ed.optJSONObject("series") != null
    if (scope == null && series && asksScope(ed.toString())) {
      editor = ed
      scopeAsk = "save"
      return
    }
    editor = null
    scopeAsk = null
    val sc = scope ?: if (series) "all" else null
    launch { saveEvent(client, ed.toString(), sc, events, main) }
  }

  fun delete(ed: JSONObject, scope: String?) {
    if (scope == null && ed.optJSONObject("series") != null) {
      editor = ed
      scopeAsk = "delete"
      return
    }
    editor = null
    scopeAsk = null
    launch { deleteEvent(client, ed.toString(), scope, events, main) }
  }

  private fun replace(list: String, id: String, value: JSONObject?) {
    val items = data.arr(list).filter { it.optString("id") != id }.toMutableList()
    if (value != null) items += value.put("id", id)
    data = JSONObject(data.toString()).put(list, JSONArray(items))
  }

  fun answer(key: String, a: String) {
    replace("answers", key, JSONObject().put("answer", a))
    card = card?.let { JSONObject(it.toString()).put("answer", a) }
    scheduleUpcoming()
    launch { setAnswer(client, key, a) }
  }

  fun ownAlert(key: String, choice: String) {
    replace("alerts", key, if (choice == "default") null else JSONObject().put("before", if (choice == "none") false else choice.toLong()))
    scheduleUpcoming()
    launch { setOwnAlert(client, key, choice) }
  }

  fun toggleCal(id: String) {
    val h = screen.strs("hidden").toMutableList()
    if (id in h) h.remove(id) else h += id
    hidden = h
    val show = screen.optBoolean("showTasks")
    savePrefs { saveViewPrefs(client, JSONArray(h).toString(), show) }
  }

  fun toggleTasks() {
    val on = !screen.optBoolean("showTasks")
    val h = JSONArray(screen.strs("hidden")).toString()
    if (!on) {
      showTasks = false
      tasks = "[]"
      savePrefs { saveViewPrefs(client, h, false) }
      return
    }
    // Showing tasks needs read access to the Tasks app's container.
    launch {
      client.requestAccess("tasks", "read")
      tasks = client.load("tasks", "tasks")
      showTasks = true
      saveViewPrefs(client, h, true)
    }
  }

  fun saveCal(sheet: JSONObject) {
    calSheet = null
    launch { saveCalendar(client, sheet.toString(), data.optJSONArray("infos").toString(), screen.optJSONArray("calendars").toString()) }
  }

  fun deleteCal(id: String, subscribed: Boolean) {
    calSheet = null
    launch { deleteCalendar(client, id, subscribed) }
  }

  fun share(id: String) {
    calSheet = null
    launch { Uuob.share(ctx, id) }
  }

  fun refreshNow(id: String) {
    val sub = data.arr("subs").firstOrNull { it.optString("id") == id } ?: return
    calSheet = null
    note = "Updating…"
    launch {
      val n = refreshLink(client, id, sub.optString("url"), events, emails)
      note = "Updated: $n events."
    }
  }

  fun subscribeTo(url: String, name: String) {
    subscribing = false
    note = "Reading the link…"
    launch {
      subscribe(client, url, name, screen.optJSONArray("calendars")!!.length().toUInt(), emails)
      note = "Subscribed."
    }
  }

  fun readFiles(uris: List<Uri>) {
    calsOpen = false
    importItems = uris.map { u ->
      val name = ctx.contentResolver.query(u, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (c.moveToFirst() && i >= 0) c.getString(i) else null
      } ?: "Calendar.ics"
      val text = runCatching { ctx.contentResolver.openInputStream(u)?.use { it.readBytes().decodeToString() } }.getOrNull()
      if (text == null) JSONObject().put("name", name).put("error", "This file could not be read as a calendar.")
      else JSONObject(readFile(name, text)).put("target", "new")
    }
  }

  fun runImport(items: List<JSONObject>) {
    importItems = null
    busy = "Importing…"
    launch {
      val r = importFiles(client, JSONArray(items).toString(), screen.optJSONArray("calendars")!!.length().toUInt(), emails)
      busy = ""
      importResult = JSONObject(r)
    }
  }

  fun exportTo(uri: Uri, id: String) {
    val name = screen.arr("calendars").firstOrNull { it.optString("id") == id }?.optString("name") ?: "Calendar"
    val r = JSONObject(exportCalendar(events, id, name))
    note = try {
      ctx.contentResolver.openOutputStream(uri)?.use { it.write(r.optString("text").toByteArray()) }
      "Saved ${r.optInt("count")} events as ${r.optString("name")}."
    } catch (e: Exception) {
      "The file could not be saved."
    }
  }

  fun setSwitch(change: JSONObject) {
    val key = if (narrow) "narrow" else "wide"
    val v = JSONObject(screen.optJSONObject("switch").toString())
    val slot = v.getJSONObject(key)
    change.keys().forEach { slot.put(it, change.get(it)) }
    views = v
    savePrefs { saveSwitch(client, v.toString()) }
  }

  /** The switch's views for this kind of screen, as a list (kept in order by the core). */
  fun setViews(list: List<String>) {
    val key = if (narrow) "narrow" else "wide"
    val v = JSONObject(screen.optJSONObject("switch").toString())
    v.put(key, JSONObject(switchWithList(v.getJSONObject(key).toString(), JSONArray(list).toString())))
    views = v
    savePrefs { saveSwitch(client, v.toString()) }
  }

  /** How dates are written in numbers: "dmy", "mdy" or "ymd". */
  fun setDateFormat(f: String) {
    replace("prefs", "format", JSONObject().put("date", f))
    launch { saveDateFormat(client, f) }
  }

  fun setBefore(b: Long?) {
    replace("prefs", "alerts", JSONObject().put("before", b ?: JSONObject.NULL))
    scheduleUpcoming()
    launch { saveDefaultAlert(client, b) }
  }

  fun forgetAddress(a: String) {
    val list = screen.strs("emails").filter { it != a }
    replace("prefs", "me", JSONObject().put("emails", JSONArray(list)))
    launch { saveEmails(client, JSONArray(list).toString()) }
  }
}

@Composable
fun CalendarScreen(model: CalendarModel) {
  LaunchedEffect(Unit) { model.start() }
  // The line for now moves on, and an app left open overnight rolls over.
  LaunchedEffect(Unit) {
    var shown = today()
    while (true) {
      delay(30_000)
      model.now = System.currentTimeMillis()
      val t = today()
      if (t != shown) {
        if (model.cursor == shown) model.cursor = t
        shown = t
      }
    }
  }
  LaunchedEffect(Unit) { while (true) { delay(3_600_000); model.scheduleUpcoming() } }
  val s = model.screen
  var exportId by remember { mutableStateOf<String?>(null) }
  val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { if (it.isNotEmpty()) model.readFiles(it) }
  val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri -> val id = exportId; if (uri != null && id != null) model.exportTo(uri, id) }
  val files = { pickFiles.launch(arrayOf("text/calendar", "text/plain", "application/octet-stream")) }

  // The calendars: a drawer on phones, the sidebar (open or closed) on tablets; its button in the header's title row (P30).
  ShortcutsHost(calendarShortcuts(model, files)) {
  SidebarScaffold(model.calsOpen, { model.calsOpen = it }, sidebar = {
    Sidebar(model, s, files, Modifier.weight(1f))
  }, footer = {
    SettingsFoot { model.settingsOpen = true }
  }) {
  BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    val wide = maxWidth >= 720.dp
    val narrow = maxWidth < Narrow
    LaunchedEffect(wide) { model.narrow = !wide }
    // The calendar fills the page down to its foot: no room under it.
    Column(Modifier.fillMaxSize().safeDrawingPadding().pageFrame(narrow, bottom = 0.dp)) {
      Header(model, s, wide, narrow)
      when (s.optString("view")) {
        "month" -> MonthView(model, s, wide)
        "year" -> YearView(model, s, wide)
        else -> WeekView(model, s)
      }
    }
    if (model.note.isNotEmpty() || model.busy.isNotEmpty()) {
      Toast(model.busy.ifEmpty { model.note }, Modifier.align(Alignment.BottomCenter).safeDrawingPadding()) { model.note = "" }
      LaunchedEffect(model.note) { if (model.note.isNotEmpty()) { delay(4000); model.note = "" } }
    }
  }
  }
  }
  model.card?.let { CardSheet(model, it) }
  model.editor?.let { if (model.scopeAsk == null) EventSheet(model, it) }
  model.scopeAsk?.let { ask -> model.editor?.let { ScopeSheet(model, it, ask) } }
  model.calSheet?.let { CalSheet(model, it) { id -> exportId = id; saveFile.launch(JSONObject(exportCalendar(model.events, id, it.optString("name"))).optString("name")) } }
  if (model.subscribing) SubscribeSheet(model)
  model.importItems?.let { ImportSheet(model, it) }
  model.importResult?.let { r ->
    WebSheet({ model.importResult = null }) {
      SheetTitle("Import")
      Text(importText(r), color = Tokens.text2, modifier = Modifier.padding(top = 10.dp))
      Btn("Done", { model.importResult = null }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = BtnKind.Primary, lg = true)
    }
  }
  if (model.settingsOpen) CalendarSettings(model, s)
}

private fun importText(r: JSONObject): String {
  val n = r.optInt("events")
  val b = StringBuilder("Imported $n ${if (n == 1) "event" else "events"}.")
  r.text("error")?.let { b.append(" $it Importing the file again picks up where it stopped.") }
  val u = r.optInt("unreadable")
  if (u > 0) b.append("\n\n$u ${if (u == 1) "event repeats" else "events repeat"} in a way this calendar can’t show yet; they appear only the first time.")
  val z = r.strs("zones")
  if (z.isNotEmpty()) b.append("\n\nTimes in ${z.joinToString(", ")} were read in the calendar’s own time zone.")
  b.append("\n\nImporting the same file again updates these events instead of adding them twice.")
  return b.toString()
}

/** The menu of the sidebar's + (`.menu`): grey, rounded, its icons blue. */
@Composable
private fun MenuItem(icon: String, text: String, onClick: () -> Unit) {
  Row(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(9.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Icon24(icon, size = 17.dp, stroke = 2.2f, tint = MaterialTheme.colorScheme.primary)
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
  }
}

/** The shared shortcuts with a keyboard (docs/design.md) and Calendar's own. */
private fun calendarShortcuts(model: CalendarModel, files: () -> Unit) = Shortcuts(
  settings = { model.settingsOpen = true },
  new = "New event" to { model.newEventOn(null) },
  refresh = { model.launch { model.reload() } },
  extra = listOf(
    Shortcuts.Extra("Today", "T", androidx.compose.ui.input.key.Key.T, false) { model.cursor = today() },
    Shortcuts.Extra("Previous", "←", androidx.compose.ui.input.key.Key.DirectionLeft, false) { model.move(-1) },
    Shortcuts.Extra("Next", "→", androidx.compose.ui.input.key.Key.DirectionRight, false) { model.move(1) },
    Shortcuts.Extra("Import a file", "Ctrl+O", androidx.compose.ui.input.key.Key.O, true) { files() },
  ) + listOf(androidx.compose.ui.input.key.Key.One, androidx.compose.ui.input.key.Key.Two, androidx.compose.ui.input.key.Key.Three, androidx.compose.ui.input.key.Key.Four).mapIndexed { i, k ->
    Shortcuts.Extra("View ${i + 1}", "Ctrl+${i + 1}", k, true) { model.screen.arr("views").getOrNull(i)?.let { model.show(it.optString("id")) } }
  },
)

@Composable
private fun Sidebar(model: CalendarModel, s: JSONObject, files: () -> Unit, modifier: Modifier) {
  Column(modifier.verticalScroll(rememberScrollState())) {
    // The first item 16 under the title row (P30: the sidebar's toggle sits level with it, the scaffold leaves 15 under that).
    SidebarLabel("Calendars", Modifier.padding(start = 12.dp, top = 1.dp, bottom = 8.dp))
    for (c in s.arr("calendars")) {
      // 48 tall, 1 above and below, like every sidebar row (the kit's SidebarRow, SidebarAdd). Not clipped, so the check keeps its full 48 to tap.
      Row(Modifier.fillMaxWidth().padding(vertical = 1.dp).heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // In the kit's 24 icon column, so the names line up with Add calendar…'s.
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { Check(!c.optBoolean("hidden"), Colors.of(c.optString("color")), { model.toggleCal(c.optString("id")) }) }
        Text(c.optString("name"), Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (c.optBoolean("subscribed")) Icon24("link", size = 15.dp, tint = Tokens.text3)
        if (c.optBoolean("shared")) Icon24("people", size = 15.dp, tint = Tokens.text3)
        Box(Modifier.offset(x = inkShift("edit", 15.dp, 28.dp, Edge.End)).size(28.dp).clip(CircleShape).clickable { model.calsOpen = false; model.calSheet = c }, contentAlignment = Alignment.Center) { Icon24("edit", size = 15.dp, tint = Tokens.text2) }
      }
    }
    SidebarAdd("Add calendar…") { close ->
      MenuItem("plus", "New calendar") {
        close(); model.calsOpen = false
        val n = s.arr("calendars").size
        model.calSheet = JSONObject().put("name", "").put("color", COLORS[(n + 1) % COLORS.size])
      }
      MenuItem("download", "Import a file") { close(); files() }
      MenuItem("link", "Subscribe to a link") { close(); model.calsOpen = false; model.subscribing = true }
    }
    SidebarLabel("From other apps", Modifier.padding(start = 12.dp, top = 24.dp, bottom = 8.dp))
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp).heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) { Check(s.optBoolean("showTasks"), Tokens.text2, { model.toggleTasks() }) }
      Text("Tasks with dates", Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
      if (!s.optBoolean("showTasks")) Icon24("lock", size = 14.dp, tint = Tokens.text3)
    }
  }
}

@Composable
private fun Header(model: CalendarModel, s: JSONObject, wide: Boolean, narrow: Boolean) {
  val title = s.getJSONObject("title")
  // Held down, the title shows today's date in numbers until it's let go.
  var dated by remember { mutableStateOf(false) }
  val titleText = @Composable { mod: Modifier ->
    Text(
      buildAnnotatedString {
        if (dated) {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title.optString("date")) }
          if (s.optString("dateFormat") != "ymd") withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Tokens.text2)) { append(" ${title.optInt("year")}") }
        } else if (s.optString("view") == "year") withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${title.optInt("year")}") }
        else {
          withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title.optString("month")) }
          withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Tokens.text2)) { append(" ${title.optInt("year")}") }
        }
      },
      mod.pointerInput(Unit) { detectTapGestures(onLongPress = { dated = true }, onPress = { tryAwaitRelease(); dated = false }) },
      fontSize = titleSize, letterSpacing = titleSpacing, maxLines = 1, softWrap = false,
      autoSize = if (wide) null else TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = titleSize),
    )
  }
  val nav = @Composable { atEdge: Boolean -> TodayNav(model, atEdge) }
  val vs = s.arr("views")
  val switch = @Composable { Segmented(vs.map { it.optString("name") }, vs.indexOfFirst { it.optString("id") == s.optString("view") }, compact = narrow) { model.show(vs[it].optString("id")) } }
  val new = @Composable { PlusButton({ model.newEventOn(null) }, "New event") }
  // The sidebar's button (the drawer's menu, or Show sidebar when it is closed) at the title row's left, its glyph on the page edge.
  val lead = LocalSidebarToggle.current
  val leadBtn = @Composable { if (lead != null) IconBtn(lead.icon, lead.onClick, description = lead.description, edge = Edge.Start) }
  val titleMod = if (lead != null) Modifier.offset(x = leadShift(lead.icon)) else Modifier
  if (!narrow) {
    // A wide page (P30, tablet): one row, the title and ‹ Today › at the left, the switcher and the + at the right.
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).heightIn(min = TitleRowHeight), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        leadBtn()
        titleText(titleMod.weight(1f, fill = false))
        nav(false)
      }
      switch()
      new()
    }
  } else {
    // A phone, or a tablet page squeezed by its sidebar: as on a computer, the switcher centred on the top row (the menu, the
    // switcher, the +), then the month with ‹ Today › at its end. A long month shrinks rather than running into it.
    Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth().heightIn(min = TitleRowHeight), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        leadBtn()
        // The menu's glyph is drawn at the page edge, short of its 40 box, so centred the switcher sits nearer the + than
        // the glyph. Moved left by half the difference (the box less the glyph's width), its two gaps look the same.
        val balance = if (lead != null) (inkShift(lead.icon, 22.dp, 40.dp, Edge.Start) - inkShift(lead.icon, 22.dp, 40.dp, Edge.End)) / 2 else 0.dp
        Box(Modifier.weight(1f).offset(x = balance), contentAlignment = Alignment.Center) { switch() }
        new()
      }
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        titleText(Modifier.weight(1f))
        nav(true)
      }
    }
  }
}

/**
 * ‹ Today ›, as on a computer: each arrow an 18 glyph in the middle of a 32 square, 4 from the Today pill, and tapped
 * in a 48 square that starts at the pill's edge and grows outward, so it never takes Today's taps. With `atEdge` the
 * group ends at ›'s 32 square (its tap square reaches past the page edge); otherwise it holds ›'s whole tap square.
 */
@Composable
private fun TodayNav(model: CalendarModel, atEdge: Boolean) {
  val arrow = @Composable { icon: String, description: String, towardEnd: Boolean, onClick: () -> Unit ->
    // The glyph's middle 4 + 16 from the pill's edge.
    Box(
      Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
      contentAlignment = if (towardEnd) Alignment.CenterStart else Alignment.CenterEnd,
    ) { Icon24(icon, Modifier.offset(x = if (towardEnd) 11.dp else (-11).dp), size = 18.dp, tint = Tokens.text2) }
  }
  androidx.compose.ui.layout.Layout(
    contents = listOf(
      { arrow("left", "Previous", false) { model.move(-1) } },
      { Btn("Today", { model.cursor = today() }, small = true) },
      { arrow("right", "Next", true) { model.move(1) } },
    ),
  ) { (l, t, r), cs ->
    val free = cs.copy(minWidth = 0, minHeight = 0)
    val lp = l.first().measure(free); val tp = t.first().measure(free); val rp = r.first().measure(free)
    val startRoom = lp.width                                            // ‹'s whole tap square, inside the group
    val endRoom = if (atEdge) (4 + 32).dp.roundToPx() else rp.width     // to ›'s 32 square, or its whole tap square
    val h = maxOf(tp.height, 40.dp.roundToPx())
    layout(startRoom + tp.width + endRoom, h) {
      lp.place(0, (h - lp.height) / 2)
      tp.place(startRoom, (h - tp.height) / 2)
      rp.place(startRoom + tp.width, (h - rp.height) / 2)
    }
  }
}

/** `color-mix(in srgb, a p%, b)`. */
private fun mix(a: Color, p: Float, b: Color) = Color(a.red * p + b.red * (1 - p), a.green * p + b.green * (1 - p), a.blue * p + b.blue * (1 - p), 1f)

/** How strongly an event is tinted, by kind: a meeting to join a little deeper, a repeating one lighter. */
private fun tintOf(e: JSONObject, base: Float = 0.24f): Float = tint(TintKind.of(e).copy(allDay = base < 0.24f)).fill
/** Past events fade a little, declined ones more. */
private fun fadeOf(e: JSONObject): Float = tint(TintKind.of(e)).fade

/** The look of an event by your answer: an invitation is striped (outlined until you answer), no faded and struck through. */
@Composable
private fun Modifier.eventLook(c: Color, answer: String?, strength: Float, shape: RoundedCornerShape, bg: Color = MaterialTheme.colorScheme.background): Modifier {
  return when (answer) {
    "invited", "maybe" -> this.drawBehind {
      val a = mix(c, 0.26f, bg); val b = mix(c, 0.12f, bg)
      drawRect(b)
      val step = 12.dp.toPx(); var x = -size.height
      while (x < size.width) { drawLine(a, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 6.dp.toPx() / 1.414f); x += step / 1.414f * 1.414f }
    }.then(if (answer == "invited") Modifier.border(1.dp, c.copy(alpha = 0.7f), shape) else Modifier)
    else -> this.background(mix(c, strength, bg), shape)
  }
}

@Composable
private fun WeekView(model: CalendarModel, s: JSONObject) = BoxWithConstraints { val boxWidth = maxWidth; Column {
  val cols = s.arr("columns")
  val scroll = rememberScrollState()
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  LaunchedEffect(s.optString("view"), s.optString("cursor")) { model.unspread(); scroll.scrollTo(with(density) { (HOUR * 7.5f).roundToPx() }) }
  // Back folds the spread-out events, unless the phone's drawer is open (Back closes that first).
  BackHandler(enabled = model.spread != null && !(LocalDrawerMode.current && model.calsOpen)) { model.spreadTo(false, scope) }
  // The hour column (P31): its labels ("9:00", or "9 AM" in 12-hour time, from the client's hourLabel) left-aligned on
  // the page edge (the menu glyph's and the switcher's), the grid 6 past the widest of them ("all-day" and the hours,
  // as this font size draws them).
  val measurer = androidx.compose.ui.text.rememberTextMeasurer()
  val labels = remember(UuobSettings.hour12) { (1..23).map { app.uuob.client.hourLabel(it.toLong(), UuobSettings.hour12) } + "all-day" }
  val labelStyle = androidx.compose.material3.LocalTextStyle.current.copy(fontSize = 11.sp)
  val widest = labels.maxOf { measurer.measure(it, labelStyle).size.width }
  val gutter = with(density) { widest.toDp() } + 6.dp
  // The days keep their widths; a day spread out lies over the ones beside it as a sheet (as on the Mac).
  val total = boxWidth - gutter
  val base = total / maxOf(1, cols.size)
  // The time column down a spread-out day's sheet (wider for "10 AM").
  val ruler = if (UuobSettings.hour12) 52.dp else 46.dp
  // The days that can spread: overlapping events that get lanes of about 90 side by side;
  // and in a narrow day, a single lane too when the sheet can be wider than the day
  // and about as wide as a stacked sheet (else spreading only narrows it). A phone's single day
  // (narrower than any Mac's) spreads any overlapping events, as before.
  val spreadable = cols.filter { c ->
    val lanes = c.arr("timed").maxOfOrNull { it.optInt("lanes") } ?: 0
    val sw = minOf(total - 20.dp - ruler, maxOf(base, 130.dp * lanes))
    lanes > 0 && ((lanes >= 2 && (cols.size == 1 || sw / lanes >= 90.dp)) || (cols.size > 1 && sw > base && sw / lanes >= base * 0.8f))
  }.map { it.optString("date") }.toSet()
  // A spread day that is no longer shown, or has lost its events, is let go.
  LaunchedEffect(model.spread?.date, spreadable) {
    model.spreadable = spreadable
    if (model.spread.let { it != null && it.date !in spreadable }) model.unspread()
  }
  val shown = model.spread?.takeIf { it.date in spreadable }
  // How far the other days step back while one is spread out (0..1, the sheet's own amount).
  fun recede(c: JSONObject) = shown?.let { if (it.date == c.optString("date")) 0f else it.amount.coerceIn(0f, 1f) } ?: 0f
  val red = Colors.of("red")
  Row(Modifier.fillMaxWidth()) {
    Spacer(Modifier.width(gutter))
    cols.forEach { c ->
      val today = c.optBoolean("today")
      val date = c.optString("date")
      Row(
        // 36 tall (P28): weekday 13, the day 17 in a 30 circle.
        // A tap on the date spreads that day out, its events side by side (again: back).
        Modifier.weight(1f).height(36.dp).alpha(1 - 0.5f * recede(c))
          .clickable(enabled = date in spreadable || model.spread?.date == date) { model.spreadDay(date, date in spreadable, scope) },
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
      ) {
        // The weekday only where there's room beside the circle.
        if (cols.size <= 4 && base >= 70.dp) Text(c.optString("weekday"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (today) red else Tokens.text2, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f, fill = false))
        Box(Modifier.size(30.dp).clip(CircleShape).background(if (today) red else Color.Transparent), contentAlignment = Alignment.Center) {
          Text("${c.optInt("day")}", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (today) Color.White else MaterialTheme.colorScheme.onSurface)
        }
      }
    }
  }
  // The all-day row.
  Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
    Text("all-day", fontSize = 11.sp, color = Tokens.text3, maxLines = 1, softWrap = false, modifier = Modifier.width(gutter).padding(top = 6.dp))
    cols.forEach { c ->
      Column(Modifier.weight(1f).fillMaxHeight().alpha(1 - 0.5f * recede(c)).drawBehind { drawLine(Color.Gray.copy(alpha = 0.15f), Offset(0f, 0f), Offset(0f, size.height), 1f) }.padding(horizontal = 2.dp, vertical = 3.dp).heightIn(min = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        c.arr("allDay").forEach { p ->
          val col = Colors.of(p.optString("color"))
          val shape = RoundedCornerShape(topStart = if (p.optBoolean("continues")) 0.dp else 6.dp, bottomStart = if (p.optBoolean("continues")) 0.dp else 6.dp, topEnd = if (p.optBoolean("goesOn")) 0.dp else 6.dp, bottomEnd = if (p.optBoolean("goesOn")) 0.dp else 6.dp)
          val answer = p.text("answer")
          Row(
            Modifier.fillMaxWidth().heightIn(min = 21.dp).alpha(fadeOf(p)).clip(shape).eventLook(col, answer, tintOf(p, 0.22f), shape).clickable { model.open(p.optString("key")) }.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            val fg = mix(col, 0.7f, MaterialTheme.colorScheme.onSurface)
            if (p.optBoolean("repeats")) Icon24("repeat", size = 11.dp, stroke = 2.4f, tint = fg)
            Text(p.optString("title"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, textDecoration = if (answer == "no") TextDecoration.LineThrough else null)
          }
        }
        c.arr("tasksAllDay").forEach { t -> TaskMark(t.optString("title"), Modifier.fillMaxWidth()) { model.open(t.optString("key")) } }
      }
    }
  }
  Box(Modifier.fillMaxWidth().height(1.dp).background(Tokens.line.copy(alpha = 0.14f / 0.11f * Tokens.line.alpha)))
  Row(Modifier.fillMaxSize().verticalScroll(scroll)) {
    Column(Modifier.width(gutter)) {
      for (h in 0 until 24) Box(Modifier.height(HOUR).fillMaxWidth()) {
        if (h > 0) Text(labels[h - 1], fontSize = 11.sp, color = Tokens.text3, maxLines = 1, softWrap = false, modifier = Modifier.align(Alignment.TopStart).offset(y = (-7).dp))
      }
    }
    cols.forEachIndexed { i, c ->
      val date = c.optString("date")
      // The day spread out lies over its neighbours.
      DayColumn(model, c, s.optInt("nowMinute"), scope, shown, recede(c), colX = base * i, gridW = total, ruler = ruler,
        Modifier.weight(1f).zIndex(if (shown?.date == date) 1f else 0f))
    }
  }
} }

/** `.task-mark` / `.pill.task`: a task with a date, a small ring and its title. */
@Composable
private fun TaskMark(title: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
  Row(modifier.clip(RoundedCornerShape(6.dp)).background(Tokens.surface2).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(Modifier.size(10.dp).border(1.5.dp, Tokens.text3, CircleShape))
    Text(title, fontSize = 12.sp, color = Tokens.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
private fun DayColumn(
  model: CalendarModel, c: JSONObject, nowMinute: Int, scope: CoroutineScope,
  /** The day spread out, if any, and how far this day steps back for it. */
  shown: Spread?, recede: Float,
  /** Where this day starts in the grid, and the grid's width (a spread-out day's sheet stays inside it); the sheet's time column. */
  colX: Dp, gridW: Dp, ruler: Dp, modifier: Modifier,
) {
  val density = LocalDensity.current
  var drag by remember { mutableStateOf<Pair<Int, Int>?>(null) }
  val hourPx = with(density) { HOUR.toPx() }
  fun snap(y: Float) = ((y / hourPx * 4).toInt() * 15).coerceIn(0, 1440)
  val red = Colors.of("red")
  val line = Tokens.line
  val accent = MaterialTheme.colorScheme.primary
  val date = c.optString("date")
  // How far this day is spread out; kept while it folds (heading to 0), so the sheet shrinks away with the events.
  val open = shown?.takeIf { it.date == date }?.amount?.coerceAtMost(1f)
  val lift = (open ?: 0f).coerceAtLeast(0f)
  // Sideways: this day spreads out (or the day spread out folds).
  val swipe = Modifier.spreadSwipe(model, date, scope)
  BoxWithConstraints(
    modifier.height(HOUR * 24)
      .background(if (c.optBoolean("today")) accent.copy(alpha = 0.03f * (1 - lift)) else Color.Transparent)
      // A tap while a day is spread out folds it, and makes no event.
      .pointerInput(date, model.spread != null) {
        if (model.spread != null) detectTapGestures { model.spreadTo(false, scope) }
      }
      .then(swipe)
      // A finger rests on an empty part, then drags out a new event (while a day is spread out, it only folds it).
      .pointerInput(date) {
        detectDragGesturesAfterLongPress(
          onDragStart = { o -> if (model.spread != null) model.spreadTo(false, scope) else { val m = snap(o.y).coerceAtMost(1425); drag = m to m + 60 } },
          onDrag = { change, _ -> drag = drag?.let { (from, _) -> from to snap(change.position.y).coerceAtLeast(from + 15).coerceAtMost(1440) } },
          onDragEnd = {
            drag?.let { (from, to) -> model.newEventOn(date, "%02d:%02d".format(from / 60, from % 60), "%02d:%02d".format(minOf(to, 1439) / 60, minOf(to, 1439) % 60)) }
            drag = null
          },
          onDragCancel = { drag = null },
        )
      },
  ) {
    val w = maxWidth
    val band = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.008f)
    Canvas(Modifier.fillMaxSize()) {
      // Every other hour a barely-there band, so the eye keeps its place (as on Mac and Linux).
      for (h in 0 until 24 step 2) drawRect(band, Offset(0f, h * hourPx), Size(size.width, hourPx))
      for (h in 0 until 24) drawLine(line, Offset(0f, h * hourPx), Offset(size.width, h * hourPx), 1f)
      drawLine(line, Offset(0f, 0f), Offset(0f, size.height), 1f)
    }
    val bg = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface
    val timed = c.arr("timed")
    // How many lanes the day's most overlapping events need spread out (at least two lanes' worth of sheet).
    val lanesNeeded = maxOf(2, timed.maxOfOrNull { it.optInt("lanes") } ?: 1)

    /**
     * Where an event sits: stacked like sheets of paper (the core's depth and shift, the same on
     * every platform: each sheet over the ones it overlaps further right, about 14 a level at first,
     * never past 55% of the day, moved down past the titles above it as far as its length allows,
     * kept inside the day), or, while its day is spread out, in its own lane side by side on the
     * sheet: 130 a lane, centred on the day, past the time column, the sheet 10 inside the grid
     * (as on the Mac). `rest`: where it's heading (mid-swipe, the nearer end).
     */
    fun place(b: JSONObject, rest: Boolean = false): Place {
      val start = b.optInt("start")
      val top = HOUR * (start / 60f) + 1.dp
      val full = HOUR * ((b.optInt("end") - start) / 60f) - 2.dp
      val depth = b.optInt("depth")
      val cap = w * 0.55f
      val indent = if (depth > 0 && cap > 0.dp) cap * (1f - exp(-14f * depth / cap.value)) else 0.dp
      val shift = b.optDouble("shift", 0.0).toFloat().dp
      val height = maxOf(22.dp, full - shift)
      val stacked = Place(indent + 2.dp, minOf(top + shift, HOUR * 24 - height), maxOf(8.dp, w - indent - 4.dp), height)
      val a0 = open ?: return stacked
      val sw = minOf(gridW - 20.dp - ruler, maxOf(w, 130.dp * lanesNeeded))
      val x0 = minOf(maxOf(colX + w / 2 - (sw + ruler) / 2, 10.dp), gridW - 10.dp - sw - ruler) + ruler - colX
      val lanes = maxOf(1, b.optInt("lanes"))
      val side = Place(x0 + sw * (b.optInt("lane").toFloat() / lanes) + 2.dp, minOf(top, HOUR * 24 - maxOf(22.dp, full)), maxOf(8.dp, sw / lanes - 4.dp), maxOf(22.dp, full))
      val a = if (rest) (if (a0 >= 0.5f) 1f else 0f) else a0
      fun m(x: Dp, y: Dp) = x + (y - x) * a
      return Place(m(stacked.x, side.x), m(stacked.y, side.y), m(stacked.w, side.w), m(stacked.h, side.h))
    }
    // The events side to side, while spread out: the sheet goes around them.
    val box = if (open != null && timed.isNotEmpty()) timed.map { place(it) }.reduce(Place::union) else null
    if (box != null) {
      val p = 8.dp * lift
      val x0 = box.x - p - ruler * lift
      Sheet(lift, ruler, Modifier.at(Place(x0, 0.dp, box.x + box.w + p - x0, HOUR * 24)))
    }
    // The events (and timed tasks) as one layer, so while another day is spread out they step
    // back together, a stacked event never showing through the one on top.
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1 - 0.75f * recede }) {
      timed.forEach { b -> key(b.optString("key")) {
        val r = place(b)
        // Its text is laid out at the size it's heading to, so it doesn't reflow on the way.
        val lay = place(b, rest = true)
        val h = lay.h
        val bw = lay.w
        val deep = b.optInt("depth") > 0
        val col = Colors.of(b.optString("color"))
        val answer = b.text("answer")
        val shape = RoundedCornerShape(7.dp)
        val src = remember { MutableInteractionSource() }
        val pressed by src.collectIsPressedAsState()
        // 0 stacked … 1 spread out: on the sheet, side by side, a calendar-coloured edge instead of a lift.
        val rest = if (deep) 0.28f else 0f
        val dark = (rest + (0.12f - rest) * lift) / 0.28f
        // Opaque (on the sheet: the sheet's colour under it), also when faded: a sheet on top hides the ones under it.
        val under = mix(surface, SHEET_LIFT * lift, bg)
        Box(
          Modifier.at(r).scale(if (pressed) 0.98f else 1f)
            // Softer by a smaller lift (shadow colours need Android 9).
            .then(if (dark > 0.01f) Modifier.shadow(2.dp * dark.coerceAtMost(1f), shape) else Modifier)
            .clip(shape).background(under).alpha(fadeOf(b)).eventLook(col, answer, tintOf(b), shape, under)
            .then(if (deep && lift < 1f) Modifier.border(1.dp, bg.copy(alpha = 1 - lift), shape) else Modifier)
            .then(if (lift > 0f) Modifier.border(1.dp, col.copy(alpha = 0.3f * lift), shape) else Modifier)
            // Sideways on an event: its whole day spreads out (or back).
            .then(swipe)
            // While another day is spread out, a tap here only folds it.
            .clickable(src, null) { if (shown != null && shown.date != date) model.spreadTo(false, scope) else model.open(b.optString("key")) },
        ) {
          Box(Modifier.width(3.dp).fillMaxHeight().background(col.copy(alpha = tint(TintKind.of(b)).edge)))
          val fg = mix(col, 0.55f, MaterialTheme.colorScheme.onSurface)
          val short = h < 38.dp
          // At the size it's heading to; the block clips it on the way, so it doesn't re-wrap every frame.
          Column(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).size(bw, h).padding(start = 8.dp, end = 4.dp, top = if (short) 2.dp else 3.dp), verticalArrangement = if (short) Arrangement.Center else Arrangement.spacedBy(1.dp)) {
            val where = if (h >= 76.dp) b.optString("place") else ""
            val room = maxOf(1, ((h.value - 5 - if (where.isNotEmpty()) 15 else 0) / 15).toInt())
            val timeLine = h >= 38.dp && room > 1
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                buildAnnotatedString {
                  append(b.optString("title"))
                  if (short) withStyle(SpanStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)) { append(" " + b.optString("startTime")) }
                },
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 15.sp, color = fg, maxLines = if (timeLine) room - 1 else room, overflow = TextOverflow.Ellipsis,
                textDecoration = if (answer == "no") TextDecoration.LineThrough else null, modifier = Modifier.weight(1f, fill = false),
              )
              // The kind's mark stays on a one-line block too, where there's room.
              if (short && bw >= 90.dp) {
                if (b.optBoolean("join")) Icon24("video", size = 11.dp, stroke = 2f, tint = fg.copy(alpha = 0.85f))
                if (b.optBoolean("repeats")) Icon24("repeat", size = 10.dp, stroke = 2.2f, tint = fg.copy(alpha = 0.85f))
              }
            }
            if (timeLine) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(b.optString("time"), fontSize = 12.sp, lineHeight = 15.sp, color = fg.copy(alpha = 0.85f), maxLines = 1)
              // A camera for a meeting to join, arrows for a repeating event.
              if (b.optBoolean("join")) Icon24("video", size = 12.dp, stroke = 2f, tint = fg.copy(alpha = 0.85f))
              if (b.optBoolean("repeats")) Icon24("repeat", size = 10.dp, stroke = 2.2f, tint = fg.copy(alpha = 0.85f))
            }
            if (where.isNotEmpty()) Text(where, fontSize = 12.sp, lineHeight = 15.sp, color = fg.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      } }
      // On a spread day they would cross the lanes: they fade out until it folds. While any day is
      // spread out they can't be tapped (a tap folds it, as on the Mac).
      c.arr("tasksTimed").forEach { t ->
        TaskMark(t.optString("title"), Modifier.offset(y = HOUR * (t.optInt("minute") / 60f)).padding(horizontal = 2.dp).fillMaxWidth().alpha(1 - lift), enabled = shown == null) { model.open(t.optString("key")) }
      }
    }
    drag?.let { (from, to) ->
      val shape = RoundedCornerShape(7.dp)
      Box(Modifier.offset(y = HOUR * (from / 60f)).fillMaxWidth().height(HOUR * ((to - from) / 60f)).padding(horizontal = 2.dp).alpha(0.85f).clip(shape).background(mix(accent, 0.24f, MaterialTheme.colorScheme.background)).border(1.dp, accent, shape)) {
        val hm = { m: Int -> app.uuob.client.friendlyTime("%02d:%02d".format(minOf(m, 1439) / 60, minOf(m, 1439) % 60), UuobSettings.hour12) }
        Text("${hm(from)} – ${hm(to)}", fontSize = 12.sp, color = mix(accent, 0.55f, MaterialTheme.colorScheme.onSurface), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
      }
    }
    if (c.optBoolean("today")) {
      val y = HOUR * (nowMinute / 60f)
      // While spread out: across the sheet's events, a little past them (at 0 exactly the day).
      val x = box?.let { it.x - 2.dp - 6.dp * lift } ?: 0.dp
      Box(Modifier.at(Place(x, y - 1.dp, box?.let { it.w + 4.dp + 12.dp * lift } ?: w, 2.dp)).background(red))
      Box(Modifier.at(Place(x - 5.dp, y - 5.dp, 10.dp, 10.dp)).clip(CircleShape).background(red))
    }
  }
}

/**
 * The raised sheet under a spread-out day's events (`a`: how far): a column from the top of the
 * day to its end, around the events side to side, with a time column down its left edge and every
 * other hour striped, so each event lines up with its time (as on the Mac).
 */
@Composable
private fun Sheet(a: Float, ruler: Dp, modifier: Modifier) {
  val bg = MaterialTheme.colorScheme.background
  val raised = mix(MaterialTheme.colorScheme.surface, SHEET_LIFT, bg)
  val stripe = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.02f)
  val hourLine = Tokens.line.copy(alpha = Tokens.line.alpha * 0.55f)
  val edge = Tokens.lineStrong
  val labelColor = Tokens.text2
  // All 23 labels stay measured while the sheet animates.
  val measurer = rememberTextMeasurer(cacheSize = 32)
  val style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum", color = labelColor)
  val labels = remember(UuobSettings.hour12) { (1..23).map { app.uuob.client.hourLabel(it.toLong(), UuobSettings.hour12) } }
  // The times come in once the events are on their way out.
  val times = ((a - 0.25f) / 0.5f).coerceIn(0f, 1f)
  Canvas(modifier.graphicsLayer { alpha = a; shadowElevation = 10.dp.toPx(); shape = RectangleShape; clip = false }.background(raised)) {
    val hourPx = HOUR.toPx()
    val rw = ruler.toPx()
    for (h in 0 until 24) {
      val hy = h * hourPx
      if (h % 2 == 0) drawRect(stripe, Offset(0f, hy), Size(size.width, hourPx), alpha = times)
      drawLine(hourLine, Offset(rw, hy + 0.5f), Offset(size.width, hy + 0.5f), 1f, alpha = times)
      if (h > 0) {
        val t = measurer.measure(labels[h - 1], style)
        drawText(t, topLeft = Offset(rw - 8.dp.toPx() - t.size.width, hy - t.size.height / 2f), alpha = times)
      }
    }
    // Hairline sides.
    val e = 0.5.dp.toPx()
    drawRect(edge, Offset.Zero, Size(e, size.height))
    drawRect(edge, Offset(size.width - e, 0f), Size(e, size.height))
  }
}

/** A rectangle in dp. */
private data class Place(val x: Dp, val y: Dp, val w: Dp, val h: Dp) {
  fun union(o: Place): Place {
    val x0 = minOf(x, o.x)
    val y0 = minOf(y, o.y)
    return Place(x0, y0, maxOf(x + w, o.x + o.w) - x0, maxOf(y + h, o.y + o.h) - y0)
  }
}

/** Laid out at `p`, also past the parent's edges: a spread-out day's sheet lies over the days beside it. */
private fun Modifier.at(p: Place) = layout { m, _ ->
  val placed = m.measure(Constraints.fixed(p.w.roundToPx().coerceAtLeast(0), p.h.roundToPx().coerceAtLeast(0)))
  layout(0, 0) { placed.place(p.x.roundToPx(), p.y.roundToPx()) }
}

/** The day spread out, and how far: 0 stacked, 1 side by side on its sheet. */
data class Spread(val date: String, val amount: Float = 0f)

/** How far a drag or swipe goes to spread a day all the way, in dp (as on the Mac). */
private const val SPREAD_TRAVEL = 110f
/** How far a spread-out day's sheet (and its events' backing) goes from the page's colour toward the raised one. */
private const val SHEET_LIFT = 0.5f

/** What a drag in `date` moves: the day already spread out, wherever the drag is (so it folds), else `date` itself. */
private fun CalendarModel.spreadGroup(date: String): Pair<Spread, Float> =
  spread?.takeIf { it.amount > 0.02f }?.let { it to it.amount } ?: (Spread(date) to 0f)

/** A sideways drag of `dx` dp: from stacked it spreads the day out (SPREAD_TRAVEL: all the way), from spread out it folds it back. */
private fun CalendarModel.spreadDrag(group: Spread, from: Float, dx: Float) {
  // A day that can't spread any more (gone, emptied, no room) is left alone.
  if (group.date !in spreadable) return
  val moved = abs(dx) / SPREAD_TRAVEL
  spread = group.copy(amount = (if (from > 0.5f) 1 - moved else moved).coerceIn(0f, 1f))
}

/** On letting go: a flick (`speed`, dp a second along the drag) goes all the way; else past 30 % of the way it goes on, below it goes back. */
private fun CalendarModel.spreadEnd(startedOpen: Boolean, speed: Float, scope: CoroutineScope) {
  val g = spread ?: return
  val moved = if (startedOpen) 1 - g.amount else g.amount
  val goOn = speed > 350f || (speed > -350f && moved >= 0.3f)
  spreadTo(startedOpen != goOn, scope)
}

/** A tap on a day's date: it spreads out, its events side by side; again, it goes back. A day with nothing to spread is left alone. */
private fun CalendarModel.spreadDay(date: String, can: Boolean, scope: CoroutineScope) {
  if (spread?.date == date) return spreadTo(false, scope)
  if (!can) return
  unspread()
  spread = Spread(date)
  spreadTo(true, scope)
}

/**
 * Sideways in a day: it spreads out following the finger (or the day spread out folds), as on
 * the Mac. Whether it may is decided when the finger goes down, so a day with nothing to spread
 * leaves the gesture to scrolling, and a reload mid-swipe doesn't cut it off. The way counts
 * from where the finger went down, the touch slop included.
 */
private fun Modifier.spreadSwipe(model: CalendarModel, date: String, scope: CoroutineScope) = pointerInput(date) {
  awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val (group, from) = model.spreadGroup(date)
    if (from <= 0f && date !in model.spreadable) return@awaitEachGesture
    var dx = 0f
    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
      change.consume()
      dx = (over + (if (over < 0) -viewConfiguration.touchSlop else viewConfiguration.touchSlop)) / density
    } ?: return@awaitEachGesture
    model.spreadJob?.cancel()
    val speed = VelocityTracker()
    speed.addPosition(drag.uptimeMillis, Offset(dx, 0f))
    model.spreadDrag(group, from, dx)
    var ended = false
    try {
      ended = horizontalDrag(drag.id) { change ->
        dx += change.positionChange().x / density
        change.consume()
        speed.addPosition(change.uptimeMillis, Offset(dx, 0f))
        model.spreadDrag(group, from, dx)
      }
    } finally {
      // Let go: a flick or 30 % goes on; cut off: back to where it was.
      if (ended) model.spreadEnd(from > 0.5f, speed.calculateVelocity().x * (if (dx < 0) -1 else 1), scope)
      else model.spreadTo(from > 0.5f, scope)
    }
  }
}

/** Springs the day out side by side, or back to stacked (and then, if it's still that day, nothing is spread). */
private fun CalendarModel.spreadTo(open: Boolean, scope: CoroutineScope) {
  val g = spread ?: return
  spreadJob?.cancel()
  spreadJob = scope.launch {
    animate(g.amount, if (open) 1f else 0f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 1400f)) { v, _ -> if (spread?.date == g.date) spread = spread?.copy(amount = v) }
    val now = spread
    if (!open && now?.date == g.date && now.amount < 0.01f) spread = null
  }
}

/** Nothing spread any more, and no spring moving it. */
fun CalendarModel.unspread() {
  spreadJob?.cancel()
  spread = null
}

private val MONTH_NAMES = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

/** How strongly a day in the year is shaded (0 none … 4 five hours or more planned). */
@Composable
private fun planColor(level: Int, other: Boolean): Color = when {
  other -> Color.Transparent
  level == 0 -> Tokens.surface2
  else -> MaterialTheme.colorScheme.primary.copy(alpha = listOf(0.28f, 0.5f, 0.75f, 1f)[level - 1])
}

/** One day of the year: a rounded square, ringed when it is today; tapping opens it. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PlanCell(model: CalendarModel, c: JSONObject, modifier: Modifier) {
  val other = c.optBoolean("other")
  val cell = @Composable { m: Modifier ->
    Box(
      m.aspectRatio(1f).clip(RoundedCornerShape(3.dp)).background(planColor(c.optInt("level"), other))
        .then(if (c.optBoolean("today")) Modifier.border(1.5.dp, Colors.of("red"), RoundedCornerShape(3.dp)) else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      // All-day events add no hours; a dot still shows the day has something.
      if (!other && c.optBoolean("allDay")) Box(Modifier.fillMaxSize(0.34f).clip(CircleShape).background(if (c.optInt("level") >= 3) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary))
    }
  }
  if (other) { cell(modifier); return }
  // A long press (or a mouse resting on it): "Tue 3 Mar · 4 h 30 min · 3 events"; a tap opens the day.
  // The row's share of width stays on a box of its own; the hint wraps the square inside it.
  Box(modifier) {
    TooltipBox(TooltipDefaults.rememberPlainTooltipPositionProvider(), { PlainTooltip { Text(c.optString("hint")) } }, rememberTooltipState()) {
      cell(Modifier.fillMaxWidth().clickable { model.day(c.optString("date")) })
    }
  }
}

/** The year as a heat map of planned time (like GitHub's year of activity): phones a week a row, wider screens a week a column. */
@Composable
private fun YearView(model: CalendarModel, s: JSONObject, wide: Boolean) {
  val y = s.optJSONObject("year") ?: return
  val wa = y.optJSONArray("weeks") ?: JSONArray()
  val weeks = (0 until wa.length()).map { i -> wa.getJSONArray(i).let { a -> (0 until a.length()).map { a.getJSONObject(it) } } }
  val months = y.arr("months").associate { it.optInt("week") to it.optString("name") }
  val heads = s.strs("monthHeads")
  val gap = if (wide) 3.dp else 4.dp
  Column(Modifier.fillMaxSize().padding(bottom = 16.dp)) {
    if (wide) {
      Row(Modifier.fillMaxWidth().padding(start = 34.dp, bottom = 6.dp)) {
        weeks.indices.forEach { w -> Box(Modifier.weight(1f)) { months[w]?.let { Text(it, fontSize = 12.sp, color = Tokens.text2, maxLines = 1, softWrap = false) } } }
      }
      Row(Modifier.fillMaxWidth()) {
        Column(Modifier.width(34.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
          heads.forEachIndexed { i, h -> Box(Modifier.weight(1f, false)) { if (i % 2 == 1) Text(h.take(3), fontSize = 11.sp, color = Tokens.text3) } }
        }
        weeks.forEach { week ->
          Column(Modifier.weight(1f).padding(end = gap), verticalArrangement = Arrangement.spacedBy(gap)) {
            week.forEach { PlanCell(model, it, Modifier.fillMaxWidth()) }
          }
        }
      }
    } else {
      // Phones: the twelve months as small grids, three to a row, so the whole year fits.
      val flat = weeks.flatten()
      val byMonth = flat.withIndex().filter { !it.value.optBoolean("other") }.groupBy { it.value.optString("date").substring(5, 7) }
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        byMonth.values.chunked(3).forEach { row ->
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { days ->
              Column(Modifier.weight(1f)) {
                val m = days.first().value.optString("date").substring(5, 7).toInt()
                Text(MONTH_NAMES[m - 1], fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Tokens.text2, modifier = Modifier.padding(bottom = 5.dp))
                // Blanks before the 1st, so each weekday keeps its column.
                val cells: List<JSONObject?> = List(days.first().index % 7) { null } + days.map { it.value }
                cells.chunked(7).forEach { week ->
                  Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (0 until 7).forEach { i ->
                      val c = week.getOrNull(i)
                      if (c == null) Spacer(Modifier.weight(1f).aspectRatio(1f)) else PlanCell(model, c, Modifier.weight(1f))
                    }
                  }
                }
              }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
          }
        }
      }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      Text("${y.optInt("hours")} h planned", fontSize = 13.sp, color = Tokens.text2, modifier = Modifier.weight(1f))
      Text("Less", fontSize = 12.sp, color = Tokens.text3)
      (0..4).forEach { Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(planColor(it, false))) }
      Text("More", fontSize = 12.sp, color = Tokens.text3)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthView(model: CalendarModel, s: JSONObject, wide: Boolean) {
  val cells = s.arr("cells")
  val red = Colors.of("red")
  Row(Modifier.fillMaxWidth().padding(bottom = if (wide) 8.dp else 6.dp)) {
    s.strs("monthHeads").forEach { Text(it.uppercase().let { h -> if (wide) h else h.take(1) }, Modifier.weight(1f).padding(horizontal = if (wide) 10.dp else 0.dp), textAlign = if (wide) TextAlign.End else TextAlign.Center, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp, color = Tokens.text2) }
  }
  Column(Modifier.fillMaxSize().padding(bottom = 20.dp)) {
    cells.chunked(7).forEach { week ->
      Row(Modifier.weight(1f).fillMaxWidth()) {
        week.forEachIndexed { i, c ->
          val line = Tokens.line
          Column(
            Modifier.weight(1f).fillMaxHeight()
              .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1f); if (i > 0) drawLine(line, Offset(0f, 0f), Offset(0f, size.height), 1f) }
              .clickable { model.newEventOn(c.optString("date")) }.padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            val today = c.optBoolean("today")
            Box(Modifier.align(if (wide) Alignment.End else Alignment.CenterHorizontally).size(30.dp).clip(CircleShape).background(if (today) red else Color.Transparent).clickable { model.day(c.optString("date")) }, contentAlignment = Alignment.Center) {
              Text("${c.optInt("day")}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (today) Color.White else if (c.optBoolean("other")) Tokens.text3 else MaterialTheme.colorScheme.onSurface)
            }
            val items = c.arr("items")
            if (wide) {
              items.forEach { it2 ->
                val col = Colors.of(it2.optString("color"))
                val solid = it2.optBoolean("solid")
                val answer = it2.text("answer")
                Row(
                  Modifier.fillMaxWidth().alpha(fadeOf(it2)).clip(RoundedCornerShape(6.dp)).background(if (solid) col.copy(alpha = tintOf(it2, 0.22f)) else Color.Transparent).clickable { model.open(it2.optString("key")) }.padding(horizontal = 6.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (!solid) Box(Modifier.size(9.dp).clip(CircleShape).then(if (answer == "invited") Modifier.border(1.5.dp, col, CircleShape) else Modifier.background(col.copy(alpha = if (it2.optBoolean("repeats")) 0.55f else 1f))))
                  Text(
                    buildAnnotatedString {
                      if (it2.optString("time").isNotEmpty()) withStyle(SpanStyle(color = Tokens.text2, fontWeight = FontWeight.Medium)) { append(it2.optString("time") + " ") }
                      append(it2.optString("title"))
                    },
                    fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (solid) mix(col, 0.7f, MaterialTheme.colorScheme.onSurface) else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (answer == "no") TextDecoration.LineThrough else null,
                  )
                }
              }
            } else {
              // Phones: the same lines without their text (`.mev .mt { display: none }`): a dot
              // per event under the other, and a pale full-width bar for all-day ones.
              items.forEach { it2 ->
                val col = Colors.of(it2.optString("color"))
                val solid = it2.optBoolean("solid")
                val answer = it2.text("answer")
                Box(
                  // An all-day line without its text is just its padding: a thin bar.
                  Modifier.fillMaxWidth().height(if (solid) 4.dp else 13.dp).alpha(if (answer == "no") 0.45f else 1f).clip(RoundedCornerShape(6.dp)).background(if (solid) col.copy(alpha = 0.22f) else Color.Transparent).clickable { model.open(it2.optString("key")) }.padding(horizontal = 6.dp),
                  contentAlignment = Alignment.CenterStart,
                ) {
                  if (!solid) Box(Modifier.size(9.dp).clip(CircleShape).then(if (answer == "invited") Modifier.border(1.5.dp, col, CircleShape) else Modifier.background(col)))
                }
              }
            }
            if (c.optInt("more") > 0) Text("+${c.optInt("more")} more", fontSize = 11.sp, lineHeight = 13.sp, color = Tokens.text2, modifier = Modifier.padding(horizontal = 6.dp))
            if (wide) c.arr("tasks").forEach { t -> TaskMark(t.optString("title"), Modifier.fillMaxWidth()) { model.open(t.optString("key")) } }
          }
        }
      }
    }
  }
}

/** The alert picker: the usual times, or Custom…: a time before the event as hours and minutes ("15:00", "0:30", up to 168:00). */
@Composable
private fun AlertPick(options: List<JSONObject>, current: String, plain: Boolean = false, onPick: (String) -> Unit) {
  var custom by remember { mutableStateOf(false) }
  // A time chosen with Custom… shows by its name, though the list it came with doesn't have it.
  val known = options.map { it.optString("value") to it.optString("label") }
  val listed = if (known.any { it.first == current } || current.toLongOrNull() == null) known else known + (current to beforeLabel(current.toLong()))
  Select(listed + ("custom" to "Custom…"), current, plain = plain) { v -> if (v == "custom") custom = true else onPick(v) }
  if (custom) {
    // Three wheels: days, hours and minutes before, opening on the alert there is.
    val m = current.toLongOrNull()?.coerceAtLeast(0) ?: 15L
    var d by remember { mutableStateOf((m / 1440).toInt().coerceAtMost(7)) }
    var h by remember { mutableStateOf(((m % 1440) / 60).toInt()) }
    // Minutes in steps of 5, rounded up: an alert typed on the Mac as 3 minutes opens at 5.
    var mi by remember { mutableStateOf((((m % 60) + 4) / 5 * 5).toInt().coerceAtMost(55)) }
    WebSheet({ custom = false }) {
      SheetTitle("Alert")
      Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NumberWheel((0..7).toList(), d, "days", { d = it }, Modifier.weight(1f))
        NumberWheel((0..23).toList(), h, "hours", { h = it }, Modifier.weight(1f))
        NumberWheel((0..55 step 5).toList(), mi, "minutes", { mi = it }, Modifier.weight(1f))
      }
      Text("before the event", color = Tokens.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp))
      val total = minOf(d * 1440L + h * 60L + mi, 7 * 1440L)
      Btn("Done", { if (total > 0) onPick(total.toString()); custom = false }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = BtnKind.Primary, lg = true, enabled = total > 0)
    }
  }
}

/** A task with a date: where it comes from, when, its notes. It is changed in its own app. */
@Composable
private fun TaskCard(model: CalendarModel, c: JSONObject) {
  val ctx = LocalContext.current
  val from = c.optString("from")
  val open = remember(from) { ctx.packageManager.getLaunchIntentForPackage("app.uuob.${c.optString("app")}") }
  DetailSheet(c.optString("title"), { model.card = null }) {
    Text(c.optString("when"), fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
    Spacer(Modifier.height(10.dp))
    IconRow("tasks", last = !c.optBoolean("hasNotes") && open == null) { Text("A task from $from", fontSize = 16.sp, modifier = Modifier.weight(1f)) }
    if (c.optBoolean("hasNotes")) LinkedText(c.arr("notes"), Modifier.padding(top = 14.dp))
    if (open != null) Btn("Open in $from", { model.card = null; ctx.startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, Modifier.fillMaxWidth().padding(top = 18.dp), lg = true)
  }
}

@Composable
private fun CardSheet(model: CalendarModel, c: JSONObject) {
  if (c.optBoolean("task")) return TaskCard(model, c)
  val uri = LocalUriHandler.current
  var peopleOpen by remember(c.optString("answerKey")) { mutableStateOf(false) }
  var joiningOpen by remember(c.optString("answerKey")) { mutableStateOf(false) }
  // The kit's detail card: the title with Edit and ✕, then the lines and rows.
  DetailSheet(c.optString("title"), { model.card = null }, actions = {
    if (c.optBoolean("canEdit")) IconBtn("edit", { model.edit(c.getJSONObject("event").optString("key")) }, size = 19.dp, description = "Edit")
  }) {
    Text(c.optString("when"), fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
    c.text("repeat")?.let { Text(it, fontSize = 14.sp, color = Tokens.text2, modifier = Modifier.padding(top = 6.dp)) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
      Box(Modifier.size(9.dp).clip(CircleShape).background(Colors.of(c.optString("color")))); Spacer(Modifier.width(7.dp))
      Text(c.optString("calendar"), fontSize = 14.sp, color = Tokens.text2)
    }
    c.optJSONObject("meeting")?.let { m ->
      Btn({ runCatching { uri.openUri(m.optString("url")) } }, Modifier.fillMaxWidth().padding(top = 18.dp), kind = BtnKind.Primary, lg = true) {
        Icon24("video", size = 20.dp, stroke = 1.8f)
        Text("Join ${m.optString("name")}", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(m.optString("host"), color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
      }
    }
    Spacer(Modifier.height(10.dp))
    if (c.optString("place").isNotEmpty()) IconRow("place") { Text(c.optString("place"), fontSize = 16.sp, modifier = Modifier.weight(1f)) }
    c.text("url")?.let { u -> IconRow("link", Modifier.clickable { runCatching { uri.openUri(u) } }, tint = MaterialTheme.colorScheme.primary) { Text(c.optString("url_shown"), fontSize = 16.sp, color = Tokens.accentText, modifier = Modifier.weight(1f)) } }
    if (c.optBoolean("timed")) IconRow("bell") {
      Box(Modifier.weight(1f)) {
        AlertPick(c.arr("alertOptions"), c.optString("alert"), plain = true) { v ->
          model.ownAlert(c.optString("answerKey"), v)
          model.card = JSONObject(c.toString()).put("alert", v)
        }
      }
    }
    val people = c.arr("people")
    if (people.isNotEmpty()) {
      IconRow("people", Modifier.clickable { peopleOpen = !peopleOpen }, last = peopleOpen) {
        Text(c.optString("peopleSummary"), fontSize = 16.sp, modifier = Modifier.weight(1f))
        Icon24("chevron", Modifier.rotate(if (peopleOpen) 90f else 0f), size = 16.dp, tint = Tokens.text3)
      }
      if (peopleOpen) {
        Column(Modifier.padding(start = 32.dp, top = 4.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          people.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              val (mark, col) = when (p.text("answer")) { "yes" -> "✓" to Colors.of("green"); "maybe" -> "?" to Colors.of("orange"); "no" -> "✕" to Colors.of("red"); else -> "" to Tokens.text3 }
              Box(Modifier.size(18.dp).clip(CircleShape).then(if (mark.isEmpty()) Modifier.border(1.5.dp, col, CircleShape) else Modifier.background(col.copy(alpha = 0.22f))), contentAlignment = Alignment.Center) {
                Text(mark, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = col)
              }
              Text(p.text("name")?.takeIf { it.isNotEmpty() } ?: p.optString("email"), fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (p.optBoolean("organizer")) Text("organizer", fontSize = 14.sp, color = Tokens.text2)
              if (p.optBoolean("you")) Text("you", fontSize = 14.sp, color = Tokens.text2)
            }
          }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Tokens.line))
      }
    }
    if (c.optBoolean("hasNotes")) LinkedText(c.arr("notes"), Modifier.padding(top = 14.dp))
    if (c.optBoolean("hasJoining")) {
      Row(Modifier.fillMaxWidth().heightIn(min = 38.dp).clickable { joiningOpen = !joiningOpen }, verticalAlignment = Alignment.CenterVertically) {
        Text("Joining details", fontSize = 14.sp, color = Tokens.text2); Spacer(Modifier.width(6.dp))
        Icon24("chevron", Modifier.rotate(if (joiningOpen) 90f else 0f), size = 15.dp, tint = Tokens.text3)
      }
      if (joiningOpen) LinkedText(c.arr("joining"), Modifier.padding(top = 2.dp), small = true)
    }
    if (c.optBoolean("asksAnswer")) {
      val opts = listOf("yes", "maybe", "no")
      val current = opts.indexOf(c.text("answer") ?: "")
      Segmented(listOf("Going", "Maybe", "No"), current, Modifier.fillMaxWidth().padding(top = 20.dp), fill = true) { model.answer(c.optString("answerKey"), opts[it]) }
    }
  }
}

@Composable
private fun LinkedText(parts: List<JSONObject>, modifier: Modifier, small: Boolean = false) {
  val link = Tokens.accentText
  val text = buildAnnotatedString {
    for (p in parts) {
      val href = p.text("href")
      if (href != null) withLink(LinkAnnotation.Url(href)) { withStyle(SpanStyle(color = link)) { append(p.optString("text")) } } else append(p.optString("text"))
    }
  }
  Text(text, modifier, fontSize = if (small) 13.sp else 15.sp, lineHeight = if (small) 19.sp else 22.sp, color = if (small) Tokens.text2 else MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun EventSheet(model: CalendarModel, start: JSONObject) {
  var ed by remember(start) { mutableStateOf(start) }
  fun set(k: String, v: Any?) { ed = JSONObject(ed.toString()).put(k, v ?: JSONObject.NULL) }
  fun setRep(k: String, v: Any?) { ed = JSONObject(ed.toString()).also { it.getJSONObject("repeat").put(k, v ?: JSONObject.NULL) } }
  val isNew = ed.text("id").isNullOrEmpty()
  val rep = ed.getJSONObject("repeat")
  val freq = rep.optString("freq")
  val allDay = ed.optBoolean("all_day")
  val cals = model.screen.arr("calendars").filter { it.optBoolean("canEdit") || it.optString("id") == ed.optString("calendar") }
  val cal = cals.firstOrNull { it.optString("id") == ed.optString("calendar") }
  // The kit's editor: the title big and editable with ✕, the calendar under it, then rows with icons.
  EditSheet(
    ed.optString("title"), { set("title", it) }, placeholder = "New event", isNew = isNew,
    onCancel = { model.editor = null }, onSave = { model.save(ed, null) }, onDelete = { model.delete(ed, null) },
    dirty = ed.toString() != start.toString(),
    underLead = { Box(Modifier.size(8.dp).clip(CircleShape).background(Colors.of(cal?.optString("color")))) },
    under = {
      ProvideText(Tokens.text2) { Select(cals.map { it.optString("id") to it.optString("name") }, ed.optString("calendar"), plain = true, small = true) { set("calendar", it) } }
    },
  ) {
    IconRow("clock") {
      Text("All-day", fontSize = 16.sp, modifier = Modifier.weight(1f))
      WebSwitch(allDay, { set("all_day", it) })
    }
    listOf(Triple("Starts", "date", "start"), Triple("Ends", "end_date", "end")).forEach { (label, dk, tk) ->
      IconRow(null) {
        Text(label, fontSize = 16.sp, color = Tokens.text2, modifier = Modifier.weight(1f))
        DateField(ed.optString(dk), plain = true) { if (dk == "date") ed = JSONObject(moveStart(ed.toString(), it)) else set("end_date", it) }
        if (!allDay) TimeField(ed.optString(tk), { t -> t?.let { set(tk, it) } }, Modifier.width(76.dp), plain = true)
      }
    }
    val freqs = mutableListOf("NONE" to "Never", "DAILY" to "Every day", "WEEKLY" to "Every week", "MONTHLY" to "Every month", "YEARLY" to "Every year")
    if (rep.has("raw")) freqs += "CUSTOM" to rep.optString("label")
    IconRow("repeat") { Select(freqs, freq, plain = true) { setRep("freq", it) }; Spacer(Modifier.weight(1f)) }
    if (freq == "WEEKLY") {
      val days = rep.strs("days")
      IconRow(null) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
          listOf("MO" to "M", "TU" to "T", "WE" to "W", "TH" to "T", "FR" to "F", "SA" to "S", "SU" to "S").forEach { (code, letter) ->
            val on = code in days
            Box(Modifier.size(34.dp).clip(CircleShape).background(if (on) MaterialTheme.colorScheme.primary else Tokens.surface2).clickable {
              val next = if (on) days - code else days + code
              if (next.isNotEmpty()) setRep("days", JSONArray(next))
            }, contentAlignment = Alignment.Center) { Text(letter, color = if (on) Color.White else Tokens.text2, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
          }
        }
      }
    }
    if (freq != "NONE" && freq != "CUSTOM") {
      val n = rep.optInt("interval", 1)
      val unit = (mapOf("DAILY" to "day", "WEEKLY" to "week", "MONTHLY" to "month", "YEARLY" to "year")[freq] ?: "") + if (n > 1) "s" else ""
      IconRow(null) {
        Text("Every", fontSize = 16.sp, color = Tokens.text2)
        WebField(n.toString(), { v -> v.toIntOrNull()?.let { setRep("interval", it.coerceIn(1, 99)) } }, Modifier.width(52.dp), minHeight = 36.dp, textStyle = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Center), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Text(unit, fontSize = 16.sp, color = Tokens.text2, modifier = Modifier.weight(1f))
        Select(listOf("never" to "forever", "until" to "until a date", "count" to "a number of times"), rep.optString("ends"), plain = true) { setRep("ends", it) }
      }
      when (rep.optString("ends")) {
        "until" -> IconRow(null) { Text("Until", fontSize = 16.sp, color = Tokens.text2, modifier = Modifier.weight(1f)); DateField(rep.optString("until"), plain = true) { setRep("until", it) } }
        "count" -> IconRow(null) {
          WebField(rep.optInt("count", 10).toString(), { v -> v.toIntOrNull()?.let { setRep("count", it.coerceIn(1, 999)) } }, Modifier.width(60.dp), minHeight = 36.dp, textStyle = TextStyle(fontSize = 16.sp, textAlign = TextAlign.Center), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
          Text("times", fontSize = 16.sp, color = Tokens.text2, modifier = Modifier.weight(1f))
        }
      }
    }
    if (!allDay) {
      val before = model.screen.opt("before").takeIf { it is Number }?.let { (it as Number).toLong() }
      IconRow("bell") { AlertPick(objects(alertOptions(ed.optString("alert"), before, true)), ed.optString("alert"), plain = true) { set("alert", it) }; Spacer(Modifier.weight(1f)) }
    }
    IconRow("place") { WebField(ed.optString("location"), { set("location", it) }, Modifier.weight(1f), placeholder = "Location", minHeight = 36.dp, border = false, textStyle = TextStyle(fontSize = 16.sp)) }
    IconRow("notes", last = true, top = true) { WebField(ed.optString("notes"), { set("notes", it) }, Modifier.weight(1f), placeholder = "Notes", singleLine = false, minHeight = 60.dp, border = false, textStyle = TextStyle(fontSize = 16.sp)) }
  }
}

@Composable
private fun ScopeSheet(model: CalendarModel, ed: JSONObject, ask: String) {
  val verb = if (ask == "save") "Change" else "Delete"
  val delete = ask == "delete"
  WebSheet({ model.scopeAsk = null }) {
    SheetTitle("$verb a repeating event")
    Text("$verb only this one, on ${friendlyDate(ed.optString("occurrence"))}, or every time it repeats?", color = Tokens.text2, modifier = Modifier.padding(top = 10.dp))
    ConfirmActions {
      Btn("All of them", { if (delete) model.delete(ed, "all") else model.save(ed, "all") }, Modifier.fillMaxWidth(), kind = if (delete) BtnKind.Danger else BtnKind.Primary, lg = true)
      Btn("Only this one", { if (delete) model.delete(ed, "this") else model.save(ed, "this") }, Modifier.fillMaxWidth(), kind = if (delete) BtnKind.Danger else BtnKind.Normal, lg = true)
      Btn("Cancel", { model.scopeAsk = null }, Modifier.fillMaxWidth(), lg = true)
    }
  }
}

/** `.share-row`: a grey pill as wide as the sheet (the kit's large button), blue text and icon. */
@Composable
private fun ShareRow(icon: String, text: String, onClick: () -> Unit) {
  Btn(onClick, Modifier.fillMaxWidth().padding(top = 18.dp), lg = true) {
    Icon24(icon, size = 18.dp, tint = Tokens.accentText)
    Text(text, color = Tokens.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalSheet(model: CalendarModel, c: JSONObject, export: (String) -> Unit) {
  var name by remember(c) { mutableStateOf(c.optString("name")) }
  var color by remember(c) { mutableStateOf(c.optString("color", "blue")) }
  val id = c.text("id")
  val from = c.optJSONObject("from")
  WebSheet({ model.calSheet = null }) {
    SheetTitle(if (from != null) c.optString("name") else if (id != null) "Edit calendar" else "New calendar")
    if (from != null) {
      Text("Shared by ${from.optString("name")}" + if (c.optBoolean("canWrite")) "" else " · view only", color = Tokens.text2, modifier = Modifier.padding(top = 10.dp))
    } else {
      WebField(name, { name = it }, Modifier.padding(top = 16.dp), placeholder = "Name, e.g. Work")
      ColorSwatches(color, { color = it }, Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), COLORS)
    }
    if (c.optBoolean("subscribed")) {
      val sub = model.data.arr("subs").firstOrNull { it.optString("id") == id }
      if (sub != null) Text("Updated ${ago(sub.optLong("refreshed"))}", fontSize = 14.sp, color = Tokens.text2, modifier = Modifier.padding(top = 16.dp))
      if (sub != null) ShareRow("download", "Update now") { model.refreshNow(id!!) }
    }
    if (id != null) ShareRow("share", "Save as .ics file") { export(id) }
    if (model.note.isNotEmpty()) Text(model.note, fontSize = 14.sp, color = Tokens.text2, modifier = Modifier.padding(top = 16.dp))
    if (c.optBoolean("main")) {
    } else if (id != null && from == null) {
      val shared = (c.optJSONArray("sharedWith")?.length() ?: 0) > 0
      ShareRow("share", if (shared) c.optString("note") else "Share calendar…") { model.share(id) }
    }
    FormActions(lead = {
      if (from != null) Btn("Leave calendar", { model.deleteCal(id!!, false) }, kind = BtnKind.Danger)
      else if (id != null && !c.optBoolean("main")) Btn("Delete", { model.deleteCal(id, c.optBoolean("subscribed")) }, kind = BtnKind.Danger)
    }) {
      if (from != null) Btn("Done", { model.calSheet = null }, kind = BtnKind.Primary)
      else {
        Btn("Cancel", { model.calSheet = null })
        Btn("Save", { model.saveCal(JSONObject(c.toString()).put("name", name).put("color", color)) }, kind = BtnKind.Primary, enabled = name.isNotBlank())
      }
    }
  }
}

@Composable
private fun SubscribeSheet(model: CalendarModel) {
  var url by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  WebSheet({ model.subscribing = false }) {
    SheetTitle("Subscribe to a link")
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      WebField(url, { url = it }, placeholder = "https://… or webcal://…", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
      WebField(name, { name = it }, placeholder = "Name (optional)")
    }
    FormActions {
      Btn("Cancel", { model.subscribing = false })
      Btn("Subscribe", { model.subscribeTo(url, name) }, kind = BtnKind.Primary, enabled = url.isNotBlank())
    }
  }
}

@Composable
private fun ImportSheet(model: CalendarModel, items: List<JSONObject>) {
  var targets by remember(items) { mutableStateOf(items.map { "new" }) }
  val cals = model.screen.arr("calendars").filter { it.optBoolean("canEdit") }
  WebSheet({ model.importItems = null }) {
    SheetTitle("Import")
    items.forEachIndexed { i, it ->
      Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(it.optString("name"), fontWeight = FontWeight.Bold)
          val err = it.text("error")
          if (err != null) Text(err, fontSize = 14.sp, color = Tokens.text2)
          else {
            val rep = it.optInt("repeating")
            Text("${it.optInt("events")} events${if (rep > 0) ", $rep repeating" else ""}", fontSize = 14.sp, color = Tokens.text2)
          }
        }
        if (it.text("error") == null) Select(listOf("new" to "New calendar") + cals.map { c -> c.optString("id") to "Into ${c.optString("name")}" }, targets[i]) { v -> targets = targets.toMutableList().also { t -> t[i] = v } }
      }
      Box(Modifier.fillMaxWidth().height(1.dp).background(Tokens.line))
    }
    FormActions {
      Btn("Cancel", { model.importItems = null })
      Btn("Import", { model.runImport(items.mapIndexed { i, it -> JSONObject(it.toString()).put("target", targets[i]) }) }, kind = BtnKind.Primary, enabled = items.any { it.text("error") == null })
    }
  }
}

@Composable
private fun CalendarSettings(model: CalendarModel, s: JSONObject) {
  val key = if (model.narrow) "narrow" else "wide"
  val sw = s.getJSONObject("switch").getJSONObject(key)
  val three = sw.optBoolean("three")
  SettingsSheet(onClose = { model.settingsOpen = false }, week = true) {
    SettingsGroup("Calendar") {
      // How a date is written in numbers (holding the title shows today's).
      val formats = s.arr("dateFormats")
      IconRow("calendar", last = true) {
        Text("Date", fontSize = 16.sp, modifier = Modifier.weight(1f))
        Segmented(formats.map { it.optString("name") }, formats.indexOfFirst { it.optString("id") == s.optString("dateFormat") }.coerceAtLeast(0)) { model.setDateFormat(formats[it].optString("id")) }
      }
    }
    SettingsGroup("Views") {
      val on = s.arr("views").map { it.optString("id") }
      // At most four: the switch stays small.
      val most = 4
      VIEWS.forEachIndexed { i, (id, name) ->
        val ticked = id in on
        val can = if (ticked) on.size > 1 else on.size < most
        IconRow(if (i == 0) "calendar" else null, Modifier.clickable(enabled = can) { model.setViews(if (ticked) on - id else on + id) }, last = i == VIEWS.size - 1) {
          Text(name, fontSize = 16.sp, modifier = Modifier.weight(1f))
          Check(ticked, null, { if (can) model.setViews(if (ticked) on - id else on + id) }, enabled = can || ticked)
        }
      }
    }
    SettingsGroup("Events") {
      val before = s.opt("before").takeIf { it is Number }?.let { (it as Number).toLong() }
      val current = before?.toString() ?: "none"
      IconRow("bell") {
        Text("Default alert", fontSize = 16.sp, modifier = Modifier.weight(1f))
        AlertPick(objects(alertOptions(current, before, false)), current, plain = true) { model.setBefore(it.toLongOrNull()) }
      }
      val emails = s.strs("emails")
      IconRow("at", last = emails.isEmpty()) {
        Text("Your addresses", fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (emails.isEmpty()) Text("None yet", fontSize = 16.sp, color = Tokens.text3)
      }
      emails.forEachIndexed { i, a -> IconRow(null, last = i == emails.size - 1) { Text(a, fontSize = 16.sp, color = Tokens.text2, modifier = Modifier.weight(1f), maxLines = 1); IconBtn("close", { model.forgetAddress(a) }, size = 16.dp, description = "Forget") } }
    }
  }
}
