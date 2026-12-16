//! The rules Calendar.svelte held beside the library, now in the core.

use calendar_core::app::*;
use calendar_core::upcoming::Own;
use calendar_core::zones::with_device_zone;
use serde_json::{Value as Json, json};

fn state() -> Json {
    json!({
        "containers": [
            { "id": "calendar", "name": "Calendar", "main": true, "canWrite": true },
            { "id": "calendar.work", "name": "Work", "main": false, "canWrite": true },
            { "id": "calendar.hol", "name": "Holidays", "main": false, "canWrite": true },
            { "id": "calendar.club", "name": "Club", "main": false, "canWrite": false, "from": { "name": "Ben" } },
        ],
        "infos": [
            { "id": "info", "container": "calendar.work", "color": "green", "created": 5 },
            { "id": "info", "container": "calendar.hol", "color": "red", "created": 2, "subscribed": true },
        ],
        "first": { "name": "Personal", "color": "purple" },
        "prefs": [ { "id": "me", "emails": ["ana@x.test"] }, { "id": "alerts", "before": 30 } ],
        "answers": [ { "id": "inv", "answer": "no" } ],
        "alerts": [ { "id": "w1", "before": false }, { "id": "w1.20261123", "before": 5 }, { "id": "e2", "before": 60 } ],
        "events": [
            { "id": "e1", "container": "calendar", "title": "A", "all_day": false, "date": "2026-11-19", "start": "09:00", "end": "10:00" },
            { "id": "e2", "container": "calendar.work", "title": "B", "all_day": false, "date": "2026-11-19", "start": "09:30", "end": "11:00" },
            { "id": "e3", "container": "calendar.work", "title": "C", "all_day": false, "date": "2026-11-19", "start": "10:00", "end": "10:30" },
            { "id": "e4", "container": "calendar.work", "title": "D", "all_day": false, "date": "2026-11-19", "start": "13:00", "end": "14:00" },
            { "id": "w1", "container": "calendar", "title": "Weekly", "all_day": false, "date": "2026-11-02", "start": "08:00", "end": "08:15", "rrule": "FREQ=WEEKLY;BYDAY=MO" },
            { "id": "w1.20261123", "container": "calendar", "title": "Weekly moved", "all_day": false, "date": "2026-11-23", "start": "09:00", "end": "09:15", "recurrence_of": "w1", "recurrence_date": "2026-11-23" },
            { "id": "inv", "container": "calendar.work", "title": "Invite", "all_day": false, "date": "2026-11-20", "start": "15:00", "end": "16:00",
              "attendees": [ { "email": "ana@x.test", "answer": null }, { "email": "ben@x.test", "answer": "yes" } ], "organizer": { "email": "ben@x.test" } },
            { "id": "trip", "container": "calendar.hol", "title": "Trip", "all_day": true, "date": "2026-11-18", "end_date": "2026-11-20" },
        ],
        "view": "1w", "cursor": "2026-11-19", "narrow": false, "sunday_first": false, "hour12": false,
        "now": 1795089600000i64,
    })
}

#[test]
fn calendars_first_one_first_then_oldest() {
    let s = state();
    let cals = calendars(s["containers"].as_array().unwrap(), s["infos"].as_array().unwrap(), &s["first"]);
    let names: Vec<&str> = cals.iter().map(|c| c["name"].as_str().unwrap()).collect();
    assert_eq!(names, ["Personal", "Club", "Holidays", "Work"]); // created 0, 1 (unknown), 2, 5
    assert_eq!(cals[0]["color"], json!("purple"));
    assert_eq!(cals[1]["note"], json!("From Ben · view only"));
    assert_eq!(cals[2]["canEdit"], json!(false)); // subscribed: changes only at the link
}

