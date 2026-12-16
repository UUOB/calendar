// Calendar's window: the calendars on the left, the header, then the week
// (the hour grid) or the month, as Calendar.svelte laid them out.

import AppKit
import SwiftUI

/// The hours' column on the left of the week and day views (and the room the
/// all-day label and the weekday row leave for it): 48, labels right-aligned.
let gutter: CGFloat = 48

struct CalendarView: View {
    @Bindable var model: CalendarModel
    @Bindable var updater: Updater

    var body: some View {
        let s = model.screen
        // The calendars on the left (open or closed), the calendar on the right.
        SidebarScaffold {
            Sidebar(model: model, s: s)
        } content: {
            GeometryReader { geo in
                VStack(spacing: 0) {
                    Header(model: model, updater: updater, s: s, compact: geo.size.width < 600)
                    switch s.view.string {
                    case "month": MonthView(model: model, s: s)
                    case "year": YearView(model: model, s: s)
                    default: WeekView(model: model, s: s)
                    }
                }
                // The days fit the page's width inside its margins.
                .background(GeometryReader { inner in
                    Color.clear.onAppear { fit(inner.size.width) }.onChange(of: inner.size.width) { fit(inner.size.width) }
                })
                // The kit's page frame; the grid runs to the window's foot.
                .pageFrame(maxWidth: nil, bottom: 0)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(Look.bg)
                // ← → and T move through days without a modifier, when no field has the keys.
                .focusable().focusEffectDisabled()
                .onKeyPress(.leftArrow) { model.move(-1); return .handled }
                .onKeyPress(.rightArrow) { model.move(1); return .handled }
                .onKeyPress("t") { model.cursor = today(); return .handled }
                .onKeyPress(.escape) {
                    guard model.spread != nil else { return .ignored }
                    model.fold()
                    return .handled
                }
            }
        } footer: {
            SettingsFoot { model.settingsOpen = true }
        }
        // ⌘K, ⌘?, and C / ? where no field is typing (docs/design.md).
        .uuobKeys(CalendarMacApp.commands(model))
        .ignoresSafeArea(.container, edges: .top)
        .foregroundStyle(Look.text)
        .overlay(alignment: .bottom) { Toast(text: model.busy.isEmpty ? model.note : model.busy) }
        .task(id: model.note) {
            // A note goes away by itself.
            guard !model.note.isEmpty else { return }
            try? await Task.sleep(for: .seconds(4))
            model.note = ""
        }
        .sheet(item: $model.openCard) { c in CardSheet(model: model, c: c) }
        // The editor keeps one identity while it is open, so "only this one or all?" can sit on top of it.
        .sheet(item: Binding(get: { model.editor.map { Keyed($0, id: "editor") } }, set: { if $0 == nil { model.editor = nil; model.scopeAsk = nil } })) { k in
            EventSheet(model: model, start: k.value)
        }
        .sheet(item: $model.calSheet) { c in CalSheet(model: model, start: c) }
        .sheet(isPresented: $model.subscribing) { SubscribeSheet(model: model) }
        .sheet(item: Binding(get: { model.importItems.map { Keyed(J($0.map { $0.value as Any }), id: "import") } }, set: { if $0 == nil { model.importItems = nil } })) { _ in
            ImportSheet(model: model, items: model.importItems ?? [])
        }
        .sheet(item: $model.importResult) { r in ImportResult(result: r) }
        .sheet(isPresented: $model.settingsOpen) { CalendarSettings(model: model, s: model.screen) }
    }
}

extension CalendarView {
    /// How many days fit in the page's width `w`: each column at least 96 points, after the hours on the left.
    func fit(_ w: CGFloat) {
        let n = max(1, Int((w - gutter) / 96))
        let next = n >= 7 ? nil : n
        if model.fit != next { model.fit = next }
    }
}

/// A value for `.sheet(item:)` with an identity of its own (a new event has no id yet).
struct Keyed: Identifiable {
    let value: J
    let id: String
    init(_ value: J, id: String) {
        self.value = value
        self.id = id
    }
}

/// A button that shrinks a little while pressed.
struct PressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.96 : 1).animation(.easeOut(duration: 0.12), value: configuration.isPressed)
    }
}

// MARK: - Sidebar

struct Sidebar: View {
    @Bindable var model: CalendarModel
    let s: J

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                SidebarLabel("Calendars", first: true)
                ForEach(s.calendars.array) { c in CalRow(model: model, c: c) }
                SidebarAddRow("Add calendar…", menu: {
                    Button { model.calSheet = J(["name": "", "color": Palette.names[(s.calendars.array.count + 1) % Palette.names.count]]) } label: { Text("New calendar") }
                    Button { model.subscribing = true } label: { Text("Subscribe to a link") }
                    Button { model.pickFiles() } label: { Text("Import a file") }
                })
                SidebarLabel("From other apps")
                HStack(spacing: SidebarMetrics.gap) {
                    Button { model.toggleTasks() } label: { Check(on: s.showTasks.bool, ring: Look.text2, size: 18).frame(width: SidebarMetrics.icon) }.buttonStyle(PressStyle()).uuobHint("Show tasks")
                    Text("Tasks with dates").font(.system(size: 14, weight: .medium)).lineLimit(1)
                    Spacer(minLength: 4)
                    if !s.showTasks.bool { Ico("lock", size: 13).foregroundStyle(Look.text3) }
                }
                .padding(.horizontal, SidebarMetrics.inset).frame(height: SidebarMetrics.row)
            }
        }
    }
}

/// `.cal-row`: its check in the calendar's colour, the name, marks, and Edit on hover.
struct CalRow: View {
    @Bindable var model: CalendarModel
    let c: J
    @State private var hover = false
    var body: some View {
        HStack(spacing: SidebarMetrics.gap) {
            Button { model.toggleCal(c.id) } label: { Check(on: !c.hidden.bool, ring: Palette.color(c.color.string), size: 18).frame(width: SidebarMetrics.icon) }
                .buttonStyle(PressStyle()).uuobHint("\(c.hidden.bool ? "Show" : "Hide") \(c.name.string)")
            // Fills the row itself: a Spacer after it would cost the stack's 10 of spacing too.
            Text(c.name.string).font(.system(size: 14, weight: .medium)).lineLimit(1)
                .frame(maxWidth: .infinity, alignment: .leading)
            // Edit takes the marks' place only while hovered, so the name has the room otherwise.
            if hover {
                Button { model.calSheet = c } label: { Ico("edit", size: 14) }
                    .buttonStyle(IconButtonStyle()).frame(width: 26, height: 26)
                    .uuobHint(c.from.isNull ? "Edit" : "About this calendar")
            } else {
                if c.subscribed.bool { Ico("link", size: 13).foregroundStyle(Look.text3).uuobHint("Subscribed to a link") }
                if c.shared.bool { Ico("people", size: 13).foregroundStyle(Look.text3).uuobHint(c.note.string) }
            }
        }
        .padding(.leading, SidebarMetrics.inset).padding(.trailing, hover ? 3 : SidebarMetrics.inset).frame(height: SidebarMetrics.row)
        .background(hover ? Look.hover : .clear, in: RoundedRectangle(cornerRadius: SidebarMetrics.radius, style: .continuous))
        .onHover { hover = $0 }
        // The button is gone until hovered; VoiceOver still reaches it here.
        .accessibilityElement(children: .contain)
        .accessibilityAction(named: c.from.isNull ? "Edit" : "About this calendar") { model.calSheet = c }
    }
}

