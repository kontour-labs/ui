# `EventCalendar`

*Also on this page: `EventCalendarState`, `rememberEventCalendarState`, `CalendarEvent`, `CalendarView`, `EventPresentation`, `CalendarDaysStyle`, `CalendarSwitcher`, `EventCalendarDefaults`.*

<!--sample:EventCalendarBasics-->
```kotlin
// The app keeps the events; the calendar shows them and says what was pressed.
val calendar = rememberEventCalendarState()
val events = listOf(
    CalendarEvent(id = 1, title = "Stand-up", start = LocalDateTime(2026, 10, 14, 9, 0), end = LocalDateTime(2026, 10, 14, 9, 15)),
    CalendarEvent(id = 2, title = "Perth trip", startDate = LocalDate(2026, 10, 13), endDate = LocalDate(2026, 10, 16), tone = Tone.Warning),
)
EventCalendar(
    state = calendar,
    events = events,
    onEventClick = { open(it.title) },
    modifier = Modifier.fillMaxSize(),
)
```

<!--sample:EventCalendarBasics-->
```svelte
<script lang="ts">
	import { allDayEvent, EventCalendar, EventCalendarState, type CalendarEvent } from '@kontour-labs/ui';

	const calendar = new EventCalendarState();
	const events: CalendarEvent[] = [
		{ id: 1, title: 'Stand-up', start: { year: 2026, month: 10, day: 14, hour: 9, minute: 0 }, end: { year: 2026, month: 10, day: 14, hour: 9, minute: 15 } },
		allDayEvent({ id: 2, title: 'Perth trip', startDate: { year: 2026, month: 10, day: 13 }, endDate: { year: 2026, month: 10, day: 16 }, tone: 'warning' }),
	];
</script>

<!-- The app keeps the events; the calendar shows them and says what was pressed. -->
<EventCalendar state={calendar} {events} onEventClick={(event) => open(event.title)} style="height: 40rem" />
```

`EventCalendar` is a calendar for showing what is on: a day's, three days' or a
week's hours, a month of day boxes, a year of small months, or a schedule of the
days with something on.

To choose a date, use [`CalendarMonth`](calendar-month.md) or
[`DatePicker`](date-picker.md). This is for reading a schedule.

## The events

An event is a `CalendarEvent`: an `id`, a `title`, when it starts and ends, a
`tone` to colour it, and optionally a `location`, a supporting line and an
`icon`.

**`icon` goes before the title**: a plane for a flight, a person for a lunch. In
a block or a bar it is in the ink on it. In a line it takes the place of its
tone's dot, in the dot's colour. Where a day or a block is too narrow for the
icon and four letters of the title, the icon goes, as the dot does. It is
decorative: a screen reader hears the title. It is a field of the event, not a
`+` in a slot, because an event is data the app keeps and hands over.

- **Times are wall-clock times** (`LocalDateTime`): the time on the reader's
  clock, not an instant. The day and week views always draw 24 hours a day,
  whatever the clocks did that night, and a meeting at ten is drawn at ten. If
  your app keeps instants, convert each one once as you hand it over.
- **An event runs up to its end, not including it.** One ending at ten and one
  starting at ten don't overlap. An all-day event is made from its days as
  people say them, the 13th to the 16th.
- **An event ending before it starts is refused** with a message naming the
  field.
- **A `pattern` marks an event without colour**, for a reader who cannot tell
  the tones apart: a tentative meeting among confirmed ones, or a hold beside a
  meeting. `pattern = FillPattern.Diagonal` hatches its block, its bar and its
  row in a schedule over its tone, in a wash of its own ink. The same patterns a
  chart's series take. Say what it means in the title as well, "Planning
  (tentative)", since a screen reader hears the title and not the hatching.

<!--compose-->
`instant.toLocalDateTime(TimeZone.currentSystemDefault())` converts an instant.
The all-day constructor takes the days:
`CalendarEvent(id, "Perth trip", startDate = 13 Oct, endDate = 16 Oct)`.
<!--/compose-->
<!--svelte-->
In Svelte an event is a [plain object](date-time.md), which a `load` function can
return. `allDayEvent({ id, title, startDate, endDate })` makes one from its days, and
`{ ...event, start, end }` moves one.
<!--/svelte-->