#[test]
fn the_week_lays_out_overlaps_side_by_side() {
    with_device_zone("Europe/Prague", || {
        let sc = screen(&state());
        assert_eq!(sc["days"][0], json!("2026-11-16"));
        assert_eq!(sc["title"], json!({ "month": "November", "year": 2026, "date": "19.11" }));
        assert_eq!(sc["views"], json!([{ "id": "1w", "name": "Week" }, { "id": "month", "name": "Month" }]));
        let thu = &sc["columns"][3];
        assert_eq!(thu["today"], json!(true));
        let lanes: Vec<(String, i64, i64)> = thu["timed"].as_array().unwrap().iter().map(|b| (b["title"].as_str().unwrap().into(), b["lane"].as_i64().unwrap(), b["lanes"].as_i64().unwrap())).collect();
        assert_eq!(lanes, [("A".into(), 0, 2), ("B".into(), 1, 2), ("C".into(), 0, 2), ("D".into(), 0, 1)]);
        // Stacked: B starts while A is on, C while B is (so it lies above B); D is a group of its own.
        let stack: Vec<(i64, i64, i64)> = thu["timed"].as_array().unwrap().iter().map(|b| (b["depth"].as_i64().unwrap(), tenths(b["shift"].as_f64().unwrap()), b["cluster"].as_i64().unwrap())).collect();
        assert_eq!(stack, [(0, 0, 0), (1, 0, 0), (2, 0, 0), (0, 0, 1)]);
        assert_eq!(thu["timed"][1]["time"], json!("9:30–11:00"));
        assert_eq!(thu["allDay"][0]["title"], json!("")); // Trip goes on from Wednesday
        assert_eq!(sc["columns"][2]["allDay"][0]["title"], json!("Trip"));
        assert_eq!(sc["columns"][4]["timed"][0]["answer"], json!("no")); // declined here
    });
}

/// A shift in tenths of a point, to compare.
fn tenths(x: f64) -> i64 { (x * 10.0).round() as i64 }

#[test]
fn events_starting_close_together_stack_and_step_down() {
    let ev = |t: &str, st: &str, en: &str| json!({ "title": t, "all_day": false, "start": st, "end": en });
    // B starts 10 minutes after A: moved down just past A's title (A's top 469, B's 477.67, a title 17);
    // C, 5 minutes long, counts as 15 and so still lies under D, which starts 10 minutes after it.
    let placed = layout(&[ev("A", "09:00", "10:00"), ev("B", "09:10", "09:50"), ev("C", "12:00", "12:05"), ev("D", "12:10", "13:00")]);
    let got: Vec<(&str, i64, i64, i64, i64, i64)> =
        placed.iter().map(|p| (p.event["title"].as_str().unwrap(), p.depth, tenths(p.shift), p.cluster, p.lane, p.lanes)).collect();
    assert_eq!(got, [("A", 0, 0, 0, 0, 2), ("B", 1, 83, 0, 1, 2), ("C", 0, 0, 1, 0, 2), ("D", 1, 83, 1, 1, 2)]);
}

#[test]
fn titles_stay_readable_where_a_sheet_is_long_enough() {
    let ev = |t: &str, st: &str, en: &str| json!({ "title": t, "all_day": false, "start": st, "end": en });
    let got = |list: &[Json]| -> Vec<(i64, i64)> { layout(list).iter().map(|p| (p.depth, tenths(p.shift))).collect() };
    // A has ended when C starts, but B (moved down under A's title) is on: C lies above B, just past B's title.
    assert_eq!(got(&[ev("A", "09:00", "09:20"), ev("B", "09:10", "11:00"), ev("C", "09:30", "10:30")]), [(0, 0), (1, 83), (2, 80)]);
    // Three starting 10 minutes apart: each below the title before it, as far as it can
    // (C, 40 minutes, has room for 10.67 of the 16.67 it would take).
    assert_eq!(got(&[ev("A", "09:00", "10:00"), ev("B", "09:10", "10:00"), ev("C", "09:20", "10:00")]), [(0, 0), (1, 83), (2, 107)]);
    // 40 minutes after B, C starts below B's title and stays where it is.
    assert_eq!(got(&[ev("A", "09:00", "09:20"), ev("B", "09:10", "11:00"), ev("C", "09:40", "10:30")]), [(0, 0), (1, 83), (2, 0)]);
    // B is too short to move down (20 minutes: it would show past its end), so it covers part of
    // A's title; C, starting as B ends, lies beside it, at B's level, not over it.
    assert_eq!(got(&[ev("A", "09:00", "11:00"), ev("B", "09:10", "09:30"), ev("C", "09:30", "10:30")]), [(0, 0), (1, 0), (1, 0)]);
    // A chain of five, 10 minutes apart: the last has room for only part of the move.
    let five: Vec<Json> = (0..5).map(|i| ev(&format!("{i}"), &format!("09:{i}0"), "10:30")).collect();
    assert_eq!(got(&five), [(0, 0), (1, 83), (2, 167), (3, 250), (4, 193)]);
}