// MARK: - Header

/// The big title: the month and year (the year alone in the year view).
/// Rested on for a moment, it shows today's date in numbers in the
/// format chosen in Settings (25.11 2026), until the pointer leaves.
struct DateTitle: View {
    let s: J
    /// A narrow window: the kit's smaller title.
    @Environment(\.uuobCompact) private var compact
    @State private var showDate = false
    @State private var wait: Task<Void, Never>?

    var body: some View {
        let year = Text(" \(s.title.year.text)").fontWeight(.regular).foregroundStyle(Look.text2)
        let text = showDate
            ? Text(s.title.date.string).fontWeight(.bold) + (s.dateFormat.string == "ymd" ? Text("") : year)
            : s.view.string == "year" ? Text(s.title.year.text).fontWeight(.bold) : Text(s.title.month.string).fontWeight(.bold) + year
        text.font(.system(size: PageTitle.size(compact: compact))).tracking(compact ? -0.45 : -0.55).lineLimit(1).minimumScaleFactor(0.6).layoutPriority(1)
            .monospacedDigit()
            .onHover { inside in
                wait?.cancel()
                if inside {
                    wait = Task {
                        try? await Task.sleep(for: .milliseconds(600))
                        if !Task.isCancelled { showDate = true }
                    }
                } else {
                    showDate = false
                }
            }
    }
}

/// The title row (the month alone) and, on the window buttons' line, the
/// view switcher in the middle and the update button, ‹ Today › and + at the right.
/// With the sidebar open in a wide window the month goes on that line too,
/// and the title row is gone (`uuobTitleOnBar`).
struct Header: View {
    @Bindable var model: CalendarModel
    @Bindable var updater: Updater
    let s: J
    /// A narrow window: a smaller title.
    var compact = false
    @Environment(\.uuobTitleOnBar) private var onBar

    var body: some View {
        Group {
            if onBar {
                Color.clear.frame(height: 0)
            } else {
                HStack(spacing: 12) { DateTitle(s: s); Spacer(minLength: 0) }
                    // Denser than other pages' 16: the week's own header row follows at once.
                    .padding(.bottom, compact ? 8 : 10)
            }
        }
            .uuobToolbar {
                DateTitle(s: s)
            } center: {
                Segmented(s.views.array.map { ($0.id, $0.name.string) }, selected: s.view.string) { model.show($0) }.fixedSize()
            } trailing: {
                // On the top row's right end: the update button, ‹ Today ›, the +.
                HStack(spacing: 8) {
                    UpdateButton(updater: updater)
                    HStack(spacing: 4) {
                        IconButton("left", help: "Previous") { model.move(-1) }
                        Button("Today") { model.cursor = today() }.fixedSize()
                        IconButton("right", help: "Next") { model.move(1) }
                    }
                    PlusButton(help: "New event") { model.newEventOn(nil) }
                }
            }
    }
}

// MARK: - Week

struct WeekView: View {
    @Bindable var model: CalendarModel
    let s: J

    @State private var wheel: Any?

    var body: some View {
        GeometryReader { geo in
            grid(total: max(0, geo.size.width - gutter))
        }
        // A two-finger swipe sideways in a day spreads it out.
        .onAppear {
            wheel = NSEvent.addLocalMonitorForEvents(matching: .scrollWheel) { [model] e in
                MainActor.assumeIsolated { model.wheel(e) } ? nil : e
            }
        }
        .onDisappear { if let wheel { NSEvent.removeMonitor(wheel) }; wheel = nil }
    }

    private func grid(total: CGFloat) -> some View {
        let cols = s.columns.array
        let base = total / CGFloat(max(1, cols.count))
        return VStack(spacing: 0) {
            // The days.
            HStack(spacing: 0) {
                Color.clear.frame(width: gutter, height: 1)
                ForEach(cols, id: \.dateId) { col in
                    let today = col.today.bool
                    // A click on the date spreads that day out, its events side by side (again: back).
                    Button {
                        model.spreadDay(col)
                    } label: {
                        // The weekday and the date; just the date when the column is too narrow (never a letter a line).
                        // The weekday folds away in place rather than being swapped out, so while days
                        // widen and narrow it doesn't fly in from the window's edge.
                        let wide = base >= 84
                        HStack(alignment: .firstTextBaseline, spacing: wide ? 5 : 0) {
                            Text(col.weekday.string.uppercased()).font(.system(size: 13, weight: .medium)).tracking(0.3)
                                .foregroundStyle(today ? Palette.color("red") : Look.text2).lineLimit(1).fixedSize()
                                .frame(width: wide ? nil : 0, alignment: .trailing).clipped().opacity(wide ? 1 : 0)
                            Text("\(col.day.int)").font(.system(size: 17, weight: .semibold))
                                .foregroundStyle(today ? .white : Look.text)
                                .frame(width: 28, height: 28).background(today ? Palette.color("red") : .clear, in: Circle())
                        }
                        // A Mac's weekday row: 34 high.
                        .frame(maxWidth: .infinity, minHeight: 34).contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .opacity(1 - 0.5 * model.recede(col.date.string))
                }
            }
            .clipped()
            // The all-day row.
            HStack(alignment: .top, spacing: 0) {
                // The padding inside the `gutter` the hours take, so the columns line up.
                Text("all-day").font(.system(size: 11)).foregroundStyle(Look.text3).padding(.trailing, 8).padding(.top, 6).frame(width: gutter, alignment: .trailing)
                ForEach(cols, id: \.dateId) { col in
                    VStack(alignment: .leading, spacing: 2) {
                        ForEach(col.allDay.array, id: \.keyId) { p in AllDayPill(model: model, p: p) }
                        ForEach(col.tasksAllDay.array, id: \.titleId) { t in TaskMark(title: t.title.string) { model.open(t.key.string) } }
                    }
                    .padding(.horizontal, 2).padding(.vertical, 3)
                    .opacity(1 - 0.5 * model.recede(col.date.string))
                    .frame(maxWidth: .infinity, minHeight: 30, alignment: .topLeading)
                    .overlay(alignment: .leading) { Rectangle().fill(Look.line).frame(width: 1) }
                }
            }
            Rectangle().fill(Look.lineStrong).frame(height: 1)
            // The hours.
            ScrollViewReader { proxy in
                ScrollView(.vertical) {
                    HStack(alignment: .top, spacing: 0) {
                        Hours(hour12: model.settings.hour12)
                        ForEach(Array(cols.enumerated()), id: \.element.dateId) { i, col in
                            // The day spread out lies over its neighbours.
                            DayColumn(model: model, col: col, nowMinute: s.nowMinute.int, colX: CGFloat(i) * base, gridW: total)
                                .frame(width: base)
                                .zIndex(model.shownSpread?.date == col.date.string ? 1 : 0)
                        }
                    }
                    .frame(height: HOUR * 24)
                }
                // A scroll bar would take width from the days, and they'd no longer line up with the heads above.
                .scrollIndicators(.never)
                .onAppear { proxy.scrollTo("h7", anchor: .top) }
            }
        }
        // The days that can spread: overlapping events that get lanes of about 90 side by side;
        // and in a narrow day, a single lane too when the sheet can be wider than the day
        // and about as wide as a stacked sheet (else spreading only narrows it).
        // A spread day that is no longer shown, or has lost its events, is let go.
        .onChange(of: spreadable(cols, total: total, base: base), initial: true) { _, days in
            model.spreadable = days
            if let sp = model.spread, !days.contains(sp.date) { model.spread = nil; model.wheelSwipe = nil }
        }
    }

    private func spreadable(_ cols: [J], total: CGFloat, base: CGFloat) -> [String] {
        cols.filter { (col: J) -> Bool in
            let lanes = CGFloat(col.timed.array.map { $0.lanes.double }.max() ?? 0)
            guard lanes > 0 else { return false }
            let sw = min(total - 20 - model.spreadRuler, max(base, lanes * 130))
            if lanes >= 2 && sw / lanes >= 90 { return true }
            // A single day (Day view) has nothing to widen into.
            return cols.count > 1 && sw > base && sw / lanes >= base * 0.8
        }.map(\.date.string)
    }
}

extension CalendarModel {
    /// How far a drag or swipe goes to spread events all the way, in points.
    static let spreadTravel: CGFloat = 110

