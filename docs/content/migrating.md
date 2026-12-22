# Migrating

**Moving an app to a newer release: what to change, with the code before and
after.** The [changelog](changelog.md) lists everything each release changed.
This page is the part of it an app has to act on. Newest first.

The library is before 1.0, and a release can break its API. Nothing old is kept
as a deprecated alias, so the compiler finds every call site that has to change,
and this page says what to write there. What the compiler cannot find is a
change that still compiles but looks or behaves differently. Each section lists
those under **Check**.

**Across several releases,** take the sections in turn, oldest first, starting
from the version the app is on.

---

## 0.5.18 to 0.5.19

**Nothing to change.** The API is the same, and an app built against 0.5.18
builds against 0.5.19 as it is.

**Check**

- **A sheet with a `FloatingControlPlacement.Top` control, on its way to the
  top.** Its content now comes up with the sheet and stands still while the
  control's room opens, where it used to move down by the room as the sheet
  rose. Nothing that measures the content's place during the move needs to
  allow for that any more.

---

## 0.5.17 to 0.5.18

**Nothing to change.** The API is the same, and an app built against 0.5.17
builds against 0.5.18 as it is.

**Check**

- **A `FloatingControlPlacement.Top` control over content that fits** no
  longer goes up under a scroll. Over content that scrolls, the first step of
  each drag up scrolls the content, and the control and its room go up from
  the next.

---

## 0.5.16 to 0.5.17

**Nothing to change.** The API only gains `Modifier.floatingControlsRoom()`,
and an app built against 0.5.16 builds against 0.5.17 as it is.

**Check**

- **A sheet with pages in it, and a `FloatingControlPlacement.Top` control.**
  Every page still moves down as the control comes in. To have only the page
  with the control move, give that page `Modifier.floatingControlsRoom()`:

  ```kotlin
  TripPage(Modifier.floatingControlsRoom())
  ```

  Once any page uses it, the sheet makes no room above its content itself, so
  give it to every page that puts a control at the top.

---

## 0.5.15 to 0.5.16

**Nothing to change.** The API only gains `FloatingControlPlacement.top(scrolls)`,
and an app built against 0.5.15 builds against 0.5.16 as it is.

**Check**

- **A `FloatingControlPlacement.Top` control scrolls with the sheet's content.**
  At full height it goes up and out of sight as the content scrolls, and comes
  back at the content's top. For a control that has to stay in sight while the
  reader scrolls, a mode switch say, use `FloatingControlPlacement.top(scrolls =
  false)`:

  ```kotlin
  Row(Modifier.atFullHeight(FloatingControlPlacement.top(scrolls = false))) {
      Text("Live")
  }
  ```

---

## 0.5.14 to 0.5.15

**Nothing to change.** The API is the same, and an app built against 0.5.14
builds against 0.5.15 as it is.

**Check**

- **An anchor clipped entirely out of sight reports nothing.**
  `Modifier.anchorBounds`' callback is no longer called with `Rect.Zero` while
  its node is clipped away, and the last bounds it reported stand. Code of
  your own that took `Rect.Zero` for "out of sight" can't see that any more:
  read the node's coordinates directly, or wait for the `null` that still
  comes once it detaches.

---

## 0.5.13 to 0.5.14

**`BottomSheet`'s `floatingControls` runs in a `FloatingControlsScope`**, a
`RowScope` that adds `Modifier.atFullHeight`. A slot written inline compiles as
it is. One kept in a value names the new type:

```kotlin
// 0.5.13
val controls: @Composable RowScope.() -> Unit = { MapButtons() }
// 0.5.14
val controls: @Composable FloatingControlsScope.() -> Unit = { MapButtons() }
```

A library of your own built against 0.5.13 is rebuilt against 0.5.14.

**`Strings` has seven new fields at its end**, for the new `Scrubber`, so a
`Strings(…)` built by name or by position, or a `copy(…)`, needs nothing. An
app that bridges its own resources with `Strings.from` gets their English until
it adds them; `docs/checks/export-strings.py` writes them out with the rest:

| Key | English |
|---|---|
| `kontour_nextSegment` | Next segment |
| `kontour_previousSegment` | Previous segment |
| `kontour_halfSpeedScrubbing` | 0.5× |
| `kontour_quarterSpeedScrubbing` | 0.25× |
| `kontour_fineScrubbing` | 0.1× |
| `kontour_doubleSpeedScrubbing` | 2× |
| `kontour_quadrupleSpeedScrubbing` | 4× |

The speeds are rates, as a media player's speed button shows one: a
translation writes the number as its language writes a decimal, and keeps the
multiplication sign, which a screen reader says as "times".

**Check:** nothing moves on its own. Controls without `atFullHeight` ride off
the top of the screen with the sheet, as they did.

---

## 0.5.12 to 0.5.13

**`Text` and `Modifier.pressable` each have a new parameter**: `autoSize`
after `Text`'s `minLines`, and `showsPress` after `pressable`'s `pressScale`,
both defaulted. Calls that name their arguments compile as they are. A library
of your own built against 0.5.12 is rebuilt against 0.5.13.

What an app did for itself, each is the library's to do now:

```kotlin
// 0.5.12: BasicText, to shrink a line, with the colour put back by hand
BasicText(
    title,
    style = Theme.typography.titleSmall.copy(color = ink),
    maxLines = 2,
    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp, stepSize = 0.5.sp),
)
// 0.5.13
Text(
    title,
    style = Theme.typography.titleSmall,
    maxLines = 2,
    autoSize = TextAutoSize.StepBased(
        minFontSize = 11.sp,
        maxFontSize = Theme.typography.titleSmall.fontSize,
        stepSize = 0.5.sp,
    ),
)

// 0.5.12: a quiet tap, with what pressable gives put back by hand
Modifier
    .focusRing(interactions, shape)
    .pointerCursor()
    .clickable(interactionSource = interactions, indication = null, role = Role.Button, onClick = open)
// 0.5.13
Modifier.pressable(onClick = open, shape = shape, showsPress = false, minimumTouchTarget = false)

// 0.5.12: a sheet moved under back by a translation of its own
Modifier.graphicsLayer { translationY = progress * 0.33f * sheet.visibleHeight }
// 0.5.13: by its own offset, so its corners and its edge follow
LaunchedEffect(progress) { sheet.followBack(SheetDetent.Hidden, progress) }
// and onBackCancelled = { scope.launch { sheet.cancelBack() } }

// 0.5.12: a copy of the haptics level, provided beside the theme's
CompositionLocalProvider(AppHapticsLevel provides level) { … }
// 0.5.13: the theme's own
val level = LocalHapticsLevel.current
```

**Check**

- **A scroll the content makes for itself no longer moves a sheet.** What a
  list cannot scroll of a `bringIntoView` stops at the list's end instead of
  dragging the sheet. An app that limited its own bring-into-view to keep a
  sheet open can drop that; one that relied on a keyboard's scroll moving the
  sheet moves it with `animateTo`.
- **Changing `dragHandleFloats` while a sheet is up keeps its content.** An app
  that held its pages in a `movableContentOf` to survive the change can drop it.

---

## 0.5.11 to 0.5.12

**`BottomSheet` and `ModalBottomSheet` have a new parameter**,
`dragHandleFloats`, straight after `dragHandle`. Calls that name their
arguments, or pass the content as a trailing lambda, compile as they are. A
library of your own built against 0.5.11 is rebuilt against 0.5.12.

A hero drawn up into the handle's band by hand, with its own handle drawn over
it, is the sheet's to do now:

```kotlin
// 0.5.11: the page lifted into the band, the hero told the band is its status bar
BottomSheet(state) { padding ->
    Box(Modifier.offset(y = -lift)) {
        TopBar(
            style = TopBarStyle.Hero,
            image = { StopPhoto(Modifier.fillMaxSize()) },
            windowInsets = WindowInsets(top = band),
        ) { +"Kings Park" }
        DragHandle(Modifier.align(Alignment.TopCenter), state = null)
    }
}
// 0.5.12
BottomSheet(state, dragHandleFloats = true) { padding ->
    TopBar(
        style = TopBarStyle.Hero,
        image = { StopPhoto(Modifier.fillMaxSize()) },
    ) { +"Kings Park" }
}
```

**Check**

- **A stepped slider or a rating keeps its step a little longer under a
  drag.** A drag now crosses to the next step 4dp past the halfway point
  between the two, not at it. A test that drags exactly to a halfway point
  and expects the next step drags a little further.

---

## 0.5.10 to 0.5.11

**`NavScope.item`, `ChartScope.rule`, `HorizontalDivider` and `FieldPicker` have
new parameters.** Calls that name their arguments, or pass a destination's label
or a field's picker as a trailing lambda, compile as they are. A library of your
own built against 0.5.10 is rebuilt against 0.5.11.

A rule's style passed by position is named:

```kotlin
// 0.5.10
rule(launch, null, "Launch", SeriesStyle(line = LinePattern.Dotted))
// 0.5.11: `icon` is fourth now
rule(x = launch, label = "Launch", style = SeriesStyle(line = LinePattern.Dotted))
```

And so is a divider's thickness:

```kotlin
// 0.5.10
HorizontalDivider(Modifier, 2.dp)
// 0.5.11: `label` is second now
HorizontalDivider(Modifier, thickness = 2.dp)
```

A divider and a `Text` between two dividers, for "or", can be one divider:

```kotlin
// 0.5.10
Row(verticalAlignment = Alignment.CenterVertically) {
    HorizontalDivider(Modifier.weight(1f))
    Text("OR")
    HorizontalDivider(Modifier.weight(1f))
}
// 0.5.11
HorizontalDivider(label = "or")
```

A booking's "which days suit?", built from `CalendarMonth` with a header of
its own, can be a `MultiDatePicker`:

```kotlin
// 0.5.10: the grid alone, with no month title, arrows or today button
CalendarMonth(month = shown, isSelected = { it in suits }, onSelectedChange = { day -> suits = if (day in suits) suits - day else suits + day })
// 0.5.11
MultiDatePicker(values = suits, onValuesChange = { suits = it }, today = today)
```