**The app keeps the events.** The calendar never changes `events`; it draws them
and reports what was pressed. Either load what `state.visibleDates` covers as
the reader moves about, or hand over everything. A few hundred events are no
trouble, and the ones the current view doesn't show cost nothing.

## The views

`CalendarView` is `Day`, `ThreeDays`, `Week`, `Month`, `Year` or `Schedule`,
held by the `EventCalendarState`, which is given the first date and view.

Three days start on the day the view was switched to, step three at a time, and
swipe to start on any day. The week view shows one week, or several side by
side, up to six, and steps by as many. Use `state.showWeeks(2)` for a fortnight,
or `initialWeekCount`.

`daysStyle` lays out the three-day and week views' days. The day view always has
its hours, because a single day condensed is only a list.

**Without `showTimedEvents` it shows only all-day events and those a day or
longer**: a plan of trips and leave, not of meetings. An event that runs
overnight but less than a day is a timed one, and is left out. With nothing for
the hours, the day, three-day and week views stack their events as `Condensed`
does, the day view too.

| `CalendarDaysStyle` | What it draws |
|---|---|
| `Hours` | The hours, with the all-day events in a strip above them, three rows at most and a "+N" for the rest. The default. |
| `Condensed` | No hours. Each day's events are stacked down the days in a list that scrolls, packed the way a month's week is but with no limit. All-day ones are bars across their days, and timed ones are their title over their time. A day's empty space opens it. A line runs down each day's start edge, so a week swiped in beside another has its line between them. With `showWeeks(2)`, a fortnight's plan at a glance. |

| View | What it draws |
|---|---|
| `Day`, `ThreeDays`, `Week` | The hours, each `hourHeight` tall. One scroll is shared by the week, so a time is level across it. All-day events and anything a day or longer sit in a strip above the hours. Overlapping events share a day's column side by side, and run on across the lanes beside them wherever those are free. One that starts below the title of an event it overlaps (about twenty minutes on, at the default height) is laid over it instead, a little in from its start edge and ringed in the surface's colour. That keeps a busy afternoon in a narrow week readable. Where they overlap, a press is the later one's. Every event is drawn as tall as its time: at the default 64dp an hour, a quarter-hour is 16dp, with its title on one line in the small type. A title wraps over as many lines as its event is tall, with a long word broken where it must be. A title, time or place cut short on its last line fades out. An event with no length is drawn a step tall. Each event is a box in its tone, edged as a banner is. One that runs past midnight has its end time raised by the days on, "22:30 – 06:15⁺¹", on both its pieces. A line marks the time now, on today. The hours sit in a rounded box with their labels beside it, `9 am` on a twelve-hour clock and the clock's own `09:00` on a twenty-four-hour one. Each label is on one line, and the column widens if a font loaded late sets them wider. The hours open scrolled to `initialScrollTime`, eight in the morning by default. |
| `Month` | In a rounded box, six weeks of day boxes, every row the same height. It scrolls up and down through the weeks before and after: see **Moving about**. The days of the months either side of the one most on screen are quieter. Two fingers spread or pinched zoom it, between three weeks to the box and six. The week under them stays still, and it settles on a whole number of weeks. Ctrl, or Cmd, and the wheel zoom it a week at a time. Zoomed in, with rows tall enough, each event has more lines: a timed one its title, then its time, then where it is, and a bar its title and where it is. All-day and several-day events are bars across their days. Others are a line with their tone's dot, their time and their title, in a type a little smaller than the small label's. Where a day is too narrow for all three, the time goes first and then the dot, so the title keeps the room. A title cut short fades out, with no "…". A box holds as many as fit and a "+N" for the rest, as a row of its own the size of the events above it. The "+N" opens that day's list. An event in the list can be carried out of it onto any day of the month, and the list closes once it is put down. |
| `Schedule` | The days with something on, one under another, under each month's name, scrolled through. Each day has its weekday and number, then its events, all-day and longer ones first. Each event has its tone's dot or its icon, its title, and "All day" or its times and where. Today is always there, saying "Nothing planned" when it has nothing on. A timed event that runs into a later day has its own times on the day it starts, the end raised by the days on ("09:00 – 17:00⁺²", a night flight "22:30 – 06:15⁺¹"), then "All day" on the days between and "Until 17:00" on the last. An end at midnight is the end of the day before it, so an evening until midnight is "18:00 – 00:00", on its one day. The day at the top is the one the title and the state are about. The arrows go to the start of the month before or after, and a day's number opens it. `visibleDates` is the month before the one in hand and the two after it. |
| `Year` | Small months, as many to a row as fit, with each busy day marked in the tone of its first event. It scrolls up and down through the years, each year's months under its number, as the month scrolls through its weeks. The year most on screen is the one the title and the state are about. The header's arrows go to the same month a year before or after. Each month is drawn whole, so every month on screen is there at once. |