    /// The time column down a spread-out day's sheet (wider for "10 AM").
    var spreadRuler: CGFloat { settings.hour12 ? 52 : 46 }

    /// The day spread out, if it is still on screen with its events (else nothing is).
    var shownSpread: Spread? { spread.flatMap { spreadable.contains($0.date) ? $0 : nil } }

    /// How far the other days step back while one is spread out (0...1, the sheet's own amount).
    func recede(_ date: String) -> CGFloat {
        shownSpread.map { $0.date == date ? 0 : min(1, max(0, $0.amount)) } ?? 0
    }

    /// What a drag in `day` moves: the day already spread out, wherever the drag is
    /// (so it folds), else `day` itself.
    func spreadGroup(_ day: Spread) -> (group: Spread, from: CGFloat) {
        if let sp = shownSpread, sp.amount > 0.02 { return (sp, sp.amount) }
        return (day, 0)
    }

    /// A sideways drag or swipe of `dx` in a day: from stacked
    /// it spreads them out (`spreadTravel`: all the way), from spread out it folds
    /// them back. A short spring follows the finger, so the steps between events blend.
    /// A day that can't spread (gone, emptied, no room) is left alone.
    func spreadDrag(_ group: Spread, from: CGFloat, dx: CGFloat) {
        guard spreadable.contains(group.date) else { return }
        var g = group
        let moved = abs(dx) / Self.spreadTravel
        g.amount = min(1, max(0, from > 0.5 ? 1 - moved : moved))
        withAnimation(.interactiveSpring(response: 0.07, dampingFraction: 0.9)) { spread = g }
    }

    /// On letting go: a flick (`speed`, points a second along the drag) goes all the
    /// way; else past 30 % of the way it goes on, below it goes back. The spring keeps
    /// the finger's speed, so it glides on instead of starting over.
    func spreadEnd(startedOpen: Bool, speed: CGFloat) {
        guard let g = spread else { return }
        let moved = startedOpen ? 1 - g.amount : g.amount
        let goOn = speed > 350 || (speed > -350 && moved >= 0.3)
        if startedOpen != goOn {
            withAnimation(.spring(response: 0.17, dampingFraction: 0.8)) { spread?.amount = 1 }
        } else {
            fold(.spring(response: 0.17, dampingFraction: 0.8))
        }
    }

    /// Folds the spread-out day: its events slide back and the sheet shrinks away, and
    /// only then is the day let go, so until then it stays on top of the days beside it.
    func fold(_ animation: Animation = .spring(duration: 0.15)) {
        guard spread != nil else { return }
        withAnimation(animation, completionCriteria: .logicallyComplete) { spread?.amount = 0 } completion: {
            MainActor.assumeIsolated { if self.spread?.amount == 0 { self.spread = nil } }
        }
    }

    /// A click on a day's date: it spreads out, its events side by side; again, it goes back.
    /// A day with no timed events (or no room beside it) has nothing to spread.
    func spreadDay(_ col: J) {
        let date = col.date.string
        if spread?.date == date { fold(.spring(response: 0.18, dampingFraction: 0.82)); return }
        guard spreadable.contains(date) else { return }
        withAnimation(.spring(response: 0.18, dampingFraction: 0.82)) { spread = Spread(date: date, amount: 1) }
    }