### Check

- **A bottom toast stands above a `Scaffold`'s `bottomBar`.** A page that
  moved its toasts to `ToastPosition.Top`, or padded them with
  `windowInsets`, to keep them off its bar of buttons can go back to the
  default. A foot pinned outside a `bottomBar` gets the same with
  `Modifier.toastClearance()`.
- **A mouse's wheel leaves a short list's sheet where it is.** It opens a
  sheet only past the end of a list it has scrolled, or over a form the screen
  cuts off. A list in a half-height sheet that fits without scrolling but runs
  under the screen is opened by a drag now, not the wheel; a test that turned
  the wheel over one to open its sheet drags instead.

---

## 0.5.9 to 0.5.10

**`dragItems` and `ReorderableItem` have a new parameter**, `start`. A call
that passes the item's content as a trailing lambda compiles as it is. A
library of your own built against 0.5.9 is rebuilt against 0.5.10.

To make a mouse hold before it picks up a row that is also clicked:

```kotlin
// 0.5.9: a mouse picked the row up a few dp into any press.
dragItems(sidebar) { _, page -> SidebarRow(page, onClick = { open(page) }) }
// 0.5.10: it holds first, as a finger does.
dragItems(sidebar, start = DragStart.LongPress) { _, page -> SidebarRow(page, onClick = { open(page) }) }
```

### Check

- **A reorderable list scrolls at its ends.** A row held near the top or
  bottom of a `LazyColumn` of `ReorderableItem`s scrolls it, as a drop list
  does. A screen that scrolled the list itself during a reorder, to get round
  there being none, can stop.
- **A drop list or reorderable list stays where it is scrolled while a row
  moves in it.** Picking up the first row on the screen no longer scrolls the
  list, and room made at the first place on the screen is now seen there,
  where it was scrolled just out of sight.
- **A bottom sheet's top corners square at the top of the screen.** Only a
  sheet whose box starts at the window's top and whose highest detent is that
  top does it. A screen that covered the notches beside an open sheet itself
  can stop.

---

## 0.5.8 to 0.5.9

Nothing to change in a call. The rest behaves differently, under **Check**.

### Check

- **On two panes the list has the back again, and the pane beside it has
  none.** 0.5.8 gave the page's back to the placeholder and none to the list,
  which put a back arrow in the middle of the window, above "Pick a post",
  belonging to nothing. Now a list with a page behind it has `pageBack()` on
  two panes, whatever is beside it, and with a detail open it leaves the page,
  the detail with it. The detail's and the placeholder's read null on two
  panes. A placeholder that was given a bar for its back in 0.5.8 goes back to
  what it was, and the list's own bar has the button.

```kotlin
// 0.5.8: the placeholder held the back, away from the page's leading edge.
entry<Stops>(metadata = listPane { Column { TopBar(onBack = pageBack()) {}; Text("Pick a stop") } }) { StopList() }
// 0.5.9: the list's bar has it, as on one pane.
entry<Stops>(metadata = listPane { Text("Pick a stop") }) {
    Column { TopBar(onBack = pageBack()) { +"Stops" }; StopList() }
}
```

- **A detail's back button is gone on two panes.** A detail that drew
  `TopBar(onBack = pageBack())` shows no arrow beside its list; another row
  replaces it, and the system's back still closes it. On one pane it is as it
  was.

- **The main content beside a supporting pane keeps its back.** It read null
  while the pane was open; it now has the page's back, which leaves the page and
  closes the pane with it. A bar that hid its back button while the pane was
  open now shows it throughout. The pane's own back closes only the pane, as
  before.

---

## 0.5.7 to 0.5.8

Nothing to change in a call. The rest behaves differently, under **Check**.

### Check