**A rounded end always means the event ends there.** Where it really ends, an
event is rounded and stops short of the line between days. Where it runs on past
what a view shows, it is square on that side and runs right to the edge, through
the line between the days or the weeks, so its pieces read as one event. That
covers a bar into the day or the week before or after, or off the page, and a
block in the hours past midnight. The copy a carry draws keeps the same ends.

**A bar is on the same line on every day, three days and week it is in**, in the
strip above the hours, a condensed list and a month's weeks alike. The bars are
packed across the whole calendar, not a page at a time: earliest first and then
longest, each on the first line from the top that is free on its first day. So
only the bars still going on that day push one down, a single day's bar fills a
line a longer one has left, and the lines start again from the top after a day
with no bar. The cost is an empty line, now and then, above a bar running on
from a busier day, under one that has ended. A bar whose line is past what a day
has room for (the strip's three, or a month's box) goes up to a free line
instead of into the "+N".

Today's date is ringed as the date picker rings it, in every view. When the
reader goes back to it, with the header's today or `state.showToday()`, it
pulses twice inside its ring, as the picker's does, once it is on screen. The
year scrolls today's month in first, even when it was scrolled away within the
same year. Under reduced motion it jumps there instead. The pulse is a fade, not
a movement, so it plays under reduced motion too.

<!--svelte-->
In Svelte the calendar fills the height you give it. With none, a month is six weeks
tall and the hours are eight, and the year and the schedule are 40rem and scroll. The
month and the year go from 1900 to 2199, as far as the date pickers do. The first HTML
has the period it opens on, in its place, before any script has run. A server can't know
the reader's day, so give the state an `initialDate`, or read the one the reader's
browser sends.
<!--/svelte-->

**Moving about.** The header steps back and on, goes to today and switches the
view.

In the day and week views a sideways swipe steps too. Three days swipe a day at
a time instead: let go, they come to rest on the day nearest where the finger
left them, and a flick carries them on a day or more, up to three. The arrows
still step three from wherever that left them.

An all-day bar that runs on into the next page is on the same line there, and
keeps one title as the pages slide. The title stays where it is on the screen
while the bar moves under it, and goes with the bar only once the bar's end
reaches it. Mid-swipe, the strip above the hours goes from one page's height to
the other's as far as the swipe has gone. A condensed page swiped in opens its
list where the page beside it has scrolled to, so their lines are level.

The month scrolls up and down, through the weeks either side. A finger's swipe
or fling settles with a week at the top. A mouse's wheel or a trackpad scrolls
the weeks freely and leaves them where it stops. The month most on screen is the
one the title and the state are about, and the header's arrows scroll to the
first week of the month before or after. A month more than half a year away,
such as today pressed a year or more from it, does not scroll through every week
between. It comes in from just past the screen, as the date picker's far months
do, and is in place as soon as the next month would be. The year does the same
for today more than two years away.

A day's number, in the month and over a week's columns, opens that day. In the
year, a month's name opens the month and a day opens the day. An app can do the
same with `state.show(date, view)`, `state.step(n)` and `state.showToday()`.

**Weeks start on the reader's first day of the week**, from their locale,
unless the state is given another.

## What it reports

| Callback | When |
|---|---|
| `onEventClick` | An event pressed. Null and events are not buttons. |
| `onDateClick` | A day pressed in the month (anywhere in its box, its number included, away from its events), or Enter on it, *instead of* opening its day view. Use it to start a new event there, say, or to open the day yourself as well. Without it, a pressed day opens its day view, wherever on it the press was. |
| `onTimeClick` | An empty time pressed in the day or week view, to the quarter-hour before it. |

## Editing

Give the calendar the callbacks for the edits you take and it offers them. It
still changes nothing itself: it shows each edit while it is in hand, and
reports where the event would go when it is put down. Change your `events` to
keep the result, or leave them as they are to refuse it.