#[test]
fn back_to_back_events_do_not_stack() {
    let ev = |st: i64, len: i64| json!({ "title": "x", "all_day": false,
        "start": format!("{:02}:{:02}", st / 60, st % 60), "end": format!("{:02}:{:02}", (st + len) / 60, (st + len) % 60) });
    for len in [15, 20, 25, 30, 45] {
        let run: Vec<Json> = (0..8).map(|i| ev(540 + i * len, len)).collect();
        // Each is its own group, so spreading a day never fans out a run of meetings.
        assert!(layout(&run).iter().enumerate().all(|(i, p)| p.depth == 0 && p.shift == 0.0 && p.cluster == i as i64 && p.lanes == 1), "{len} minutes");
    }
}

#[test]
fn a_long_and_a_short_event_starting_together_both_show_their_titles() {
    let ev = |t: &str, st: &str, en: &str| json!({ "title": t, "all_day": false, "start": st, "end": en });
    for list in [vec![ev("Long", "09:00", "17:00"), ev("Short", "09:00", "09:30")], vec![ev("Short", "09:00", "09:30"), ev("Long", "09:00", "17:00")]] {
        let got: Vec<(String, i64, f64)> = layout(&list).iter().map(|p| (p.event["title"].as_str().unwrap().to_string(), p.depth, (p.shift * 10.0).round())).collect();
        assert_eq!(got, vec![("Short".to_string(), 0, 0.0), ("Long".to_string(), 1, 170.0)]);
    }
}

/// Where a block is drawn (the shared stacked geometry, 52 an hour, kept inside the day): its top and bottom.
fn drawn(p: &Placed) -> (f64, f64) {
    let px = |k: &str| { let t = p.event[k].as_str().unwrap(); (t[..2].parse::<f64>().unwrap() * 60.0 + t[3..].parse::<f64>().unwrap()) * 52.0 / 60.0 };
    let (top, full) = (px("start") + 1.0, px("end") - px("start") - 2.0);
    let height = (full - p.shift).max(22.0);
    let y = (top + p.shift).min(52.0 * 24.0 - height);
    (y, y + height)
}