    /// A trackpad scroll: sideways in a day it spreads it (true:
    /// handled, the grid doesn't scroll); anything else goes on to the grid.
    func wheel(_ e: NSEvent) -> Bool {
        // Not in a card, the editor or Settings, which open as sheets over the grid.
        guard e.window?.sheetParent == nil, e.window?.attachedSheet == nil else { return false }
        if !e.momentumPhase.isEmpty {
            // The glide after a swipe that spread events moves nothing.
            if e.momentumPhase == .ended { let eaten = wheelGlide; wheelGlide = false; return eaten }
            return wheelGlide
        }
        // Only trackpad gestures (with a start and an end); other smooth scrolling just scrolls.
        guard e.hasPreciseScrollingDeltas, !e.phase.isEmpty else { return false }
        if e.phase == .began || e.phase == .mayBegin { wheelSwipe = nil; wheelDecided = false; wheelGlide = false; wheelStart = .zero }
        if !wheelDecided {
            wheelStart.width += e.scrollingDeltaX
            wheelStart.height += e.scrollingDeltaY
            // Decided once the fingers have moved a little: mostly sideways, over a day with events (or anywhere, to fold).
            guard abs(wheelStart.width) + abs(wheelStart.height) >= 4 || e.phase == .ended else { return false }
            wheelDecided = true
            // The hovered day counts only while it still has events on screen: a reload may have emptied it.
            let over = hoveredDay.flatMap { spreadable.contains($0.date) ? $0 : nil }
            guard abs(wheelStart.width) > abs(wheelStart.height) * 1.5, let h = over ?? shownSpread else { return false }
            let (g, from) = spreadGroup(h)
            // Counting what went by while deciding (this event's own part is added below).
            wheelSwipe = (g, from, wheelStart.width - e.scrollingDeltaX, 0, e.timestamp)
        }
        guard var sw = wheelSwipe else { return false }
        if e.scrollingDeltaX != 0 {
            sw.dx += e.scrollingDeltaX
            // The speed along the swipe (away from where it began), smoothed over the last few events.
            let dt = max(e.timestamp - sw.at, 0.004)
            let along = e.scrollingDeltaX * (sw.dx < 0 ? -1 : 1)
            sw.speed = sw.speed * 0.5 + along / dt * 0.5
            sw.at = e.timestamp
        }
        wheelSwipe = sw
        spreadDrag(sw.group, from: sw.from, dx: sw.dx)
        if e.phase == .ended || e.phase == .cancelled {
            spreadEnd(startedOpen: sw.from > 0.5, speed: e.timestamp - sw.at > 0.1 ? 0 : sw.speed)
            wheelSwipe = nil
            wheelGlide = true
        }
        return true
    }
}

/// The hour labels on the left (each anchor is where "Today" scrolls to).
struct Hours: View {
    let hour12: Bool
    var body: some View {
        VStack(spacing: 0) {
            ForEach(0..<24, id: \.self) { h in
                ZStack(alignment: .topTrailing) {
                    Color.clear
                    if h > 0 {
                        Text(hourLabel(hour: Int64(h), hour12: hour12)).font(.system(size: 11)).foregroundStyle(Look.text3)
                            .lineLimit(1).fixedSize().offset(y: -7).padding(.trailing, 8)
                    }
                }
                .frame(height: HOUR).id("h\(h)")
            }
        }
        .frame(width: gutter)
    }
}

/// How far a spread-out day's sheet goes from the page's colour toward the raised one (its events' backing matches).
private let sheetLift = 0.5

/// One day of the grid: its lines, its events (stacked, or spread out side by side
/// on a sheet over the days beside it), drag to make one, the line for now.
struct DayColumn: View {
    @Bindable var model: CalendarModel
    let col: J
    let nowMinute: Int
    /// Where this day starts in the grid, and the grid's width: a spread-out day's sheet stays inside the grid.
    let colX: CGFloat
    let gridW: CGFloat
    /// The time column down the sheet's left edge (wider for "10 AM").
    private var rulerW: CGFloat { model.spreadRuler }
    /// How many lanes the day's most overlapping events need spread out (at least two lanes' worth of sheet).
    private var lanesNeeded: Int { max(2, col.timed.array.map(\.lanes.int).max() ?? 1) }
    private var spreadHere: Bool { model.shownSpread?.date == col.date.string }
    @State private var drag: (from: Int, to: Int)?
    /// A sideways drag on events: how spread out they were when it began.
    @State private var dragFrom: CGFloat?
    @State private var dragGroup: Spread?
    /// A click beside spread-out events puts them back; it makes no event.
    @State private var closing = false

    /// Where an event sits: stacked like sheets of paper (later ones on top, shifted
    /// right by their depth, moved down past the titles they would cover as far as their length allows; the same on
    /// every platform), or, while its day is spread out, in its own lane side by side on the sheet:
    /// 130 a lane, centred on the day, past the time column, the sheet 4 inside the grid.
    /// `rest`: where it's heading (mid-swipe, the nearer end).
    private func blockRect(_ b: J, w: CGFloat, rest: Bool = false) -> (rect: CGRect, stacked: Bool) {
        let top = CGFloat(b.start.double) / 60 * HOUR + 1
        let full = CGFloat(b.end.double - b.start.double) / 60 * HOUR - 2
        // About 14 a level at first, every depth still apart, never past 55 % of the day.
        let cap = w * 0.55
        let indent = cap > 0 ? cap * (1 - exp(-14 * CGFloat(b.depth.double) / cap)) : 0
        let shift = CGFloat(b.shift.double)
        let height = max(22, full - shift)
        // Kept inside the day.
        let y = min(top + shift, HOUR * 24 - height)
        let stacked = CGRect(x: indent + 2, y: y, width: max(8, w - indent - 4), height: height)
        guard let sp = model.shownSpread, sp.date == col.date.string else { return (stacked, true) }
        // The sheet reaches 6 past the lanes' block on each side (its padding less the lanes' inset).
        let rw = rulerW
        let sw = min(gridW - 20 - rw, max(w, CGFloat(lanesNeeded) * 130))
        let x0 = min(max(colX + w / 2 - (sw + rw) / 2, 10), gridW - 10 - sw - rw) + rw - colX
        let lanes = CGFloat(max(1, b.lanes.double))
        let side = CGRect(x: x0 + CGFloat(b.lane.double) / lanes * sw + 2, y: min(top, HOUR * 24 - max(22, full)), width: max(8, sw / lanes - 4), height: max(22, full))
        let a = rest ? (sp.amount >= 0.5 ? 1 : 0) : sp.amount
        let mix = { (x: CGFloat, y: CGFloat) in x + (y - x) * a }
        return (CGRect(x: mix(stacked.minX, side.minX), y: mix(stacked.minY, side.minY), width: mix(stacked.width, side.width), height: mix(stacked.height, side.height)), a < 0.5)
    }

    private func snap(_ y: CGFloat) -> Int { max(0, min(1425, Int((y / HOUR * 4).rounded()) * 15)) }