| Callback | The edit |
|---|---|
| `onCreateRequest(start, end)` | A new event. Drawn out on empty time in the day or week view, dragged with a mouse, or held and dragged with a finger. It runs from the step the pointer took hold of to where it was let go, at least one step long. Or chosen as **New event** from the menu that a finger held still, or a right-click, opens: an hour where it was held in the day or week view, or the whole day held in the month, midnight to midnight. |
| `onEventMove(event, start, end)` | An event carried somewhere else, keeping its length. In the hours it moves by time, and to another day by moving across. Near the top or bottom of the hours they scroll. It stays on the day it is over: carried to the top or the foot of the hours it stops at midnight, and so do the arrow keys and a screen reader's move earlier and later. An event that already runs past midnight keeps its start on the day. A bar, or a line in a month, moves by whole days and keeps its time. In the day and week views, held at either side of the days, a carry pages on to the day or week there and goes on, so an event can be carried into next week. As it comes within about 72dp of a side, the date range picker's arrow shows against that side, level with a mouse's pointer or just above a finger, and following it, the same size in every view. Its ring fills over the hold that pages on, felt as a rumble that builds and then the page as one threshold. In a month, carried near the top or the bottom, the weeks scroll with it, so an event can be carried into next month. |
| `onEventResize(event, start, end)` | An event's start or end dragged by its edge, never shorter than one step. In the hours an edge keeps to its own day: an end stops at midnight and a start at the day's first minute. An event that crosses midnight has its start on its first day's piece and its end on its last. A bar, all day or a day or longer, has its ends at its sides, and they move a whole day at a time, never shorter than its first day. An end cut off by the edge of the week or the month has no handle there. With a mouse the edges are always there, with the resize cursor. On a touchscreen, choose **Adjust time** from the event's menu to give its edges handles. A press anywhere else takes them away. A handle is taken from up to 20dp inside the event or 16dp outside it, not only from the grip, and keeps its distance from the finger. On an event too short for two such zones (under 40dp), a press anywhere on or beside it takes the edge the finger sets off toward: up for the start, down for the end. An event in the hours is widened to its whole day, over any it shares its time with, and every other event fades back. That lasts from the moment it is held, its menu open, for as long as it is carried or its handles are out, the same in the day and week views. It eases out and back over about a fifth of a second, and the copy a carry draws opens out with it. |
| `onEventDelete(event)` | **Delete**, from the event's menu, the Delete key on a focused event, or a screen reader's action. Take it out of `events` to delete it. |
| `eventMenu` | What a finger held on an event, or a right-click on it, offers. By default **Adjust time** and **Delete**, each where it applies. Null for no menu. See below. |
| `emptyMenu` | What a finger held on empty time, or a right-click there, offers, told the time it would be for. By default **New event**. Null for no menu. |

Every edit moves in steps of `snap`, a quarter-hour by default, and each step is
felt as a tick. A step must be a whole number of minutes that divides a day.

On a touchscreen an edit starts with a long press, so a quick swipe still
scrolls the hours or pages the period. A held finger can wander a little without
becoming a swipe, and a scroll that stops with the finger still down does not
turn into a hold. With a mouse an edit starts as soon as the pointer moves, so
swiping a mouse across an event moves the event and doesn't page.