#[test]
fn sheets_move_only_within_their_own_time_and_clear_titles_when_they_can() {
    // Every day of three events from 9:00 (and from 23:00, up to midnight), and a coarser one of four:
    // - one that overlaps nothing earlier (counted as at least 15 minutes) stays flat, where it is;
    // - none moves down further than its own length allows (it never shows past its end for that);
    // - one that could move far enough lies above each earlier one it overlaps, clear of its title.
    let mins = |t: &str| t[..2].parse::<i64>().unwrap() * 60 + t[3..].parse::<i64>().unwrap();
    let ev = |i: usize, st: i64, len: i64| { let en = (st + len).min(1440);
        json!({ "title": format!("{i}"), "all_day": false, "start": format!("{:02}:{:02}", st / 60, st % 60), "end": format!("{:02}:{:02}", en / 60, en % 60) }) };
    let check = |events: Vec<Json>| {
        let placed = layout(&events);
        for (j, b) in placed.iter().enumerate() {
            let (st, en) = (mins(b.event["start"].as_str().unwrap()), mins(b.event["end"].as_str().unwrap()));
            let room = ((en - st) as f64 * 52.0 / 60.0 - 2.0 - 22.0).max(0.0);
            assert!(b.shift <= room + 1e-6, "{} moves past its end in {:?}", b.event, events);
            let earlier: Vec<&Placed> = placed[..j].iter().filter(|a| {
                let (s, e) = (mins(a.event["start"].as_str().unwrap()), mins(a.event["end"].as_str().unwrap()));
                e.max(s + 15) > st
            }).collect();
            if earlier.is_empty() {
                assert!(b.depth == 0 && b.shift == 0.0, "{} stacks on nothing in {:?}", b.event, events);
            } else if b.shift < room - 1e-6 {
                for a in earlier {
                    assert!(b.depth > a.depth && drawn(b).0 >= drawn(a).0 + 17.0 - 1e-6, "{} lands on {} in {:?}", b.event, a.event, events);
                }
            }
        }
    };
    let lens = [10, 15, 20, 25, 30, 50, 90];
    for from in [540, 1380] {
        let one: Vec<(i64, i64)> = (from..=from + 50).step_by(10).flat_map(|s| lens.iter().map(move |l| (s, *l))).collect();
        for x in &one { for y in &one { for z in &one {
            check(vec![ev(0, x.0, x.1), ev(1, y.0, y.1), ev(2, z.0, z.1)]);
        } } }
    }
    let coarse: Vec<(i64, i64)> = (540..=600).step_by(20).flat_map(|s| [10, 30, 90].map(move |l| (s, l))).collect();
    for w in &coarse { for x in &coarse { for y in &coarse { for z in &coarse {
        check(vec![ev(0, w.0, w.1), ev(1, x.0, x.1), ev(2, y.0, y.1), ev(3, z.0, z.1)]);
    } } } }
}

#[test]
fn the_month_shows_three_and_a_count() {
    with_device_zone("UTC", || {
        let mut st = state();
        st["view"] = json!("month");
        for i in 0..4 {
            st["events"].as_array_mut().unwrap().push(json!({ "id": format!("m{i}"), "container": "calendar", "title": format!("M{i}"), "all_day": false, "date": "2026-11-25", "start": format!("1{i}:00"), "end": format!("1{i}:30") }));
        }
        let sc = screen(&st);
        assert_eq!(sc["cells"].as_array().unwrap().len(), 42);
        assert_eq!(sc["cells"][0]["date"], json!("2026-10-26"));
        let wed = sc["cells"].as_array().unwrap().iter().find(|c| c["date"] == json!("2026-11-25")).unwrap();
        assert_eq!(wed["items"].as_array().unwrap().len(), 3);
        assert_eq!(wed["more"], json!(1));
        assert_eq!(wed["items"][0]["time"], json!("10:00"));
        assert_eq!(sc["cells"][0]["other"], json!(true));
    });
}

#[test]
fn answers_and_own_alerts_are_keyed_as_before() {
    let st = state();
    let alerts = st["alerts"].as_array().unwrap().clone();
    let occ = json!({ "id": "w1", "series": { "id": "w1" } });
    assert_eq!(answer_key(&occ), "w1");
    assert_eq!(own_alert(&occ, &alerts), Own::None); // `before: false` is none
    let changed = json!({ "id": "w1.20261123", "recurrence_of": "w1" });
    assert_eq!(answer_key(&changed), "w1.20261123");
    assert_eq!(own_alert(&changed, &alerts), Own::Minutes(5)); // its own first
    let other = json!({ "id": "w1.20261130", "recurrence_of": "w1" });
    assert_eq!(own_alert(&other, &alerts), Own::None); // then the series'
    assert_eq!(alert_choice(&json!({ "id": "x" }), &alerts), "default");
}