    var body: some View {
        GeometryReader { geo in
            let w = geo.size.width
            // How far this day is spread out; kept while it folds (amount heading to 0), so the sheet shrinks away with the events.
            let open = model.shownSpread.flatMap { $0.date == col.date.string ? min(1, $0.amount) : nil }
            ZStack(alignment: .topLeading) {
                // The background takes the clicks and drags; the events above take their own.
                // Its own width: the sheet makes the stack wider, and this mustn't spill over the next days.
                Rectangle().fill(col.today.bool ? Look.accent.opacity(0.03 * (1 - (open ?? 0))) : .clear)
                    .frame(width: w)
                    .contentShape(Rectangle())
                    // Sideways widens or folds the day; down makes an event; a click makes
                    // an hour's event (or, while something is spread out, only folds it).
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { v in
                                if closing { return }
                                if let from = dragFrom, let g = dragGroup {
                                    model.spreadDrag(g, from: from, dx: v.translation.width); return
                                }
                                if let d = drag {
                                    drag = (d.from, max(d.from + 15, min(1440, snap(v.location.y)))); return
                                }
                                let t = v.translation
                                guard abs(t.width) > 6 || abs(t.height) > 6 else { return }
                                if abs(t.width) > abs(t.height) {
                                    // Nothing to spread in a day with no timed events (or no room): the drag does nothing.
                                    if model.shownSpread == nil && !model.spreadable.contains(col.date.string) { closing = true; return }
                                    let (g, from) = model.spreadGroup(Spread(date: col.date.string))
                                    (dragGroup, dragFrom) = (g, from)
                                    model.spreadDrag(g, from: from, dx: t.width)
                                } else if model.shownSpread != nil {
                                    closing = true
                                    model.fold()
                                } else {
                                    let m = snap(v.startLocation.y)
                                    drag = (m, max(m + 15, min(1440, snap(v.location.y))))
                                }
                            }
                            .onEnded { v in
                                if let from = dragFrom {
                                    dragFrom = nil; dragGroup = nil
                                    model.spreadEnd(startedOpen: from > 0.5, speed: v.velocity.width * (v.translation.width < 0 ? -1 : 1))
                                    return
                                }
                                if closing { closing = false; return }
                                if model.shownSpread != nil, drag == nil { model.fold(); return }
                                let m = snap(v.startLocation.y)
                                let d = drag ?? (m, m + 60)
                                drag = nil
                                model.newEventOn(col.date.string, start: hhmm(d.from), end: hhmm(min(d.to, 1439)))
                            }
                    )
                Canvas { ctx, size in
                    // Every other hour faintly striped, the same hours as on a spread-out day's sheet.
                    for h in stride(from: 0, to: 24, by: 2) {
                        ctx.fill(Path(CGRect(x: 0, y: CGFloat(h) * HOUR, width: size.width, height: HOUR)), with: .color(Look.text.opacity(0.008)))
                    }
                    // The hour lines softer than the line between the days.
                    var hours = Path()
                    for h in 0..<24 {
                        hours.move(to: CGPoint(x: 0, y: CGFloat(h) * HOUR + 0.5))
                        hours.addLine(to: CGPoint(x: size.width, y: CGFloat(h) * HOUR + 0.5))
                    }
                    ctx.stroke(hours, with: .color(Look.line.opacity(0.55)), lineWidth: 1)
                    var edge = Path()
                    edge.move(to: CGPoint(x: 0.5, y: 0))
                    edge.addLine(to: CGPoint(x: 0.5, y: size.height))
                    ctx.stroke(edge, with: .color(Look.line), lineWidth: 1)
                }
                .frame(width: w)
                .allowsHitTesting(false)
                if let a = open, !col.timed.array.isEmpty { sheet(a, w: w) }
                // The events (and timed tasks) as one layer, so while another day is spread out
                // they step back together, a stacked event never showing through the one on top.
                ZStack(alignment: .topLeading) {
                    ForEach(col.timed.array, id: \.keyId) { b in
                        let r = blockRect(b, w: w)
                        let lay = blockRect(b, w: w, rest: true).rect.size
                        let deep = b.depth.int > 0
                        // 0 stacked … 1 spread out: on the sheet, side by side, a calendar-coloured edge instead of a lift.
                        let lift = max(0, open ?? 0)
                        let rest = deep ? 0.28 : 0.0
                        let card = RoundedRectangle(cornerRadius: 7, style: .continuous)
                        Button { model.open(b.key.string) } label: { EventBlock(b: b, height: lay.height, width: lay.width) }
                            .buttonStyle(PressStyle())
                            // Opaque, so an event on top hides the one under it (on the sheet: the sheet's colour under it).
                            .background { card.fill(Look.bg).overlay(card.fill(Look.elevated.opacity(sheetLift * lift))) }
                            .overlay { if deep { card.strokeBorder(Look.bg, lineWidth: 1).opacity(1 - lift) } }
                            .overlay { card.strokeBorder(Palette.color(b.color.string).opacity(0.3 * lift), lineWidth: 1) }
                            .shadow(color: .black.opacity(rest + (0.12 - rest) * lift), radius: 2, y: 1)
                            .frame(width: r.rect.width, height: r.rect.height)
                            .offset(x: r.rect.minX, y: r.rect.minY)
                            // Sideways on an event: its whole day spreads out (or back).
                            .highPriorityGesture(
                                DragGesture(minimumDistance: 6)
                                    .onChanged { v in
                                        // Clearly sideways, in a day that can spread (or to fold one): else it stays a click.
                                        guard dragFrom != nil || (abs(v.translation.width) >= 10 && abs(v.translation.width) > abs(v.translation.height)
                                            && (model.spreadable.contains(col.date.string) || model.shownSpread != nil)) else { return }
                                        if dragFrom == nil { (dragGroup, dragFrom) = model.spreadGroup(Spread(date: col.date.string)) }
                                        if let g = dragGroup { model.spreadDrag(g, from: dragFrom ?? 0, dx: v.translation.width) }
                                    }
                                    .onEnded { v in
                                        // A press that drifted a little, not sideways: still a click.
                                        guard let from = dragFrom else {
                                            if abs(v.translation.width) < 12, abs(v.translation.height) < 12 { model.open(b.key.string) }
                                            return
                                        }
                                        dragFrom = nil; dragGroup = nil
                                        model.spreadEnd(startedOpen: from > 0.5, speed: v.velocity.width * (v.translation.width < 0 ? -1 : 1))
                                    }
                            )
                            // While another day is spread out, a click here (maybe under its sheet) only folds it.
                            .allowsHitTesting(model.shownSpread == nil || spreadHere)
                    }
                    ForEach(col.tasksTimed.array, id: \.titleId) { t in
                        TaskMark(title: t.title.string) { model.open(t.key.string) }.frame(width: max(8, w - 4), alignment: .leading)
                            .offset(x: 2, y: CGFloat(t.minute.double) / 60 * HOUR).allowsHitTesting(false)
                            // On a spread day they would cross the lanes: they wait until it folds.
                            .opacity(1 - max(0, open ?? 0))
                    }
                }
                .compositingGroup()
                .opacity(1 - 0.75 * model.recede(col.date.string))
                if let d = drag {
                    let top = CGFloat(d.from) / 60 * HOUR, height = CGFloat(d.to - d.from) / 60 * HOUR
                    Text("\(friendlyTime(time: hhmm(d.from), hour12: model.settings.hour12)) – \(friendlyTime(time: hhmm(min(d.to, 1439)), hour12: model.settings.hour12))")
                        .font(.system(size: 12)).monospacedDigit().foregroundStyle(Palette.mix("blue", toward: Palette.text, 0.45))
                        .padding(.horizontal, 8).padding(.vertical, 3)
                        .frame(width: w - 4, height: height, alignment: .topLeading)
                        .background(Palette.mix("blue", toward: Palette.bg, 0.76), in: RoundedRectangle(cornerRadius: 7, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 7, style: .continuous).strokeBorder(Look.accent, style: StrokeStyle(lineWidth: 1, dash: [4, 3])))
                        .opacity(0.85)
                        .offset(x: 2, y: top).allowsHitTesting(false)
                }
                if col.today.bool {
                    let y = CGFloat(nowMinute) / 60 * HOUR
                    let a = open ?? 0
                    // While spread out: from the sheet's time column to its right edge (at 0 exactly the day).
                    let box = open != nil && !col.timed.array.isEmpty
                        ? col.timed.array.map { blockRect($0, w: w).rect }.reduce(CGRect.null) { $0.union($1) } : .null
                    ZStack(alignment: .leading) {
                        Rectangle().fill(Palette.color("red")).frame(height: 2)
                        Circle().fill(Palette.color("red")).frame(width: 10, height: 10).offset(x: -5)
                    }
                    .frame(width: box.isNull ? w : box.width + 4 + 12 * a)
                    .offset(x: box.isNull ? 0 : box.minX - 2 - 6 * a, y: y - 1).allowsHitTesting(false)
                }
            }
        }
        .frame(height: HOUR * 24)
        // A two-finger swipe anywhere in the day spreads it out.
        .onContinuousHover { phase in
            switch phase {
            case .active: model.hoveredDay = Spread(date: col.date.string) // wheel() checks it can spread
            case .ended: if model.hoveredDay?.date == col.date.string { model.hoveredDay = nil }
            }
        }
    }