**A held finger opens a menu.** On empty time it offers **New event**, and on an
event **Adjust time** (on a block or a bar, not a month's line) and **Delete**,
whichever the callbacks you gave allow. Let go without moving and the menu stays
to be chosen from. Move instead and the menu closes, and the hold becomes a
drag: a new event drawn out, or the event carried. A right-click opens the same
menus for a mouse. A finger held just beside one of a month's events, which are
too short to land on reliably, takes that event.

**The menus are yours to build.** `eventMenu` and `emptyMenu` take what any menu
does. The calendar's own actions go in them too, and each is drawn only where it
applies, so a menu can keep them, drop them, or put its own beside them.

<!--compose-->
They are built as any [menu](../dsls.md) is, with `item`, `divider` and
`section`. The calendar's own are calls: `adjustTime()` and `delete()` for an
event, `newEvent()` for empty time.
<!--/compose-->
<!--svelte-->
In Svelte the calendar's own are components: `EventMenuAdjustTime` and
`EventMenuDelete` for an event, `EmptyMenuNewEvent` for empty time.
<!--/svelte-->

```kotlin
EventCalendar(
    state = calendar,
    events = events,
    onEventDelete = { remove(it) },
    eventMenu = { event ->
        item("Share", leadingIcon = Tabler.Outline.Share) { share(event) }
        divider()
        adjustTime()
        delete()
    },
    emptyMenu = { start, end ->
        item("Block out") { blockOut(start, end) }
    },
)
```

<!--sample:EventCalendarMenus-->
```svelte
<script lang="ts">
	import { EmptyMenuNewEvent, EventCalendar, EventCalendarState, EventMenuAdjustTime, EventMenuDelete, MenuDivider, MenuItem, type CalendarEvent } from '@kontour-labs/ui';
	import { IconShare } from '@tabler/icons-svelte-runes';

	const calendar = new EventCalendarState();
	let events = $state.raw<CalendarEvent[]>([]);
</script>

<EventCalendar state={calendar} {events} onEventDelete={({ id }) => (events = events.filter((it) => it.id !== id))}>
	{#snippet eventMenu(event)}
		<MenuItem label="Share" leadingIcon={IconShare} onclick={() => share(event.title)} />
		<MenuDivider />
		<EventMenuAdjustTime />
		<EventMenuDelete />
	{/snippet}
	{#snippet emptyMenu(start, end)}
		<MenuItem label="Block out" onclick={() => (events = [...events, { id: crypto.randomUUID(), title: 'Busy', start, end }])} />
		<EmptyMenuNewEvent />
	{/snippet}
</EventCalendar>
```

A menu of your own opens on any event, one that cannot be moved included, and on
any empty time. The default opens only where one of its actions applies. Null
turns a menu off: a hold on an event then only takes it up.

While anything is carried, a lifted copy shows where it would land. It sits on
its step, leaning a little toward the pointer. As the pointer crosses into the
next step, day or week the copy hops there from wherever it was, in a tenth of a
second with no overshoot. It never trails the pointer within a step, and never
goes back the way it came.

Under it, a faint dashed outline of the event in its own tone marks exactly
where it would land if let go now: on the step, the copy's size and shape,
square where it runs on past midnight or the edge of the week. It goes straight
to the next step, and the copy hops after it. A dragged edge is outlined where
it would end, however far the copy's edge stretches toward the pointer. At high
contrast the outline's edge is the tone at full strength, at the stronger line.

An event the app only shows, such as a holiday from a subscribed calendar, says
so by not being `editable`. It can't be moved or resized, though it can still be
pressed.

## Your own pieces

`header` replaces the header it has, or is null for none. An app with its own top bar then drives the state from there.

**Too narrow for every view side by side (six on a phone), the header offers
them in a menu by itself.** Too narrow is measured, from the words at the size
the type is, so large type on a wide window gets the menu too. With
`CalendarSwitcher.Dropdown` it always uses the menu: a button naming the view on
show opens it, with that one ticked. The button is narrow enough to sit beside
the arrows on a phone.

<!--compose-->
The header is `EventCalendarDefaults.Header(state, switcher = …)`. A menu opens
in an `OverlayHost`, and a calendar without one keeps its segments.
<!--/compose-->
<!--svelte-->
In Svelte the header is `CalendarHeader`, and what an event has in it by itself is
`EventContent`. Put either in your own snippet, `header` or `eventContent`, to change it
or to keep it for some.
<!--/svelte-->

**`views` on the calendar says which views it has.** Leave a view out and the
switcher does not offer it, and nothing else reaches it. In a calendar without
its day view, a day opened (its number pressed, a day's heading, a "+N") opens
the nearest view there is, three days or the week, and showing the day view from the
state does the same. A state in a view the calendar
does not have is moved to the nearest one it does before it is drawn.
The header's own `views` limits the switcher further, to some of those.

`eventContent` draws the inside of an event. It is told the event and its
`EventPresentation`: a `Block` in a day's hours, a `Bar` across days, or a
`Line` in a month's box. The calendar keeps the event's box itself: its place,
its colour, its press and what a screen reader says.

`now` is the time on the reader's clock, which marks today and draws the line
across the hours. By default it is the system's time, updated each minute.
Pass a fixed time for a screenshot, or null for a calendar that isn't about
the present.

<!--svelte-->
In Svelte the system's time is there once the page has loaded, since a server's may be
another day. Give `now` for today to be ringed in the first HTML.
<!--/svelte-->

---

## Accessibility

**Every event is its own node**, read as its title, its day, its time (or "All
day") and its place, as a list in the reader's own way of writing one. An end on
a later day is said in words, "9:00 – 17:00, 2 days later" or "6:15 the next
day", never as the "+2" drawn beside it.

Short events are drawn smaller than the target a control usually gets. A
quarter-hour at the default hour height is 16dp, and growing it would cover the
next event. So a screen reader reaches each event as a node, and a keyboard
reaches it by Tab from its day.

An event's own menu has **Delete** when the calendar has `onEventDelete`, and the
Delete key on a focused event does the same.

A month's box is read as its date and how many events it has. Its "+N" is read
as "3 more events". In the year, each month is one stop, read as its month and
year and how many of its days are busy, and opened as a button. Its days are
reached in the month it opens. The header's title is read out whenever the
period changes, whichever way it changed. The weekday names over the columns are
hidden from screen readers, since each day already says its own date. Dates,
times, weekday and month names all come from `Theme.formats`, in the reader's
language, and every word comes from the theme's strings.

At high contrast the grid's lines take the stronger outline, an event's tinted
box takes the tier's edge so it reads as a box rather than a wash, and muted
text is drawn at full ink.

**The grid is one keyboard stop, with a cursor in it.**

In a month the cursor is a day. The left and right arrows move it a day
(mirrored for right-to-left reading), up and down a week, Home and End to the
week's first and last day, and Page Up and Page Down a month. Enter or Space
opens the day: `onDateClick`, or the day's view where there is none. Ctrl, or
Cmd, with plus or minus zooms the month a week at a time, about the cursor's
day.

<!--compose-->
A screen reader has the same as the grid's Zoom in and Zoom out actions.
<!--/compose-->

In a day or a week the cursor is a slot of time `snap` long. Up and down move it
a step, Page Up and Page Down an hour, Home and End to the day's first and last
slot, and left and right a day. Enter or Space presses the time: `onTimeClick`,
or, where there is none, `onCreateRequest` for an hour from it.

The cursor's day is the state's `date`, so moving it off either end of the
period pages, and the header's title follows. The hours scroll to keep the slot
in view. Each move is read out to a screen reader.

Tab from the grid goes on to the cursor's day's events, and no others, then out
of the calendar. Otherwise a month would put every date and every event in it
before the next thing on the page. The day boxes and their numbers are still
pressed by a pointer and reached by a screen reader, but are not stops of their
own. The "+N" of the cursor's day is.

**Every edit can be made without a pointer.** A focused event is picked up with
Space. The up and down arrows then move it a step at a time, left and right move
it a day (mirrored for right-to-left reading), and Shift with up or down changes
its end within its day. Enter or Space puts it down, and Escape puts it back.

A month's line or bar, and a bar in the all-day strip, is carried by whole days,
as a pointer carries it. In a month up and down move it a week and keep its
time, and in the strip they do nothing. On a bar, Shift with any arrow changes
its end by a day.

A screen reader is offered the same edits by name, for each of the edits the app
takes: move earlier, move later, move to the day before or after, make longer and
make shorter (by a day, on a bar). After each edit, a screen reader is told where
the event now is.

<!--compose-->
They are actions on the event.
<!--/compose-->
<!--svelte-->
In Svelte they are in the event's menu, where **Adjust time** is under a finger, when
the menu is opened with the menu key or Shift and F10.
<!--/svelte-->

While an event is carried, the original is faded. The place it would land is
drawn as a lifted copy in its own tone with a stronger edge, over a faint dashed
outline on the step itself.

In a month and in the all-day strip, that copy is a bar the event's length. Its
ends spring from day to day as the carry passes each one, with a tick for each
day, as a date range's end does. The copy has the event's own shape: square and
out to the edge where the event runs on past the days on show, rounded only
where it starts or ends. Carried sideways, the rest of the event comes with it,
so what was past the edge of the days slides in, its own end and all. In the
hours, a copy of an event that runs past midnight is square at midnight in the
same way.

A carry changes day only once the pointer is well into the next one, so a finger
resting on the line between two days does not flick the event back and forth.

Under reduced motion the swipe and the header's arrows change the period in
place, without sliding. A month's arrows and today jump to the month instead of
scrolling there, and a month let go after a pinch settles on its week at once.