#[test]
fn upcoming_leaves_out_declined_and_uses_your_alerts() {
    with_device_zone("Europe/Prague", || {
        let mut st = state();
        st["now"] = json!(1795075200000i64); // Thu 2026-11-19 08:00 UTC = 09:00 Prague
        let list = upcoming_list(&st);
        let ids: Vec<&str> = list.as_array().unwrap().iter().map(|x| x["id"].as_str().unwrap()).collect();
        assert!(!ids.iter().any(|i| i.ends_with("~inv")), "declined");
        let b = list.as_array().unwrap().iter().find(|x| x["id"] == json!("calendar.work~e2~2026-11-19")).unwrap();
        assert_eq!(b["alert"], json!(60));
        assert_eq!(b["color"], json!("green"));
        let c = list.as_array().unwrap().iter().find(|x| x["id"] == json!("calendar.work~e3~2026-11-19")).unwrap();
        assert_eq!(c["alert"], json!(30)); // the default from prefs
        let moved = list.as_array().unwrap().iter().find(|x| x["id"] == json!("calendar/w1.20261123".replace('/', "~"))).unwrap();
        assert_eq!(moved["alert"], json!(5));
    });
}

#[test]
fn views_from_settings_and_moving_on() {
    let p = prefs_of(&[json!({ "id": "views", "wide": { "three": true, "mid": "2d" } })]);
    assert_eq!(segments(&p["views"]["wide"], false), ["2d", "1w", "month"]);
    assert_eq!(segments(&p["views"]["narrow"], false), ["1d", "month"]);
    assert_eq!(prefs_of(&[])["before"], json!(10));
    assert_eq!(prefs_of(&[json!({ "id": "alerts", "before": null })])["before"], Json::Null);
    assert_eq!(move_cursor("month", "2026-01-31", 1, false), "2026-02-01");
    assert_eq!(move_cursor("4d", "2026-11-19", -1, false), "2026-11-15");
    assert_eq!(days_of("1w", "2026-11-19", true)[0], "2026-11-15");
    assert_eq!(name_from_url("https://calendar.google.com/calendar/ical/x%40gmail.com/public/basic.ics"), "calendar.google.com");
    assert_eq!(name_from_url("https://www.example.test/cal/Czech%20Holidays.ics?x=1"), "Czech Holidays");
    assert_eq!(export_name("Work: a/b"), "Work a b.ics");
}

#[test]
fn views_as_a_list() {
    use serde_json::json;
    let old = json!({ "three": false, "small": "1d", "mid": "2d", "big": "month" });
    let sw = with_list(&old, &["month".into(), "3d".into(), "1d".into(), "year".into(), "3d".into()]);
    assert_eq!(sw["list"], json!(["1d", "3d", "month", "year"]));
    // Older copies see the views they know.
    assert_eq!((sw["small"].as_str(), sw["big"].as_str(), sw["three"].as_bool()), (Some("1d"), Some("month"), Some(false)));
    assert_eq!(segments(&sw, true), ["1d", "3d", "month", "year"]);
    assert_eq!(segments(&sw, false), ["1d", "3d", "month"]);
    // An older copy changed the old fields since: those win.
    let mut edited = sw.clone();
    edited["small"] = json!("1w");
    assert_eq!(segments(&edited, true), ["1w", "month"]);
}

#[test]
fn planned_time_of_a_day() {
    use serde_json::json;
    let e = |a: &str, b: &str| json!({ "start": a, "end": b });
    assert_eq!(planned_minutes(&[e("09:00", "10:00"), e("09:30", "11:00"), e("13:00", "13:30")]), 150);
    assert_eq!(planned_minutes(&[e("22:00", "24:00")]), 120);
    assert_eq!(planned_minutes(&[json!({ "all_day": true, "start": "00:00", "end": "24:00" })]), 0);
    assert_eq!([0, 30, 60, 200, 400].map(plan_level), [0, 1, 2, 3, 4]);
    let days = year_days("2026-06-15", false);
    assert_eq!(days.len() % 7, 0);
    assert!(days.first().unwrap().as_str() <= "2026-01-01" && days.last().unwrap().as_str() >= "2026-12-31");
}