    /// The raised sheet under a spread-out day's events (`a`: how far): a column from the
    /// top of the day to its end, around the events side to side, with a time column down
    /// its left edge and every other hour striped, so each event lines up with its time.
    private func sheet(_ a: CGFloat, w: CGFloat) -> some View {
        let box = col.timed.array.map { blockRect($0, w: w).rect }.reduce(CGRect.null) { $0.union($1) }
        let p = 8 * a
        let x0 = box.minX - p - rulerW * a, x1 = box.maxX + p
        let rw = rulerW
        let hour12 = model.settings.hour12
        return Canvas { ctx, size in
            for h in 0..<24 {
                let hy = CGFloat(h) * HOUR
                if h % 2 == 0 { ctx.fill(Path(CGRect(x: 0, y: hy, width: size.width, height: HOUR)), with: .color(Look.text.opacity(0.02))) }
                var line = Path()
                line.move(to: CGPoint(x: rw, y: hy + 0.5)); line.addLine(to: CGPoint(x: size.width, y: hy + 0.5))
                ctx.stroke(line, with: .color(Look.line.opacity(0.55)), lineWidth: 1)
                if h > 0 {
                    ctx.draw(Text(hourLabel(hour: Int64(h), hour12: hour12)).font(.system(size: 11, weight: .medium)).monospacedDigit().foregroundColor(Look.text2),
                             at: CGPoint(x: rw - 8, y: hy), anchor: .trailing)
                }
            }
        }
        // The times come in once the events are on their way out.
        .opacity(min(1, max(0, (a - 0.25) / 0.5)))
        .frame(width: max(0, x1 - x0), height: HOUR * 24)
        // A raised column, a little lighter than the page, with hairline sides and a soft shadow.
        .background { Rectangle().fill(Look.bg).overlay(Rectangle().fill(Look.elevated.opacity(sheetLift))) }
        .overlay {
            HStack(spacing: 0) {
                Rectangle().fill(Look.lineStrong).frame(width: 0.5)
                Spacer(minLength: 0)
                Rectangle().fill(Look.lineStrong).frame(width: 0.5)
            }
        }
        .shadow(color: .black.opacity(0.22), radius: 14)
        .opacity(a)
        .offset(x: x0)
        .allowsHitTesting(false)
    }
}

/// How strongly an event is tinted with its calendar's colour, by kind: a
/// meeting to join a little deeper, a repeating one a little lighter.
func eventTint(_ e: J) -> Double { tint(TintKind(e)).fill }
/// Past events fade a little, declined ones more.
func eventFade(_ e: J) -> Double { tint(TintKind(e)).fade }

/// `.event`: tinted, a bar of the calendar's colour on the left; an invitation
/// invitation is striped (and outlined until you answer), "no" is faded and struck through.
/// Repeating events are lighter, meetings to join deeper with a camera, past ones faded.
/// `width` and `height` are the size its text is laid out at (where the block is heading);
/// the block itself fills whatever frame it's given, so while it grows or shrinks the text
/// stays put, cut off at the edge, instead of re-wrapping at every step.
struct EventBlock: View {
    let b: J
    let height: CGFloat
    let width: CGFloat

    var body: some View {
        let c = b.color.string
        let answer = b.answer.string
        // A thin block shows one line of its title, cut short, never a letter a line.
        let short = height < 38 || width < 64
        let place = height >= 76 ? b.place.string : ""
        let room = max(1, Int((height - 5 - (place.isEmpty ? 0 : 14)) / 14))
        VStack(alignment: .leading, spacing: 1) {
            if short {
                HStack(spacing: 4) {
                    (Text(b.title.string).font(.system(size: 12, weight: .semibold)) + Text("  \(b.startTime.string)").font(.system(size: 11, weight: .medium)))
                        .strikethrough(answer == "no").lineLimit(1)
                    // The kind's mark stays on a one-line block too, where there's room.
                    if width >= 90 {
                        if b.join.bool { Ico("video", size: 11, stroke: 2).opacity(0.85) }
                        if b.repeats.bool { Ico("repeat", size: 10, stroke: 2).opacity(0.85) }
                    }
                }
            } else {
                Text(b.title.string).font(.system(size: 12, weight: .semibold)).strikethrough(answer == "no").lineLimit(max(1, room - 1))
                HStack(spacing: 4) {
                    Text(b.time.string).font(.system(size: 11)).monospacedDigit()
                    if b.join.bool { Ico("video", size: 12, stroke: 2) }
                    if b.repeats.bool { Ico("repeat", size: 10, stroke: 2) }
                }
                .opacity(0.85).lineLimit(1)
                if !place.isEmpty { Text(place).font(.system(size: 11)).opacity(0.85).lineLimit(1) }
            }
        }
        .foregroundStyle(Palette.mix(c, toward: Palette.text, 0.45))
        .padding(.leading, 11).padding(.trailing, 6).padding(.vertical, short ? 2 : 3)
        .frame(width: width, height: height, alignment: short ? .leading : .topLeading)
        // The block takes exactly the frame it's given (minimum 0: never the text's size), and cuts the text off at its edge.
        .frame(minWidth: 0, maxWidth: .infinity, minHeight: 0, maxHeight: .infinity, alignment: .topLeading)
        .background { BlockFill(color: c, answer: answer, tint: eventTint(b)) }
        .overlay(alignment: .leading) { Rectangle().fill(Palette.color(c).opacity(b.repeats.bool ? 0.55 : 1)).frame(width: 3) }
        .clipShape(RoundedRectangle(cornerRadius: 7, style: .continuous))
        .overlay {
            if answer == "invited" { RoundedRectangle(cornerRadius: 7, style: .continuous).strokeBorder(Palette.color(c).opacity(0.7)) }
        }
        .opacity(eventFade(b))
        .contentShape(Rectangle())
    }
}