- **Escape no longer goes back.** On the desktop, the web, and an iPad or an
  Android device with a keyboard, Escape closes the topmost overlay that may
  be dismissed and nothing else: with nothing open it no longer pops a
  `NavDisplay`'s page or closes a pane's detail, and a sheet with a stack of
  pages in it closes whole. Back is ⌘[ on a Mac, Alt+← on Windows and Linux,
  Android's own Meta+← and Meta+Backspace, a mouse's back button, and a
  visible back button. A screen that a desktop user left with Escape needs a
  back button in its `TopBar` (`onBack`), which a phone needed anyway. A test
  that went back by pressing Escape sends the back shortcut or completes a
  back on the window's dispatcher instead.

```kotlin
// 0.5.7: Escape popped the page, so this screen had no button.
TopBar { +"Stop 2104" }
// 0.5.8: Escape only dismisses, so the way back is a button, as on a phone.
TopBar(onBack = pageBack()) { +"Stop 2104" }
```

- **A list on two panes has no `pageBack()`.** Beside its placeholder, a list
  that is not the root of the stack used to read the page's back, and a back
  button in its own bar showed. It reads null now, and the placeholder reads
  that back instead. Move the button to the placeholder's bar.

```kotlin
// 0.5.7: the list's own bar had the back while nothing was picked.
entry<Stops>(metadata = listPane { Text("Pick a stop") }) {
    Column { TopBar(onBack = pageBack()) { +"Stops" }; StopList() }
}
// 0.5.8: the pane beside the list has it, the placeholder as well as a detail.
entry<Stops>(metadata = listPane { TopBar(onBack = pageBack()) { +"Stops" } }) { StopList() }
```

- **A key handler of your own for Escape still comes first.** A component
  that handles Escape while it has focus, as a menu, a select and a drag do,
  keeps it; the host sees only an Escape nothing inside took.

- **A `scrollExpands = false` sheet landing open doesn't stop under a finger
  on its list.** On its way to an open size above its lowest, a finger on the
  list scrolls the list and the sheet goes on landing. The handle and a part
  pinned to the top still catch it, as does anything that doesn't scroll once
  the finger moves. A test that stopped a landing sheet by pressing on its
  list presses on the handle instead. A button placed at the sheet's foot with
  its padding can take `Modifier.atVisibleFoot(state)`, so it no longer jumps
  when the sheet settles.

---

## 0.5.6 to 0.5.7

**Compose Multiplatform 1.13 and Kotlin 2.4.21.** 0.5.7 is built against
Compose Multiplatform 1.13.0, so an app moves to it with the library: Kotlin
2.4.20 or later (a web build needs it), and on Android a `compileSdk` of 37.1,
which Compose 1.13's Android artifacts ask for:

```kotlin
android {
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
}
```

**Move every place that pins the plugins**, not only the version catalog: the
Kotlin and Compose Gradle plugins are often pinned again in `buildSrc` or a
`build-logic` build, as dependencies of its own `build.gradle.kts`, and those
win over the catalog for every module that applies a convention plugin. Left
on the old versions, the build still configures, and what it fails on says
nothing about versions: `Res` is not generated, so `Res.string` and
`Res.drawable` are unresolved, and a web build fails to link with
`wasmMemoryInternal` missing. Search the whole build for the old version
numbers before anything else.

Nothing to change in a call that names its arguments. `PullToRefresh` grows
`pullsWithMouse` and `refreshLabel`, defaulted: a call passing its content by
position as well as everything before it still compiles, as the content is a
trailing lambda. `Strings` has a new field, `refresh`, at the end. A library of
your own built against 0.5.6 is rebuilt against 0.5.7. The rest behaves
differently, under **Check**.

### Check

- **A mouse does not pull to refresh.** On a desktop or in a browser, dragging
  a list down with a mouse no longer refreshes it. Where that was the only way
  to refresh, put a refresh action in the toolbar, which is the better fix, or
  pass `pullsWithMouse = true`. A test that refreshed with a mouse drag passes
  it, or drags with a finger.

```kotlin
// 0.5.6: a mouse pulled.
PullToRefresh(refreshing, onRefresh = ::refresh, scrollState = rows) { Departures(rows) }
// 0.5.7: a finger pulls, and a mouse only when asked.
PullToRefresh(refreshing, onRefresh = ::refresh, scrollState = rows, pullsWithMouse = true) { Departures(rows) }
```

- **A date picker's weeks scroll.** `DatePicker`, `DateRangePicker` and
  `DateTimePicker` no longer page sideways a month at a time: their weeks scroll
  up and down, six in view, as the event calendar's month does. Nothing in a
  call changes, and `CalendarNavigationState` still says which month is on show
  and still moves it. What to check:
  - A picker in a scrolling page takes a vertical drag that starts on its
    weeks; the page scrolls from anywhere else.
  - A range drawn by a finger starts with a long press, or by pressing one of
    the range's ends; a mouse or a pen drags one out as before. Taps are as
    they were.
  - A test that swiped sideways to page, or held a drag over the month's edge
    to cross it, scrolls the weeks or uses the header's arrows instead.
  - Given more width than it uses, a picker now sits in the middle of it with
    its header and weeks the same width, where the header stretched across it.

  A `CalendarMonth` on its own is unchanged.

- **A Mac's trackpad on the desktop, for `transformGesture`.** Add
  `--add-exports=java.desktop/com.apple.eawt.event=ALL-UNNAMED` to the desktop
  app's `jvmArgs`, or a pinch on the trackpad is not heard.

---

## 0.5.5 to 0.5.6

Nothing to change in a call that names its arguments. `TimePicker` and
`DateTimePicker` each grow `earliest` and `latest`, defaulted, after
`infinite`: a call passing `now`, `formats` or what follows them by position
names them instead. A library of your own built against 0.5.5 is rebuilt
against 0.5.6, as the modules are kept on one version anyway. The rest behaves
differently, under **Check**.

### Check

- **A scroll over a dimmed overlay.** A mouse wheel or a trackpad over the
  scrim of a `Dialog`, a modal sheet, the command palette, a rail's opened
  drawer or a `Popover` with `ScrimStyle.Dimmed` no longer closes it. A test
  that closed one by scrolling taps the scrim instead. A menu, a dropdown and
  a light popover still close on a scroll. An `OverlayEntry` of your own that
  dims and should close on a scroll says `dismissOnScroll = true`.
- **A rail's header and footer, and its width.** Anything in them narrower than
  48dp is centred on the icons: an `IconButton` or a search pill moves 2dp. A
  cutout or a navigation bar on the rail's side now adds to its width rather
  than coming out of it, so the content beside it is narrower by as much on a
  landscape phone. A rail with a `collapsedWidth` of its own centres its icons
  in it. A golden of a rail with a footer moves.
- **A `NavSearch` in a rail.** Its icon sits on the destinations' icons, as a
  pill with its word and as the field it becomes: 2dp further in as a pill,
  6dp as a field, whose clear button is as far in from its end.
- **Bar titles at high contrast.** A `SheetHeader`'s title is 12dp from its
  buttons, and a `TopBar`'s 4dp further than it was, at the high-contrast tier
  only. A golden at that tier with a back button in it moves.
- **A click round a drag source.** A mouse's press on something that can be
  picked up — a `dragSource`, a drop list's item, a `dragHandle()` — is now
  the pick-up's, so a selection region round it does not start on it. A
  `clickable` *outside* the source no longer hears that press; one inside it,
  a button on a card, still does. A source that should also be clicked puts
  the click on what is inside it, not round it.
- **A held card on the web.** While a finger holds something to pick it up,
  a scroll that reaches the end of what it scrolls is kept from the browser:
  a pull to refresh started on a card being held does not happen. Not on
  Android or iOS.
- **A wheel set as it moves.** A value set while a wheel is still moving is
  followed once it is still, where it was skipped, and `onValueChangeFinished`
  comes once the wheel is on a row. An app that worked round either, by
  setting the value again later, can stop.
- **A timeline's colours.** On a leg with its own `connectorColour`, the band
  or the arrows of `progressMotion` are now that colour, not the timeline's
  `progress`. An app that gave `progress` a leg's colour so they would match
  can leave `progress` to the rail.

---

## 0.5.4 to 0.5.5

Nothing to change: every call compiles as it is. `SegmentedControl`'s two
overloads each grow a defaulted parameter at the end, `optionIcon` and `icons`,
which a call by position or by name does not notice; a library of your own
built against 0.5.4 that calls it is rebuilt against 0.5.5, as the modules are
kept on one version anyway. The rest behaves differently, under **Check**.

### Check

- **Android Studio's previews.** `:ui` no longer brings `ui-tooling` to an
  Android app. An app whose `@Preview`s rendered only because the library
  brought it adds it, for debug builds alone:
  `debugImplementation("androidx.compose.ui:ui-tooling")`. A release build is
  smaller by it, and no longer has its preview activity in the manifest.
- **A drag that starts on a segmented control.** Side by side, one that starts
  more than about 68° off the track (2.5 across for 1 along) scrolls the page
  rather than moving the thumb, and choosing nothing. A test that dragged a
  thumb more steeply than that, or that expected a page not to scroll from a
  control, changes. A drag begun along the track keeps the thumb however far
  it wanders.
- **A sheet's tick.** Let go, a sheet plays its `Snap` as the release sends it
  to a detent, a frame or two after the finger lifts, not once it has landed. A
  test that recorded haptics after waiting for the sheet to settle still hears
  it; one that checked there was none until it had landed changes.
- **Code that moves a sheet and waits for it.** Nothing changed, but
  `SheetState.animateTo` now says that it throws a `CancellationException`
  when a finger catches the sheet on its way or another move replaces it.
  Called inside a `collect`, that ends the collect. A watcher meant to send a
  sheet away whenever it comes to rest catches it and goes on:
  [When a finger catches a sheet you moved](components/sheets.md#when-a-finger-catches-a-sheet-you-moved).

---

## 0.5.3 to 0.5.4

0.5.4 is mostly the web, and a phone's browser above all. An app's page needs a
new script, two signatures grow a parameter, which only a call passing its
arguments by position notices, and `TagJoin` grows an entry, which only a `when`
over it notices. The rest compiles as it is and behaves
differently, under **Check**: text fields on a phone's browser, a drag across
steps, a sheet dragged by its content, the keyboard and a modal, Tab order,
large type, layout where it ran out of room, an overlay's first opening, the
page round the canvas on the web, and three redrawn icons.

### Replace the page's script

[The page's script](installing.md#the-pages-script) does two things now: it
calls Skia through JavaScript, which Safari on iOS 27.2 needs to draw at all,
and it keeps one Skia context for each canvas, which every browser resizes
faster with. An app that copied the 0.5.3 script into its `index.html`, or has
none, replaces it with the one on that page. Without it, Safari on iOS piles a
screen's controls into its top left corner after a while, and a resize throws
away Skia's caches at each step.

### Name the arguments after `icon` on a timeline

`TimelineItem` and `TimelineRowScope.item`, both of them, take `iconColour`,
defaulted, straight after `icon`. A call that names its arguments, as every call
in the docs does, needs nothing; one passing the arguments after `icon` by
position names them:

```diff
- TimelineItem(Modifier, ConnectorStyle.Solid, route, Color.Unspecified, true, false, Tabler.Outline.Bus, 16.dp) { +"Perth" }
+ TimelineItem(Modifier, ConnectorStyle.Solid, route, Color.Unspecified, true, false, Tabler.Outline.Bus, nodeSize = 16.dp) { +"Perth" }
```

It fails to compile rather than meaning something else.

### Give a `when` over `TagJoin` a branch for `Flow`

`TagJoin` has a third entry, `Flow`, which joins a group's parts to a point. A
`when` over a `TagJoin` with no `else` fails to compile until it says what a
flow is:

```diff
  val label = when (join) {
      TagJoin.Straight -> "Square"
      TagJoin.Diagonal -> "Slanted"
+     TagJoin.Flow -> "Arrows"
  }
```

`TagGroup` also takes `flow`, defaulted, after `shape`. Every call compiles as
it is.

### Check

- **A text field on a phone's browser.** The first tap opens the keyboard, a tap
  puts the caret where it landed, a double tap or a long press selects with the
  browser's handles and menu, and the space bar's trackpad no longer jumps to the
  start. An app that worked round any of those can take its way round out.
- **A drag across steps** takes the next step 4dp past the boundary rather than
  at it, in `SegmentedControl`, a `NavBar` or `NavRail` marker's drag,
  `IndexScroller`, `ThumbnailStrip` and an `EventCalendar` event moved or
  resized. A test that drags to a hair past a boundary and expects the next step
  goes a little further.
- **A sheet dragged by its content** snaps as it reaches a detent, as one dragged
  by its handle did. A test that records haptics hears it.
- **The keyboard and a modal.** A dialog or a modal sheet opened from the
  keyboard takes the focus at its first control, and Tab stays in it. A test
  that tabbed out of a dialog into the page, or expected nothing focused after
  opening one, changes. Give the opener its focus back from `onDismissRequest`:
  [Overlays](overlays.md#where-the-keyboard-goes).
- **Tab order.** There are new stops: a pressable `PageIndicator`, a sheet's
  `DragHandle` when the sheet has more than one size to open to, and a resizable
  pane scaffold's seam. A `CommandPalette`'s panel is no longer one. A tooltip
  opens as Tab reaches its control. A test that counted Tab presses, or read
  the tree with a tooltip's control focused, changes.
- **Large type.** A wheel's rows grow past 40dp once its line of text needs
  more, and a menu's rows take a second line past a font scale of 1.3. A test
  at large type that measured either changes.
- **Layout where it ran out of room.** A label with a line limit, in a slot or a
  chip, ends in an ellipsis rather than a hard cut. A `Dialog`'s buttons scroll
  with its content once they would take over half its room. A chart's legend at
  the start or the end goes under the plot when it is taller than the plot. A
  `TagGroup` too narrow for all of it shares the room among its parts. An
  `InputChip` is wider under a finger, by the difference between its 24dp remove
  button and the platform's minimum. A screenshot that caught any of those cut,
  overflowing or squeezed changes.
- **An overlay's first opening on the web.** A phone's browser draws an
  overlay's pieces once as the app appears, and a desktop's draws the commoner
  pieces once while it is idle and the reader is still. Nothing is drawn where
  it can be seen, and nothing changes on Android, iOS or the desktop.
- **The page round the canvas on the web.** `KontourTheme` sets the page's
  `html` and `body` background and its `theme-color` to the theme's background,
  in light and dark. An app whose `index.html` gave either a colour of its own
  sees the theme's instead, which is what shows behind a phone's bars.
- **Three redrawn icons.** Tabler 3.51.0 redraws `Tabler.Outline.Calendar` and
  `Tabler.Filled.Calendar` without the 1 on the page, and
  `Tabler.Outline.ShoppingCartCopy` as two pages rather than a tick. An app that
  uses them looks different, and its screenshots that show them change.

---

## 0.5.2 to 0.5.3

Back keeps working after a swipe is interrupted, and an app that went round
that can take its way round it out. A marquee can go back and forth, a
pressable can be an option, a toast can stay, the toast stack can be sent away
whole, and a sheet's list can scroll where it is. Four signatures grow a
parameter, which only a call passing its arguments by position notices. The
rest compiles as it is and behaves differently, under **Check**: a sheet that
changes its detents now goes to the new ones, a sheet's tick moves to where it
arrives, a timeline's rows animate, a swipe row, a moving sheet and the toast
stack answer gestures they did not, a popover or a menu may open on the other
side of its anchor, and a tooltip's icon moves out from under its words.

### Name the arguments after `draggable` on a `BottomSheet`

`BottomSheet` takes `scrollExpands`, defaulted, straight after `draggable`. A
call that names its arguments, as every call in the docs does, needs nothing;
one passing `fadeUnder` or anything after it by position names it:

```diff
- BottomSheet(sheet, Modifier, SheetPresentation.Edge, …, true, false) { … }
+ BottomSheet(sheet, Modifier, SheetPresentation.Edge, …, true, fadeUnder = false) { … }
```

It fails to compile rather than meaning something else. `ModalBottomSheet` is
unchanged.

### Name `interactionSource` on a `Modifier.pressable`

`Modifier.pressable` takes `selected`, defaulted, just before
`interactionSource`, the library's place for it. A call that names
`interactionSource` needs nothing; one that passes it by position, after
eleven others, names it:

```diff
- Modifier.pressable(open, shape, true, Role.Button, null, null, null, null, 1f, true, interactions)
+ Modifier.pressable(open, shape, true, Role.Button, null, null, null, null, 1f, true, interactionSource = interactions)
```

### Add two strings to a `Strings.from` bridge

`Strings` has `dismissAll` and `toastCount` at its end, so a `Strings(…)` built
by name or by position, or a `copy(…)`, needs nothing. An app that bridges its
own resources with `Strings.from` gets their English until it adds
`kontour_dismissAll` ("Dismiss all") and the plural `kontour_toastCount`
(`%1$s notification`, `%1$s notifications`); `docs/checks/export-strings.py` writes
them out with the rest.

### Rebuild a library that calls any of them

`Modifier.marquee` takes `travel`, defaulted and last, and
`ToastHostState.show` takes `dismissible`, defaulted and last: source compiles
as it is. But a library compiled against 0.5.2 that calls either of those,
`BottomSheet`, `Modifier.pressable` or builds a `Strings`, has to be compiled
again against 0.5.3 rather than having the jar swapped under it.

### Take out a way round back that did nothing

A swipe back that a dialog, menu or modal sheet cut short, or whose page was
closed mid-swipe, was never ended, and from then on every back in the app —
`pageBack()`, the edge, the system's — was dropped for the rest of the session.
An app that worked round it, by checking whether a back button's dispatch was
taken and going back itself when it was not, can drop that: the dispatch is
taken now. Left in, it does no harm, since it only acts when nothing took the
back.

### Take out what 0.5.3 does itself

Each of these was written round the library, and each is now the library's:

| Written round it | Now |
|---|---|
| A tick of its own as a sheet arrives at a detent, with the library's `Snap` taken out round the sheet | The sheet's own tick plays on arrival |
| Every sheet made with every detent it might ever need, because one assigned later was refused | Assign `detents`, or pass a new list to `rememberSheetState`, when it changes |
| A `LazyListScope` wrapper putting `animateItem` on a `timelineList`'s rows | The rows animate themselves; with both, they animate twice |
| A pressable of its own to say a drawn option is selected | `Modifier.pressable(selected = …)` |
| A drag of its own over a sheet's list so it scrolls where it is | `BottomSheet(scrollExpands = false)`, with the content's `padding` on the list |
| Every drag over the toast stack consumed to keep one toast up | `show(…, dismissible = false)` |
| The platform's overscroll put back at the far end of a sheet's list | The library has done this since 0.5.1 |

### Check

- **A sheet whose detents change goes to the new ones.** `SheetState` read the
  detents it was made with for the whole of its life, so a `detents` assigned
  later, or a different list passed to `rememberSheetState` on a later
  composition, was ignored. It is taken now: a detent added is one the sheet
  can be dragged or animated to, and one taken away is one it can no longer
  rest at. A screen that passed a list that changed by accident — built afresh
  from state each composition, filtering out a detent it meant to keep —
  finds the sheet doing what the list says.
- **A sheet's tick comes as it arrives.** Dragged by hand, the `Snap` played
  half way between two detents; it plays within a few pixels of the one the
  sheet gets to, and a throw still ticks as it lands. A test that counted the
  tick at half way counts it later.
- **A `timelineList`'s and a `branchTimeline`'s rows animate** as stops come
  and go, keyed rows sliding into place as a `listSection`'s do, with no slide
  under reduced motion. Rows given no `key` move as before.
- **A swipe row in a bottom sheet takes a swipe that starts steep.** A thumb's
  swipe that turns sideways opens the row where the sheet used to move; a drag
  that stays up or down is still the sheet's or the list's. The same for a
  `WheelSelect`, a `DatePicker`'s and an `EventCalendar`'s page swipes and a
  `NavBar`'s marker.
- **A swipe across a sheet that is still moving goes to what is under it.** A
  finger on a sheet that is opening or landing caught it on a few pixels up or
  down; it now goes by the sheet's sixty degrees, so a carousel or a swipe row
  in it answers a flatter swipe, and the sheet carries on to its detent once
  the finger lifts. A test that dragged a moving sheet on a shallow slope finds
  the sheet no longer follows.
- **A popover or a menu can open on the other side of its anchor.** One that
  did not fit whole on the side asked for opened there anyway, bounded and
  scrolling, while the other side had room for all of it. It opens on the
  other side now. A screen that relied on it opening below, a screenshot of it
  included, finds it above where it would have been cut short. One that fits
  whole on neither side is as it was.
- **A tooltip's icon is beside its words**, where it was drawn over them, so a
  tooltip with an icon is wider by the icon and a small gap.
- **The front toast answers a long press.** Held still with another toast
  behind it that can be dismissed, it gathers the stack into one pill to be
  dragged away, and its action or close is not pressed as the finger lifts. A
  tap, a swipe and a drag that stops are as they were, and a toast on its own
  is held as it always was.
- **A swipe back cut short springs back** rather than being left part of the
  way across, and a page closed in code as its swipe springs away goes alone,
  where it used to take the page under it as well.

---

## 0.5.1 to 0.5.2

A theme reaches every corner the library draws now, and the default theme draws
them all as it did. One property moves into composition. The rest still
compiles and looks or behaves differently, under **Check**: what a square or
compressed theme draws, where a coach mark tour's Back stands, how a text button
and a link answer a press, a scrollbar's thumb at the end of an overscrolling
list, and the event calendar's far jumps.

### Read `ActivityCalendarDefaults.CellShape` in a composable

It reads the theme's `extraSmall`, so it is composable. A call in a composable
needs nothing; one outside reads it in the composable and passes it in:

```diff
- private val cell = ActivityCalendarDefaults.CellShape
- @Composable fun Legend() { Box(Modifier.background(ink, cell)) }
+ @Composable fun Legend() { Box(Modifier.background(ink, ActivityCalendarDefaults.CellShape)) }
```

### Rebuild a library that builds a `Shapes` or calls `rememberCoachmarkTour`

`Shapes` gained two properties and `rememberCoachmarkTour` a parameter. Source
compiles as it is, but a library compiled against 0.5.1 that calls either has
to be compiled again against 0.5.2 rather than having the jar swapped under it.

### Check

- **A theme whose shapes are not the default** now reaches progress bars and
  rings, spinners, slider tracks, thumbs and ticks, scrollbar thumbs, page
  dots, timeline stops, gauge and meter thumbs, calendar dots, redacted text,
  checkboxes and key caps, the corners where grouped rows and buttons meet,
  and the line ends of rings, rails and charts. A theme that squared its scale
  and expected those to stay round sets `pillCap` back to `Dp.Infinity`, or
  passes `roundPills = true` to `squareShapes`.
- **A `kontourShapes` ladder below 10dp** takes `mark` down with it:
  `extraSmall = 6.dp` gives checkboxes a 2dp corner. Set `mark` with `copy` to
  keep another.
- **A focus ring round a square corner is square**, and so is a `Toolbar`'s
  corner round square buttons.
- **A `Meter` or a `Gauge` given `cap = StrokeCap.Butt`** has butt ends on its
  ticks too, and one given no `cap` takes the theme's `lineCap`.
- **A coach mark tour's Back follows its position**, at the start of the
  bubble's row, and Skip stands beside Next. A test that found Back by its
  place beside Next finds it after the position.
- **A pressed `TextButton` or `TextIconButton`** shows a ground behind its
  label for a moment after a tap, and a pressed or hovered link in a `Text` a
  ground behind its words. A screenshot taken just after a tap shows it. An
  app that styled its links' press with `TextLinkStyles(pressedStyle = …)` and
  a `background` keeps its own; `LinkDefaults.styles()` no longer sets one.
- **A scrollbar's thumb** on `Modifier.scrollbar` is shorter while its list is
  held past its end, on a platform that overscrolls.
- **`LocalOverscrollFactory` under `KontourTheme` is the platform's, wrapped.**
  Code that read it to check which effect it was, with `is`, sees the wrapper.
  An app that wants its own overscroll provides it above the theme to have it
  wrapped too, so its scrollbars give way, or below the theme to have it as it
  is.
- **The event calendar's month and year views slide** to a month or year far
  away rather than cutting there, in the time a step to the next one takes. A
  test that read the calendar the frame after a far jump waits for it to
  settle.

---

## 0.5.0 to 0.5.1

Most of this release is less work on a slow phone, which an app has nothing to
do for. What it changes is new parameters partway through others — a
timeline's `progressMotion` and `progressReversed`, and a time picker's
`infinite` — each of which a positional argument after it names, and some
things that look or behave differently and still compile, under **Check**.

### Name the argument after `progress` on a timeline

`Timeline`, `HorizontalTimeline`, `TimelineList`, `timelineList`,
`BranchTimeline` and `branchTimeline` take `progressMotion`, defaulted,
straight after `progress`, and all but the branch timelines `progressReversed`
after that. A call that names its arguments needs nothing. One that passes the
argument after `progress` by position names it:

```diff
- Timeline(Modifier, 1.5f, colours) { stops() }
+ Timeline(Modifier, 1.5f, colours = colours) { stops() }
```

It fails to compile rather than meaning something else.

`Modifier.marquee` takes `draggable`, defaulted and last, so a call to it
compiles as it is.

### Name the argument after `minuteStep` on a time picker

`TimePicker` and `DateTimePicker` take `infinite`, defaulted, straight after
`minuteStep`. A call that names its arguments needs nothing. One that passes
`now` after `minuteStep` by position names it:

```diff
- TimePicker(departAt, { departAt = it }, Modifier, true, 5, { clock.time() })
+ TimePicker(departAt, { departAt = it }, Modifier, true, 5, now = { clock.time() })
```

It fails to compile rather than meaning something else.

### Check

- **A time picker's wheels go round.** The hour and minute wheels of a
  `TimePicker` and a `DateTimePicker` wrap, as a clock does, and on a 12-hour
  clock the day period turns with the hour. Pass `infinite = false` for wheels
  that stop at their ends. A test that turned a wheel past its end to check
  that it stopped there now sees it go round.
- **A theme switch takes the controls with it.** A button, a switch, a field, a
  tab, a chip and the rest change their colours on the theme's frames rather
  than fading on their own for 150ms after it. A screenshot taken a few frames
  after a theme switch shows them in the new theme's colours. Their own
  changes, pressed or disabled or selected, fade as before.
- **Tooltips go at a press elsewhere**, and the press still lands where it was
  aimed; a press on the tooltip itself leaves it. A `Tooltip` the app shows is asked through `onDismissRequest`; one
  whose caller passes none stays until the app hides it, as before, so pass one
  to have it go. And a `Modifier.tooltip` on a button opens from a long press,
  which it never did by touch: a test that long-pressed a button expecting
  nothing but its own press now sees a tooltip, and no press.
- **Tooltips and coach marks open where they fit whole**, on the other side of
  the control, or beside it, before they scroll. A screenshot of a tooltip
  asked for on a side too small for it shows it on another side.
- **Lists in a sheet bounce past their end**, on iOS, and stretch on Android,
  where they stopped dead. At the top, pulling down still moves the sheet.
- **An `OverlayHost` measured for its intrinsic size** is as big as its page,
  whatever is open over it. An open dialog used to add its own size; a layout
  that read it, which no layout should, sees the page alone.
- **An overlay's content is composed once as it opens**, not a second time two
  frames later. A test that counted its compositions sees half as many.

---

## 0.4.6 to 0.5.0

From 0.4.5, nothing changes in 0.4.6 (see [below](#045-to-046)), so this
section is the whole of the way from either. Most of this release is new:
charts, in a module an app takes only if it wants them, document tabs, a list
row you type into, and more. What an app changes is short. The library's glyphs
are the theme's, so code that named one of `SystemIcons`' changes. Thirteen
components take the glyphs they draw, the stepped progress indicators take
`stepProgress` and `weights`, and the modal sheets `recedes`, partway through
their parameters, so an argument after one, passed by position, is named; each
fails to compile rather than meaning something else. One does not: `Table`'s
`narrowStickyColumns`, a Boolean after `stickyColumns`, where a positional
`striped` lands. `Strings`, `ComponentDefaults` and `CalendarEvent` have new
fields and parameters, each defaulted and last, and `Tooltip` one before its
content.

### `SystemIcons.Close` is `Theme.icons.close`

The library's own glyphs are read from the theme, so that an app can replace
them. Each is a property of a `SystemIcons`, in lower camel case, and
`DatePickerDefaults.TodayIcon` is one of them, `today`.

```diff
- IconButton(icon = SystemIcons.Close, contentDescription = "Close", onClick = close)
+ IconButton(icon = Theme.icons.close, contentDescription = "Close", onClick = close)
- DatePicker(…, todayIcon = DatePickerDefaults.TodayIcon)
+ DatePicker(…, todayIcon = Theme.icons.today)
```

Outside a composition, where `Theme` cannot be read (a list built at the top
of a file), `SystemIcons.Default.close` is Tabler's.

To use another icon set's glyphs throughout, give the theme a set:

```diff
- KontourTheme { App() }
+ KontourTheme(icons = SystemIcons(close = FontAwesome.Solid.Times)) { App() }
```

### Name the arguments after a new parameter

Each of these is defaulted, so a call that names its arguments needs nothing.
One that passes the arguments after it by position names them:

```diff
- Pagination(page, pageCount, { page = it }, Modifier, true, 2, "Back", "Next")
+ Pagination(page, pageCount, { page = it }, Modifier, true, 2, previousLabel = "Back", nextLabel = "Next")
```

`Pagination`'s labels come after `previousIcon` and `nextIcon` now. The same
for:

- `Select`'s, `MultiSelect`'s and `Combobox`'s arguments after `leadingIcon`,
  where `chevron` is new;
- `FileField`'s after `leadingIcon`, where `attachIcon` and `removeIcon` are;
- `Stepper`'s after `format`, where `decrementIcon` and `incrementIcon` are;
- `ToastHost`'s after `showDismiss`, where `dismissIcon` is;
- `TopBar`'s, `SheetHeader`'s, `SideSheet`'s and `ModalSideSheet`'s after
  `backLabel`, where `backIcon` is;
- `Table`'s after `onSortChange`, where `sortAscendingIcon` and
  `sortDescendingIcon` are;
- `StepProgress`'s and `CircularStepProgress`'s after `working`, where
  `stepProgress` is, and their `gap` after `weights`;
- `ModalBottomSheet`'s after `fadeUnder`, and `ModalSideSheet`'s after
  `paneTitle`, where `recedes` is.

Each fails to compile rather than meaning something else. Name the argument.
`EventCalendarDefaults.Header`'s `previousIcon`, `nextIcon` and `todayIcon`
come last, and `KeyValueList`'s `compact` just before its content, so a call
to either compiles as it is.

### `Table` has `narrowStickyColumns` after `stickyColumns`

Defaulted, so a call that names its arguments needs nothing. One that passed
the arguments after `stickyColumns` by position names them: the seventh place
is `narrowStickyColumns` now, and a `true` meant for `striped` still compiles,
and narrows the pinned columns instead of striping the rows.

```kotlin
// 0.4.5
Table(rows, Modifier, true, null, rememberTableState(), 1, true) { /* columns */ }

// 0.5.0
Table(rows, Modifier, true, null, rememberTableState(), 1, striped = true) { /* columns */ }
```

### Check

- **`Strings` built by position.** `labelledValue`, `selectAllRows`,
  `sortAscending`, `sortDescending`, `notSorted`, `showDay`, `moveLeft`,
  `moveRight`, `newTab`, `closeTab` and `moreOptions` are new and come last, so a
  `Strings(...)` with named arguments, or `copy(...)`, is untouched. An app that
  bridges its own resources with `Strings.from` gets their English until it adds
  `kontour_labelledValue` (`%1$s, %2$s`), `kontour_selectAllRows`,
  `kontour_sortAscending`, `kontour_sortDescending`, `kontour_notSorted`,
  `kontour_showDay`, `kontour_moveLeft`, `kontour_moveRight`,
  `kontour_newTab`, `kontour_closeTab` (`%1$s`) and `kontour_moreOptions`.
- **What a stat says.** Its supporting line and trend are joined with
  `Strings.sentences` rather than an English full stop. In English that is the
  same sentence; an app with its own `sentences` hears its own separator.
- **Fields that grew a glyph.** `SearchField` leads with a magnifier and ends
  with a clear button, `NavSearch` leads with the magnifier, `PasswordField` and
  `SecretField` have their reveal toggle, and `Accordion` and
  `ExpandingListItem` their chevron, without being given one: each was `null`,
  which drew nothing, and for `SearchField` and the password fields left out
  the control itself. Pass `null` to keep the old look.
- **A side sheet's back is a chevron**, `Theme.icons.chevronBack`, as a top
  bar's and a sheet header's are. It was the one arrow in the library.
- **A side sheet's corner is the panel's, 28dp**, where it was a sheet's 34.
  Pass `shape` for the old one.
- **A modal bottom sheet is wider on a wide window**, up to
  `ComponentDefaults.modalSheetMaxWidth`, 560dp, where it stopped at a
  `BottomSheet`'s 480. Give the theme's `componentDefaults` a
  `modalSheetMaxWidth` equal to its `sheetMaxWidth` for the old width.
- **A `Tooltip` given its content by position.** `style` comes before
  `content`, so a call that passed every argument by position, the content
  last inside the parentheses, no longer compiles; pass the content as the
  trailing lambda, or name it.

  What compiled against 0.4.5, and does not now:

  ```
  Tooltip(open, Modifier, OverlaySide.Top, OverlayAlignment.Centre, {}, { +"Recentre" })
  ```

  And in 0.5.0:

  ```kotlin
  Tooltip(open, Modifier, OverlaySide.Top, OverlayAlignment.Centre, {}) { +"Recentre" }
  ```

---

## 0.4.5 to 0.4.6

Nothing to change. Two crash fixes and nothing else: a list on
`rememberScrollbarListState()` leaving while it measured its rows, and a
`ListSection` in a lazy list. See the [changelog](changelog.md#046--21-october-2026).

---

## 0.4.4 to 0.4.5

The repository moves, and two things to rewrite — `PullToRefresh` takes its
list's scroll state, and `NavBarMarkerDrag` is `NavMarkerDrag` — which the
compiler finds. `Select`, `MultiSelect`, `Combobox`, `ListSection` and `Strings`
have new parameters, defaulted and last. A few things look or behave differently
enough to check.

### Before you start

- **Swap the repository.** 0.4.5 and the icons it is drawn with are on
  `https://maven.kontour.io`, Kontour's own Maven repository, which needs no
  token; they are not on GitHub Packages.

  ```diff
   // settings.gradle.kts
   dependencyResolutionManagement {
       repositories {
           google()
           mavenCentral()
  -        maven("https://maven.pkg.github.com/kontour-labs/ui") {
  -            credentials {
  -                username = providers.gradleProperty("gpr.user").orNull
  -                password = providers.gradleProperty("gpr.key").orNull
  -            }
  -            content { includeGroup("io.kontour") }
  -        }
  +        exclusiveContent {
  +            forRepository { maven("https://maven.kontour.io") }
  +            filter { includeGroup("io.kontour") }
  +        }
       }
   }
  ```

  Then the token can go: `gpr.user` and `gpr.key` from `~/.gradle/gradle.properties`,
  and the `KONTOUR_PACKAGES_*` secrets, or whatever CI passed the token as, from
  the workflows that resolve the app's dependencies.
- **Move all three modules at once**: `kontour = "0.4.5"`, and rebuild anything
  compiled against 0.4.4.

### `PullToRefresh` takes the list's scroll state

Hand it the state of the list it holds, which says whether the list is at its
top. `null` for content that does not scroll, or whose state cannot be had.

```diff
- PullToRefresh(refreshing, onRefresh, Modifier.weight(1f)) {
-     LazyColumn { … }
+ val rows = rememberLazyListState()
+ PullToRefresh(refreshing, onRefresh, rows, Modifier.weight(1f)) {
+     LazyColumn(state = rows) { … }
  }
```

### `NavBarMarkerDrag` is `NavMarkerDrag`

The rail, the modal rail and the tab bar take it too, and the navigation
suite's parameter is `markerDrag`, for the rail as well as the bar.

```diff
- NavBar(markerDrag = NavBarMarkerDrag.SelectWhileDragging) { … }
+ NavBar(markerDrag = NavMarkerDrag.SelectWhileDragging) { … }
- NavigationSuiteScaffold(…, barMarkerDrag = NavBarMarkerDrag.Off)
+ NavigationSuiteScaffold(…, markerDrag = NavMarkerDrag.Off)
```

### Check

- **A floating bottom sheet's foot.** It now stands the sides' margin off the
  window's edge under a home indicator or a gesture handle, and its content is
  handed the rest of that strip as bottom padding. Content that takes the
  padding it is given — a list's `contentPadding` — keeps clear of the handle as
  before; content that ignored it, and relied on the old, higher margin, now
  reaches into the strip. Over three buttons or the keyboard the sheet stands a
  margin above them, where it sat on them.
- **List sections over something other than rows.** Their titles and footers
  now start at the content's edge. Pass `textInset = ListItemDefaults.ContentInset`
  to keep the old indent.
- **A date-time picker narrower than its wheels and calendar side by side**
  shows the calendar with a time row under it, whose pill opens the wheels in a
  popover, where it showed one half at a time under a segmented control. The
  popover needs an `OverlayHost` round the app, as a menu does; without one the
  pill shows the time and does nothing.
- **A rail, a modal rail or a tab bar whose destinations fit** now drags its
  marker, as a nav bar did. `markerDrag = NavMarkerDrag.Off` keeps it to taps.
- **A hero top bar that follows its list**, on iOS: put
  `Modifier.topBarCollapse(collapse)` on the list, ahead of its
  `verticalScroll`, for the bar to take the push past the list's end.
- **Content that reads a `Scaffold`'s padding in composition**, as
  `padding.calculateTopPadding()` in a composable's body rather than as a
  modifier or a `contentPadding`, sees a change a frame later than it did.

---

## 0.4.3 to 0.4.4

From 0.4.3 to 0.4.4, released on 11 October 2026. Three days and a schedule
join `CalendarView`, a date picker's day decorations become one
`DayDecoration`, a few arguments passed by position need naming, and anything
built against 0.4.3 has to be rebuilt. An event calendar's month and year
scroll rather than page, a bottom sheet moves only on a flick that is meant,
and several views look different enough to check.

### Before you start

- **Move all three modules at once**: `kontour = "0.4.4"`, and rebuild anything
  compiled against 0.4.3 — `EventCalendar`, `EventCalendarDefaults.Header`,
  `CalendarEvent`, `rememberEventCalendarState`, `ToastHost`, `SheetHeader`,
  `TimelineItem`, a timeline's `item` and `Strings` have new parameters.

### A `when` over `CalendarView` has two more branches

`CalendarView.ThreeDays` and `CalendarView.Schedule` are new, so a `when` that
names every view no longer compiles. Give each a branch, or put three days with
the day and the week:

```diff
  when (view) {
-     CalendarView.Day, CalendarView.Week -> showHours()
+     CalendarView.Day, CalendarView.ThreeDays, CalendarView.Week -> showHours()
      CalendarView.Month -> showMonth()
      CalendarView.Year -> showYear()
+     CalendarView.Schedule -> showList()
  }
```

`EventCalendarDefaults.Views` has both, three days between the day and the
week and the schedule last. To keep the calendar as it was, give it the views:
`EventCalendar(views = listOf(Day, Week, Month, Year))`.

### A date picker's days are decorated with one `DayDecoration`

`markerFor`, `containerColourFor` and `annotationFor`, and `DayAnnotation`, are
gone from `DatePicker`, `DateRangePicker`, `DateTimePicker` and `CalendarMonth`.
One `decorationFor` takes their place, giving a day a
[`DayDecoration`](components/calendar-month.md#daydecoration) with all three in it,
more than one dot, an icon, and the choice to keep its colours on a chosen day:

```diff
  DatePicker(
      value = date,
      onValueChange = { date = it },
-     markerFor = { day -> if (day in booked) trip else null },
-     containerColourFor = { day -> if (day in holidays) holiday else null },
-     annotationFor = { day -> fares[day]?.let { DayAnnotation(it.label, colour = cheap) } },
+     decorationFor = { day ->
+         DayDecoration(
+             dots = if (day in booked) listOf(trip) else emptyList(),
+             containerColour = if (day in holidays) holiday else Color.Unspecified,
+             text = fares[day]?.label,
+             textColour = cheap,
+         )
+     },
  )
```

A `DayAnnotation`'s `colour` is `textColour` now. A calendar given only dots, as
`markerFor` was, says `showDecorationLine = false`: without it the weeks are a
line taller to make room for text, as they were with `annotationFor`.

### A few arguments passed by position need naming

```diff
- TimelineItem(TimelineConnector.Solid, Modifier, false, 16.dp) { +"Left the depot" }
+ TimelineItem(TimelineConnector.Solid, Modifier, false, nodeSize = 16.dp) { +"Left the depot" }
```

The same for:

- a `TimelineItem`'s arguments after `loading`, where `icon` is new;
- a timeline `item`'s `connector` and after, also after a new `icon`;
- `ToastHost`'s `windowInsets`, after a new `countdown`;
- `SheetHeader`'s `actions`, after `onBack`, `backLabel` and `navigation`;
- `EventCalendar`'s `formats` and after, after `daysStyle`, `showTimedEvents`
  and `views`;
- the date pickers' and `CalendarMonth`'s arguments after `isDateSelectable`,
  where `decorationFor` and `showDecorationLine` take the place of three.

Each fails to compile rather than meaning something else. Name the argument.

### Check

- **An event calendar offers six views.** `EventCalendarDefaults.Views` has
  three days and the schedule, and a header too narrow for every view side by
  side offers them in a menu. Pass `views` to keep the four it had.
- **A decoration in the band of a range keeps its colours.** A day annotation
  between a range's ends took the band's ink; a decoration keeps its own there.
  On the range's ends, and on a chosen day, it still takes the fill's ink unless
  `keepColours` is set.
- **Today's ring is a circle inside a range**, not the width of the day.
- **An event calendar's month scrolls up and down** by the week, and holds six
  weeks whatever the month. A month's `visibleDates` covers the weeks on
  screen, which can be one more than the month's own. An app that loads events
  by `visibleDates` needs no change.
- **Overlapping events in the hours** are laid over each other when one starts
  below the other's title, rather than side by side.
- **Event titles** are in a slightly smaller type, and fade out where they are
  cut rather than ending in "…". A busy day's "+N" is a row of its own.
- **The edge arrow, carrying an event with a mouse,** is level with the pointer.
- **An event calendar's year scrolls up and down** through the years, and a
  screen reader reaches its months, not each of its days.
- **A toast's clock stops while a mouse rests on it.** A test that hovers a
  toast and waits for it to go needs to move the pointer away first.
- **A bottom sheet moves only on a flick that is meant**: once the finger has
  run about 48dp one way at 300dp/s or more, to the detent nearest where the
  throw carries it, and past the next detent only at 5000dp/s. A small quick
  flick that used to move it a detent now settles where it is nearest. A test
  that flicks a sheet a short way to move it needs a longer or faster flick.
- **A bottom sheet waits a little longer before a vertical drag is its own**,
  1.75 times the touch slop, and a swipe across a carousel, chips or a pager
  inside it is theirs up to about sixty degrees from across.
- **A modal bottom sheet put away by a gesture always calls
  `onDismissRequest`**, including after it was caught as it opened or settled,
  where before it could be put away without the call.
- **A floating bottom sheet's content widens with it** as it fills to the
  sides, and a part pinned to a sheet's foot has the content fade out 24dp above
  it rather than 16dp.
- **Swipe actions in a reorderable row** wait for the finger to go 24dp across,
  and a row held to pick up and let go where it was no longer also taps.

---

## 0.4.2 to 0.4.3

From 0.4.2 to 0.4.3, released on 8 October 2026. A sheet's `pinned { }` becomes a `part` with a `pin`, the
library is on Compose Multiplatform 1.12.1, a few arguments passed by position
need naming, and anything built against 0.4.2 has to be rebuilt. Several things
look or behave differently enough to check: badges, coach mark tours, swipe rows,
scrollbars beside an index, undismissable sheets, the time pickers' height, a
top bar's collapse and a `StateSwitcher`.

### Before you start

- **Move all three modules at once**: `kontour = "0.4.3"`.
- **Move Compose Multiplatform to 1.12.1**, from 1.12.0-rc01, and rebuild
  anything compiled against 0.4.2.

### A sheet's `pinned` is a pinned `part`

```diff
  BottomSheet(sheet) { padding ->
-     pinned { SearchField(query, placeholder = "Search stops") }
+     part(pin = SheetPartPin.Bottom) { SearchField(query, placeholder = "Search stops") }
      LazyColumn(contentPadding = padding) { stopRows() }
  }
```

`pinned(to = SheetPin.Top) { … }` is `part(pin = SheetPartPin.Top) { … }`. A
top part has no inset of its own, as the content has none: a `SheetHeader`
there insets itself; a part of your own that relied on the 16dp at its sides
and below takes `Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding)`
and a bottom padding itself. A bottom part keeps the inset.

```diff
- rememberSheetState(detents = listOf(SheetDetent.pinned(), SheetDetent.Half))
+ rememberSheetState(detents = listOf(SheetDetent.parts(), SheetDetent.Half))
```

`pinned(containerColour = Color.Transparent)`, which let the content show round
the part, is `fadeUnder = false` on the sheet. Another colour for the part's
ground is the part's own: a `Surface` round it.

A bottom part is at the foot of what the sheet shows on every frame, a drag
included, as the 0.4.2 part was. The content now fades out under it the way it
does under a floating navigation bar, rather than stopping at a band of the
sheet's colour.

### Arguments passed by position

```diff
- DatePicker(date, { date = it }, Modifier, true, today, { true }, marks, back, on)
+ DatePicker(date, { date = it }, Modifier, true, today, { true }, marks, previousIcon = back, nextIcon = on)
```

The same for:

- `DateRangePicker`'s, `DateTimePicker`'s and `CalendarMonth`'s arguments after
  `markerFor`;
- `TimePicker`'s `formats` and `DateTimePicker`'s `navigation` after
  `minuteStep`, where `now` is new;
- `DateField`'s `style` and `formats` after `placeholder`, and `TimeField`'s and
  `DateTimeField`'s `formats` after `label`;
- a sheet's `dragHandle` after `draggable`;
- a select's `interactionSource` after `otherLabel`;
- `Modifier.coachmark`'s `priority` after `alignment`, and
  `Modifier.coachmarkStep`'s `enabled` after `shape`, where `tone` is new.

Each fails to compile rather than meaning something else. Name the argument.

### Check: badges

A [`BadgedBox`](components/badge.md) is exactly the size of what it badges, and
the badge hangs outside it. Layouts round a badged thing move by up to half a
badge, and screenshots change. A parent that clips — a `Surface`, an avatar
clipped to a circle — needs room for half a badge, or cuts it.

### Check: coach mark tours

A tour is not ended by a tap on the dim, Back or Escape; its own buttons end it.
`rememberCoachmarkTour(dismissible = true)` is 0.4.2's behaviour, and a test that
tapped outside to end a tour needs it, or a press on the tour's button. Between
steps a tour morphs by default; `transition = CoachmarkTransition.Fade`
crossfades.

### Check: swipe rows

A row showing its actions closes at a press anywhere else. A test that opened a
row and then pressed something else, expecting the row still open, sees it
closed.

### Check: a scrollbar beside an index

A list with an [`IndexScroller`](components/index-scroller.md) draws no
scrollbar while the index is there. A test that found the scrollbar there finds
nothing.

### Check: an undismissable sheet

A modal sheet with `dismissible = false` and one size has no drag handle. A test
that looked for the handle there finds none.

### Check: the time pickers

A `TimePicker` and a `DateTimePicker` have a Now button under their wheels, so
they and the field pickers that hold them are taller. `now = null` takes it
away.

### Check: a large or hero top bar

Let go part-way, it finishes the way the finger was going, not to the nearer
end. A test that let go of a bar moving and expected the nearer end may see
the other.

### Check: a `StateSwitcher` with several things in a state

They are laid out one under another, where they were drawn over each other. A
state that relied on that — a badge over a picture — wraps them in a `Box`.

---

## 0.4.1 to 0.4.2

From 0.4.1 to 0.4.2, released on 4 October 2026. A lambda literal compiles as
it did everywhere; a builder held in a variable, and a few arguments passed by
position, need a change. Several things look or behave differently enough to
check, and tests that find controls by role or by text should be run.

### Before you start

- **Move all three modules at once**: `kontour = "0.4.2"`.
- **Rebuild anything compiled against 0.4.1.** `ListGroup`, `KeyValueList`,
  `Stat`, `Gauge`, `Meter` and `Knob` are `inline` now, and `Dialog`, `NavBar`,
  `NavigationSuiteScaffold`, the four selection controls, `ComponentDefaults`
  and `Strings` gained parameters, so a library of your own built against 0.4.1
  fails when it calls one, until it is rebuilt.

### Builders are composable

The builders of `ListGroup`, `KeyValueList`, `Stat` and the readouts of
`Gauge`, `Meter` and `Knob` are `@Composable` now, so the theme's formats and
strings are read where a row or a figure is written. A lambda literal compiles
as before. A builder kept in a variable, or a function passed for one, has to be
composable too:

```diff
- val rows: ListGroupScope.() -> Unit = { item("Help") }
+ val rows: @Composable ListGroupScope.() -> Unit = { item("Help") }
  ListGroup(content = rows)

- fun KeyValueScope.fare(trip: Trip) = item("Fare", trip.fare)
+ @Composable fun KeyValueScope.fare(trip: Trip) = item("Fare", trip.fare)
```

What was worked out above the builder can move into it:

```diff
- val updated = Theme.formats.date(trip.updated)
- KeyValueList { item("Updated", updated) }
+ KeyValueList { item("Updated", Theme.formats.date(trip.updated)) }
```

### Parameters added partway through a list

**A call that names its arguments is unaffected.** One that passes a later
argument by position stops compiling at it, with a type mismatch; name it and it
compiles again. No call compiles to something different: each new parameter's
type differs from the argument that was in its place.

| Function | New parameters | A positional argument that now fails |
|---|---|---|
| `Checkbox`, `TriStateCheckbox`, `Switch`, `RadioButton` | `contentDescription`, after `enabled` | `interactionSource` |
| `Button`, `TextButton`, `SplitButton` | `contentDescription`, after `enabled` | `variant` (`colour` on `TextButton`), and those after it |
| `TextField` | `code`, after `trailing` | `variant`, and those after it |
| `TextArea` | `code`, after `lineLimits` | `variant`, and those after it |
| `NavBar` | `fadeUnder`, before `windowInsets` | `windowInsets`, and those after it |
| `NavigationSuiteScaffold` | `barFadeUnder`, after `railExpandedWidth` | `containerColour`, and those after it |

`Dialog`'s `actions` comes after `title`, before the content, which a call
passes as a trailing lambda; `ComponentDefaults`' `scrollbarTouchThickness` is
the last field, after every one before it.

### Check: a wide window without a `WindowSizeClassProvider`

`KontourTheme` reads the window size class from the window when nothing outside
it provides one. An app that left the provider out had a phone's layout
everywhere; on a tablet or a desktop window it now gets a rail and two panes. A
provider, or a class provided outright, is kept as it is.

### Check: a floating `NavBar`

It sits lower over iOS's home indicator and Android's gesture handle, and the
page fades out under it. A screen that measured its own room above the bar
should use the scaffold's padding, which comes down with it; `fadeUnder = false`
keeps the page as it was, and rims the capsule instead.

### Check: tests that find a select's options, or a search field

A `Select`'s and a `Combobox`'s options are radio buttons now, chosen or not, and
a `MultiSelect`'s say whether they are ticked. A test that found them as buttons
should find them by text, or as radio buttons. A `SearchField` is named by its
placeholder, and the placeholder is no longer a node of its own while it is that
name: find the field by its content description, or by `hasSetTextAction()`.

### Check: a fitted `Table` column

A column with neither `width` nor `weight` is measured against rows spread
through the data, not only the first fifty, and again when `items` is a new
list. It can come out wider than it was. One that must be a fixed width should
be given `width`.

### Check: a scrollbar under touch

A `Scrollbar` shows, thinner, while the content moves under a finger, and fades
after it stops, where it drew nothing before. While it is drawn, a finger on its
thumb drags it, and a press there is no longer the row's under it.
`alwaysVisible = false` was always the default and still is; it is touch that
changed.

### Check: a date picker given no arrows

A `DatePicker`, `DateRangePicker` or `DateTimePicker` called without
`previousIcon` and `nextIcon` has the library's chevrons either side of its
month, where it had no buttons. One that is meant to page only by a swipe
should pass `null` for both.

---

## 0.3 to 0.4

From 0.3.0 to 0.4.0, released on 3 October 2026. One parameter is replaced,
and a few things look or behave differently enough to check.

### Before you start

- **Move all three modules at once.** `ui`, `ui-nav3` and `haptics` are one
  version: in a version catalog, `kontour = "0.4.0"`. See
  [Installing](installing.md).
- **Rebuild anything compiled against 0.3.** Functions that took a new parameter
  changed their signature — a chip's content is a `ChipScope` now, `TopBar`
  takes an `image` and an `expandedHeight` for its `Hero` style, and `Strings`
  has four more words — and a library of your own built against 0.3
  fails when it calls one, until it is rebuilt. Source that calls them compiles
  as it was.

### `markerDraggable` is now `markerDrag`

`NavBar(markerDraggable: Boolean)` is replaced by
`markerDrag: NavBarMarkerDrag`, which also says when a drag chooses a
destination. On `NavigationSuiteScaffold` it is `barMarkerDrag`.

```diff
- NavBar(markerDraggable = false) { … }
+ NavBar(markerDrag = NavBarMarkerDrag.Off) { … }

- NavigationSuiteScaffold(…, barMarkerDraggable = false) { … }
+ NavigationSuiteScaffold(…, barMarkerDrag = NavBarMarkerDrag.Off) { … }
```

`markerDraggable = true`, the default, is `NavBarMarkerDrag.SelectOnRelease`,
and still the default. `NavBarMarkerDrag.SelectWhileDragging` is new: each
destination is chosen as the marker reaches it.

### Check: the nav bar with labels

A bar with `showLabels = true` is about 18dp shorter: a floating one is 64dp with
labels as without. The icon is 20dp, not 24. A screen that reserved room for the
bar by a fixed number has more than it needs.

### Check: disabled controls

A disabled switch's, slider's and range slider's thumbs, and a knob's face, are
the page's colour now, and a disabled knob is grey rather than its own colours
faded. A `Checkbox`, `RadioButton` or `Switch` in a disabled `SelectionRow` or
`ListItem` draws itself disabled without being told.

### Check: tall swipe rows

A swipe action on a row taller than 64dp is 64dp tall and centred, not as tall
as the row. Pass `maxActionHeight = Dp.Infinity` to keep the old look.

### Check: a gapless `StepProgress`

`StepProgress(gap = 0.dp)` draws one continuous bar now. It used to draw the
segments end to end, pinched at each join.

### Check: a sheet at full height

A sheet at `SheetDetent.Full`, or at `Expanded` with content taller than the
window, reaches the top of the window and draws under the status bar; its handle
and header stay below the bar. It used to stop 12dp short. A screenshot test of
a full sheet changes by that strip.

### Check: a back button shown by the back stack's size

A `TopBar(onBack = if (backStack.size > 1) … else null)` shows its button on the
root page while the page over it is swiped away: the stack holds both until the
gesture ends. Pass `onBack = pageBack()` instead.

### Check: a field with focus when a modal opens

A dialog or a modal sheet opening takes the focus off a text field on the page,
or in an overlay under it, and on a phone its keyboard goes. A screen that
opened a dialog to ask about what was being typed, and expected the field to
keep the focus, has to give it back when the dialog closes. A menu or a
combobox's list leaves the field it opened from focused, as before.

### Check: overlays in a container short of the window

A sheet, a side sheet, a dialog and a toast count only the part of each inset
that reaches their container, measured from the window's edge. One in a
container that already ends at the keyboard, or starts below the status bar, is
no longer padded by them again. A `windowInsets` of your own is read the same
way: `WindowInsets(bottom = 80.dp)` is 80dp from the window's bottom edge, and
counts for nothing in a container that ends 80dp above it.

---

## 0.2 to 0.3

From 0.2.2 to 0.3.0, released on 30 September 2026. One component is removed,
seven take new parameters, and a few behaviours changed that an app may have
been built around.

### Before you start

- **Move all three modules at once.** `ui`, `ui-nav3` and `haptics` are one
  version: in a version catalog, `kontour = "0.3.0"`. See
  [Installing](installing.md).
- **Rebuild anything compiled against 0.2.** Eight functions changed signature,
  listed below. A library of your own that calls one of them and was built
  against 0.2 fails when it runs, on every platform, until it is rebuilt against
  0.3.0.

### `SettingRow` is now `SelectionRow`

`SettingRow` is removed. `SelectionRow(onClick = …)` takes the same content:
`+"Theme"`, `leading {}`, and the current value in `trailing {}`. It is the same
silent `Role.Button`, and `onClick = null` still shows a value that cannot be
changed there.

```kotlin
// 0.2
SettingRow(onClick = { openThemes() }) {
    +"Theme"
    leading { +Tabler.Outline.Moon }
    trailing { +"Match system" }
}

// 0.3
SelectionRow(onClick = { openThemes() }, position = GroupPosition.Only) {
    +"Theme"
    leading { +Tabler.Outline.Moon }
    trailing { +"Match system" }
}
```

**One default differs.** `SettingRow` drew the sunken card on its own, with
`position = GroupPosition.Only`. `SelectionRow`'s `position` defaults to `null`,
which is a bare row. Pass `GroupPosition.Only` to keep the card, as above.

| 0.2 | 0.3 |
|---|---|
| `SettingRow(onClick = …) { … }` | `SelectionRow(onClick = …, position = GroupPosition.Only) { … }` |
| `SettingRow { … }`, a value that cannot be changed | `SelectionRow(onClick = null, position = GroupPosition.Only) { … }` |
| `SettingRow(position = p, onClick = …) { … }` | `SelectionRow(onClick = …, position = p) { … }` |
| A `SettingRow` with a `Switch` in it | `SelectionRow(selected, onSelectedChange, role = Role.Switch) { … }` |
| `setting(…)` in a `ListSection` | Unchanged |

See [`SelectionRow`](components/selection-row.md#a-row-that-opens-a-choice).

### Parameters added partway through a list

Seven functions have new parameters in the middle of their lists. **A call that
names its arguments is unaffected**, and that is how the library's own examples
are written. A call that passes a later argument by position stops compiling at
that argument, with a type mismatch. Name the argument and it compiles again. No
call compiles to something different: each new parameter's type differs from
the argument that used to be in its place.

| Function | New parameters | A positional argument that now fails |
|---|---|---|
| `PageIndicator` | `orientation`, after `style` | `activeColour`, and those after it |
| `SwipeActions` | `actionShape`, after `shape` | `actionWidth`, and those after it |
| `SwipeToDismiss` | `actionShape`, after `shape` | `fullSwipeConfirmation` |
| `SelectionRow(selected, onSelectedChange, role)` | `position`, after `enabled` | `interactionSource` |
| `NavBar` | `shape`, `itemWidth`, `marker` and `markerDraggable`, after `arrangement`; `action`, after `windowInsets` | `windowInsets` |
| `NavigationSuiteScaffold` | `barShape`, `barItemWidth`, `barMarker` and `barMarkerDraggable`, after `barStyle` | `showLabels`, and those after it |
| `TopBar` | `collapseState`, after `collapseProgress` | `windowInsets` |

### Check: a `Large` `TopBar` over a list

A `Large` bar now collapses by carrying its title into the bar, and the bar
shrinks as it goes. So a list laid out under the bar moves as it shrinks. A bar
driven by that list's own scroll, `collapseProgress(listState)`, then carries the
rows twice as far as the finger. Give the scroll to the bar instead:

```kotlin
// 0.2
val list = rememberLazyListState()
Column {
    TopBar(style = TopBarStyle.Large, collapseProgress = collapseProgress(list)) {
        +"Perth Underground"
    }
    LazyColumn(state = list) { stopRows() }
}

// 0.3
val collapse = rememberTopBarCollapseState()
Column(Modifier.nestedScroll(collapse.nestedScrollConnection)) {
    TopBar(style = TopBarStyle.Large, collapseState = collapse) {
        +"Perth Underground"
    }
    LazyColumn { stopRows() }
}
```

The bar takes the scroll until it has collapsed, and the list takes the rest. A
bar drawn *over* its list, rather than above it, does not change the list's
room, and keeps `collapseProgress(listState)`. See
[`TopBar`](components/top-bar.md#large-and-how-it-collapses).

### Check: the space round a sheet's content

The drag handle's 24dp band is the content's top padding, as it was, and a
`SheetHeader` under it no longer adds padding of its own, or its close button's
empty space, on top of it. Its title is 16dp higher than in 0.2. Beside it and
below it is the sheet's inset, `BottomSheetDefaults.ContentPadding`, 16dp.
Before, a collapsed header had 44dp above its title and 16dp beside it.

- **A header is 20dp shorter.** A peek set with `sheetPeekAnchor` follows on its
  own. A peek written as a number shows more of what is under the header.
- **A `SheetHeader` padded by its container is now padded twice.** Make it the
  first thing in the sheet's content, and pad what follows it instead, as below.
- **A header of your own** wants `BottomSheetDefaults.ContentPadding` at its
  sides and below, and nothing above: the handle's band is the space above it.

```kotlin
// 0.2: the column's padding reached the header too
ModalBottomSheet(visible = open, onDismissRequest = { open = false }) {
    Column(Modifier.padding(horizontal = Theme.spacing.md, vertical = Theme.spacing.sm)) {
        SheetHeader { +"Display settings" }
        DisplayControls()
    }
}

// 0.3: the header keeps the sheet's inset itself
ModalBottomSheet(visible = open, onDismissRequest = { open = false }) {
    SheetHeader { +"Display settings" }
    Column(Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding)) {
        DisplayControls()
    }
}
```

See [`SheetHeader`](components/sheet-header.md).

### Check: a sheet's width on a wide window

A bottom sheet is at most 480dp wide, from 640dp, which was half of a modest
desktop. To keep the old width everywhere:

```kotlin
KontourTheme(componentDefaults = ComponentDefaults(sheetMaxWidth = 640.dp)) { … }
```

### Check: swipe actions in a group

A row's actions are drawn in `actionShape`, a lone row's corners by default,
where before they took the row's `shape`. In a group, a middle row's actions
came out nearly square. If your rows have corners of their own, pass the same
shape as `actionShape`.

### Check: the nav bar

- **The destinations share the bar in equal cells**, and the marker is round the
  whole current destination, glyph and label, in the bar's shape. In 0.2 each
  destination was a circle with the marker behind its glyph. To keep that:
  `NavBar(itemWidth = NavBarItemWidth.Natural, marker = NavBarDefaults.glyphMarker())`,
  or `barItemWidth` and `barMarker` on `NavigationSuiteScaffold`.
- **The marker can be dragged** from destination to destination. The one under
  the finger when it lifts has its `onClick` run once, and a tap is still a tap.
  `markerDraggable = false` turns it off; on `NavigationSuiteScaffold`, it is
  `barMarkerDraggable = false`.
- **A tap on the bar's surface stays on the bar.** Before, a tap between
  destinations reached whatever was underneath.
- **A floating bar's ends match the gaps between its destinations.** A bar given
  its own `arrangement` keeps the old padding.
- **`NavigationSuiteScaffold`'s `action` sits beside a floating bar,** not
  inside it. A docked bar keeps it at the end.

### Check: something tapped through a surface

A `Surface` now stops a tap from reaching anything drawn *beneath* it, and the
bars also stop a press on their blank parts from reaching a clickable container
round them. That was always the intent, and fixes taps that went through a top
bar or a card. If a layout relied on the old behaviour — a decorative surface
drawn over a control and expected to let taps through — draw it under the
control instead, or make it a plain `Box` with `Modifier.background`.

### Nothing to do

These changed too, and ask nothing of an app:

- A `RangeSlider` takes a finger on each thumb.
- On Android, a back gesture finishes at the speed the finger let go at.
- A long press keeps working after the input switches between mouse, keyboard
  and touch.
- A trackpad or a mouse can make a full swipe on a `SwipeActions` row. It runs
  the row's outermost action, as a drag past the point of no return does. If
  that action deletes something, it already needed an undo.

---

## 0.1 to 0.2

0.1.0 was published by hand and never tagged, and nobody built on it. The guide
for that move is kept in the repository's history:
[Migrating, 0.1.0 to 0.2.0](https://github.com/kontour-labs/ui/blob/7717dec541b87a794769a49af4c0e14d9bff2c88/ui-docs/content/migrating.md).
It lists every rename, reorder and changed type.

0.2.1 and 0.2.2 broke nothing.