#[test]
fn a_narrow_window_shows_fewer_days() {
    use serde_json::json;
    let mut st = state();
    st["fit"] = json!(3);
    let sc = screen(&st);
    assert_eq!(sc["days"], json!(["2026-11-19", "2026-11-20", "2026-11-21"]));
    assert_eq!(sc["fitted"], json!(3));
    st["fit"] = json!(9);
    assert!(screen(&st)["fitted"].is_null());
}

#[test]
fn year_hint_reads_well() {
    use calendar_core::app::year_hint;
    assert_eq!(year_hint("2026-03-03", 270, 3), "Tue 3 Mar · 4 h 30 min · 3 events");
    assert_eq!(year_hint("2026-03-01", 0, 0), "Sun 1 Mar · Nothing planned");
    assert_eq!(year_hint("2026-03-02", 45, 1), "Mon 2 Mar · 45 min · 1 event");
    assert_eq!(year_hint("2026-03-04", 0, 1), "Wed 4 Mar · All-day only · 1 event");
}

#[test]
fn dates_in_numbers_follow_the_chosen_format() {
    assert_eq!(numeric_date("2026-11-05", "dmy"), "5.11");
    assert_eq!(numeric_date("2026-11-05", "mdy"), "11/5");
    assert_eq!(numeric_date("2026-03-05", "ymd"), "2026-03-05");
    assert_eq!(numeric_date("2026-11-25", "anything"), "25.11");
    with_device_zone("Europe/Prague", || {
        let mut st = state();
        st["prefs"].as_array_mut().unwrap().push(json!({ "id": "format", "date": "ymd" }));
        let sc = screen(&st);
        assert_eq!(sc["title"]["date"], json!("2026-11-19"));
        assert_eq!(sc["dateFormat"], json!("ymd"));
        let names: Vec<&str> = sc["dateFormats"].as_array().unwrap().iter().map(|f| f["name"].as_str().unwrap()).collect();
        assert_eq!(names, ["19.11", "11/19", "2026-11-19"]);
        // Something it doesn't know reads as the first.
        st["prefs"].as_array_mut().unwrap().pop();
        st["prefs"].as_array_mut().unwrap().push(json!({ "id": "format", "date": "nonsense" }));
        assert_eq!(screen(&st)["dateFormat"], json!("dmy"));
    });
}

#[test]
fn a_task_on_the_grid_opens_its_own_card() {
    with_device_zone("Europe/Prague", || {
        let mut s = state();
        s["show_tasks"] = json!(true);
        s["tasks"] = json!([
            { "id": "t1", "title": "Launch", "notes": "See https://x.test", "due": "2026-11-19", "time": null },
            { "id": "t2", "title": "Call", "due": "2026-11-19", "time": "14:30" },
        ]);
        let thu = &screen(&s)["columns"][3];
        assert_eq!(thu["tasksAllDay"][0]["key"], json!("task:t1"));
        assert_eq!(thu["tasksTimed"][0]["key"], json!("task:t2"));
        let c = card(&s, "task:t1", "2026-11-16", "2026-11-23");
        assert_eq!(c["task"], json!(true));
        assert_eq!(c["from"], json!("Tasks"));
        assert_eq!(c["title"], json!("Launch"));
        assert_eq!(c["hasNotes"], json!(true));
        assert!(c["when"].as_str().unwrap().contains("19"));
        assert!(card(&s, "task:t2", "2026-11-16", "2026-11-23")["when"].as_str().unwrap().ends_with("14:30"));
        assert_eq!(card(&s, "task:gone", "2026-11-16", "2026-11-23"), Json::Null);
    });
}