/// What is behind an event or an all-day piece, by your answer.
struct BlockFill: View {
    let color: String
    let answer: String
    var tint = 0.24
    var body: some View {
        switch answer {
        case "invited", "maybe":
            let light = Palette.mix(color, toward: Palette.bg, 0.88), dark = Palette.mix(color, toward: Palette.bg, 0.74)
            Canvas { ctx, size in
                ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(light))
                var p = Path()
                var x = -size.height
                while x < size.width + size.height {
                    p.move(to: CGPoint(x: x, y: size.height))
                    p.addLine(to: CGPoint(x: x + size.height, y: 0))
                    x += 17
                }
                ctx.stroke(p, with: .color(dark), lineWidth: 6)
            }
        default:
            Palette.mix(color, toward: Palette.bg, 1 - tint)
        }
    }
}

/// `.pill`: an all-day event; a piece that goes on from the day before or into the next has square ends there.
struct AllDayPill: View {
    @Bindable var model: CalendarModel
    let p: J

    var body: some View {
        let c = p.color.string
        let answer = p.answer.string
        let left: CGFloat = p.continues.bool ? 0 : 6, right: CGFloat = p.goesOn.bool ? 0 : 6
        let shape = UnevenRoundedRectangle(topLeadingRadius: left, bottomLeadingRadius: left, bottomTrailingRadius: right, topTrailingRadius: right, style: .continuous)
        Button { model.open(p.key.string) } label: {
            HStack(spacing: 4) {
                if p.repeats.bool { Ico("repeat", size: 11, stroke: 2.2) }
                Text(p.title.string).strikethrough(answer == "no").lineLimit(1)
            }
            .font(.system(size: 12, weight: .semibold))
            .foregroundStyle(Palette.mix(c, toward: Palette.text, 0.3))
            .padding(.horizontal, 8).padding(.vertical, 3)
            .frame(maxWidth: .infinity, minHeight: 21, alignment: .leading)
            .background {
                if answer == "invited" || answer == "maybe" { BlockFill(color: c, answer: answer) } else { Palette.color(c).opacity(eventTint(p) - 0.02) }
            }
            .clipShape(shape)
            .overlay { if answer == "invited" { shape.stroke(Palette.color(c).opacity(0.7), lineWidth: 1) } }
            .opacity(eventFade(p))
            .padding(.leading, p.continues.bool ? -3 : 0).padding(.trailing, p.goesOn.bool ? -3 : 0)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .uuobHint(p.title.string)
    }
}

/// A task with a date, from Tasks (`.task-mark`): a hollow tick and its title on grey.
struct TaskMark: View {
    let title: String
    let open: () -> Void
    var body: some View {
        Button(action: open) { mark }.buttonStyle(.plain).uuobHint(title)
    }
    private var mark: some View {
        HStack(spacing: 6) {
            Circle().strokeBorder(Look.text3, lineWidth: 1.5).frame(width: 10, height: 10)
            Text(title).lineLimit(1)
        }
        .font(.system(size: 12)).foregroundStyle(Look.text2)
        .padding(.horizontal, 6).padding(.vertical, 2)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Look.surface2, in: RoundedRectangle(cornerRadius: 6, style: .continuous))
    }
}

// MARK: - Month

struct MonthView: View {
    @Bindable var model: CalendarModel
    let s: J

    var body: some View {
        let cells = s.cells.array
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                ForEach(Array(s.monthHeads.array.enumerated()), id: \.offset) { _, h in
                    // "MON", or "M" when the cells are narrow.
                    ViewThatFits(in: .horizontal) {
                        Text(h.string.uppercased()).lineLimit(1).fixedSize()
                        Text(String(h.string.prefix(1)).uppercased()).lineLimit(1).fixedSize()
                    }
                    .font(.system(size: 12, weight: .semibold)).tracking(0.4).foregroundStyle(Look.text2)
                        .frame(maxWidth: .infinity, alignment: .trailing).padding(.horizontal, 10).padding(.bottom, 8)
                }
            }
            ForEach(0..<max(1, cells.count / 7), id: \.self) { r in
                HStack(spacing: 0) {
                    ForEach(0..<7, id: \.self) { i in
                        if r * 7 + i < cells.count { MonthCell(model: model, c: cells[r * 7 + i], first: i == 0) }
                    }
                }
                .frame(maxHeight: .infinity)
            }
        }
        .padding(.bottom, 20)
    }
}

struct MonthCell: View {
    @Bindable var model: CalendarModel
    let c: J
    let first: Bool
    @State private var hover = false

    var body: some View {
        let today = c.today.bool
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Spacer()
                Button { model.day(c.date.string) } label: {
                    Text("\(c.day.int)").font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(today ? .white : c.other.bool ? Look.text3 : Look.text)
                        .frame(width: 26, height: 26).background(today ? Palette.color("red") : .clear, in: Circle())
                }
                .buttonStyle(.plain)
            }
            ForEach(c.items.array, id: \.keyId) { it in MonthItem(model: model, it: it) }
            if c.more.int > 0 { Text("+\(c.more.int) more").lineLimit(1).font(.system(size: 11)).foregroundStyle(Look.text2).padding(.horizontal, 6) }
            ForEach(c.tasks.array, id: \.titleId) { t in TaskMark(title: t.title.string) { model.open(t.key.string) } }
            Spacer(minLength: 0)
        }
        .padding(4)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(hover ? Look.hover : .clear)
        .overlay(alignment: .top) { Rectangle().fill(Look.line).frame(height: 1) }
        .overlay(alignment: .leading) { if !first { Rectangle().fill(Look.line).frame(width: 1) } }
        .clipped()
        .contentShape(Rectangle())
        .onTapGesture { model.newEventOn(c.date.string) }
        .onHover { hover = $0 }
    }
}

/// `.mev`: a dot, the time and the title; an all-day one tinted.
struct MonthItem: View {
    @Bindable var model: CalendarModel
    let it: J
    var body: some View {
        let c = it.color.string
        let solid = it.solid.bool
        let answer = it.answer.string
        Button { model.open(it.key.string) } label: {
            HStack(spacing: 6) {
                if !solid {
                    Circle().fill(answer == "invited" ? .clear : Palette.color(c).opacity(it.repeats.bool ? 0.55 : 1)).frame(width: 7, height: 7)
                        .overlay { if answer == "invited" { Circle().strokeBorder(Palette.color(c), lineWidth: 1.5) } }
                }
                (it.time.string.isEmpty ? Text("") : Text("\(it.time.string) ").foregroundStyle(Look.text2).fontWeight(.medium))
                    + Text(it.title.string).strikethrough(answer == "no")
            }
            .font(.system(size: 12, weight: .medium)).lineLimit(1)
            .foregroundStyle(solid ? Palette.mix(c, toward: Palette.text, 0.3) : Look.text)
            .padding(.horizontal, 6).padding(.vertical, 2)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(solid ? Palette.color(c).opacity(eventTint(it) - 0.02) : .clear, in: RoundedRectangle(cornerRadius: 6, style: .continuous))
            .opacity(eventFade(it))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// The year as small squares, a day each (GitHub's activity graph): weeks run
/// across, weekdays down, each as deep in the accent colour as the day is booked
/// (its timed events, overlaps counted once, from the core). A narrow window
/// shows the months one under another instead.
struct YearView: View {
    @Bindable var model: CalendarModel
    let s: J

    var body: some View {
        let y = s.year
        let weeks = y.weeks.array.map { $0.array }
        GeometryReader { geo in
            VStack(alignment: .leading, spacing: 14) {
                if geo.size.width >= 600 {
                    wide(weeks, width: geo.size.width)
                    Spacer(minLength: 0)
                } else {
                    ScrollView { months(weeks) }.scrollIndicators(.never)
                }
                legend(y)
            }
            .padding(.top, 16).padding(.bottom, 16)
        }
    }

    /// 53 weeks by 7 days, months along the top, Mon, Wed and Fri at the side.
    private func wide(_ weeks: [[J]], width: CGFloat) -> some View {
        let label: CGFloat = 32, gap: CGFloat = 3
        let n = CGFloat(max(weeks.count, 1))
        let cell = max(6, min(22, (width - label - gap * n) / n))
        let starts = s.year.months.array.map { ($0.week.int, $0.name.string) }
        return VStack(alignment: .leading, spacing: 6) {
            ZStack(alignment: .topLeading) {
                ForEach(starts, id: \.0) { start in
                    Text(start.1).font(.system(size: 12)).foregroundStyle(Look.text2).fixedSize()
                        .offset(x: label + CGFloat(start.0) * (cell + gap))
                }
            }
            .frame(maxWidth: .infinity, minHeight: 16, alignment: .topLeading)
            HStack(alignment: .top, spacing: gap) {
                VStack(alignment: .leading, spacing: gap) {
                    ForEach(Array(s.monthHeads.array.enumerated()), id: \.offset) { _, h in
                        let d = String(h.string.prefix(3))
                        Text(["Mon", "Wed", "Fri"].contains(d) ? d : "").font(.system(size: 11)).foregroundStyle(Look.text3)
                            .frame(width: label - gap, height: cell, alignment: .leading)
                    }
                }
                ForEach(Array(weeks.enumerated()), id: \.offset) { _, week in
                    VStack(spacing: gap) {
                        ForEach(Array(week.enumerated()), id: \.offset) { _, c in YearCell(model: model, c: c).frame(width: cell, height: cell) }
                    }
                }
            }
        }
    }

    /// The twelve months as small grids, as many to a row as fit.
    private func months(_ weeks: [[J]]) -> some View {
        let days = weeks.flatMap { $0 }.enumerated().filter { !$0.element.other.bool }
        let byMonth = Dictionary(grouping: days) { Int($0.element.date.string.dropFirst(5).prefix(2)) ?? 1 }
        let names = DateFormatter().monthSymbols ?? []
        return LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 16, alignment: .top)], alignment: .leading, spacing: 16) {
            ForEach(byMonth.keys.sorted(), id: \.self) { m in
                let ds = byMonth[m] ?? []
                // Blanks before the 1st, so each weekday keeps its column.
                let cells: [J?] = Array(repeating: nil, count: (ds.first?.offset ?? 0) % 7) + ds.map { Optional($0.element) }
                VStack(alignment: .leading, spacing: 6) {
                    Text(names.indices.contains(m - 1) ? names[m - 1] : "").font(.system(size: 12, weight: .semibold)).foregroundStyle(Look.text2)
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 2), count: 7), spacing: 2) {
                        ForEach(Array(cells.enumerated()), id: \.offset) { _, c in
                            if let c { YearCell(model: model, c: c).aspectRatio(1, contentMode: .fit) } else { Color.clear.aspectRatio(1, contentMode: .fit) }
                        }
                    }
                }
            }
        }
    }

    /// The year's planned hours, and what the shades mean.
    private func legend(_ y: J) -> some View {
        HStack(spacing: 4) {
            Text("\(y.hours.int) h planned").font(.system(size: 12)).foregroundStyle(Look.text2)
            Spacer()
            Text("Less").font(.system(size: 12)).foregroundStyle(Look.text3).padding(.trailing, 2)
            ForEach(0..<5, id: \.self) { RoundedRectangle(cornerRadius: 3, style: .continuous).fill(yearFill($0)).frame(width: 12, height: 12) }
            Text("More").font(.system(size: 12)).foregroundStyle(Look.text3).padding(.leading, 2)
        }
    }
}

/// A shade of the accent for a day booked at `level` (0 nothing … 4 five hours or more).
func yearFill(_ level: Int) -> Color {
    level <= 0 ? Look.surface2 : Look.accent.opacity([0.28, 0.5, 0.75, 1][min(level, 4) - 1])
}

/// One day of the year view: its shade, a ring today, a dot for all-day
/// events (which add no hours); its hint on hover, its day on a click.
struct YearCell: View {
    @Bindable var model: CalendarModel
    let c: J

    var body: some View {
        let other = c.other.bool
        let level = c.level.int
        let shape = RoundedRectangle(cornerRadius: 3, style: .continuous)
        shape.fill(other ? Color.clear : yearFill(level))
            .overlay { if c.today.bool { shape.strokeBorder(Palette.color("red"), lineWidth: 1.5) } }
            .overlay { if !other && c.allDay.bool { Circle().fill(level >= 3 ? Color.white.opacity(0.85) : Look.accent).scaleEffect(0.36) } }
            .contentShape(shape)
            .onTapGesture { if !other { model.day(c.date.string) } }
            .uuobHint(other ? "" : c.hint.string)
    }
}
