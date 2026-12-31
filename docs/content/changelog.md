# Changelog

What changed in each release, newest first. One version covers both libraries: for
Compose, `io.kontour:ui`, `:ui-nav3`, `:ui-charts` and `:haptics`, and for Svelte,
from 0.6.0, `@kontour-labs/ui`, `ui-kit`, `ui-charts` and `haptics`. A line about only
one of them says which.

The library is before 1.0, and a release can break its API. When one does, the
break is listed under **Breaking** with what to write instead. There are no
deprecated aliases in between, so the compiler finds every call site. Changes
that still compile but look or behave differently are under **Changed**. Read
those rather than finding them on a device.

**Upgrading an app, as a person or an agent:**

1. Read every entry after the version the app is on, up to and including the one
   it is moving to.
2. Make each **Breaking** change. [Migrating](migrating.md) has each one as
   code, before and after.
3. Check each **Changed** line against the screens that use it.

The version an app is on is the `kontour` entry in its version catalog. See
[Installing](https://docs.kontour.io/ui/installing).

---

## Unreleased

On `main`, and in the next release.

### Fixed

- **A popover's arrow points at a small button by the window's edge.** It was kept past the
  whole curve of the panel's corner, 49dp in, and missed a button whose middle was nearer the
  end than that. It goes in to 19dp now, and meets the corner along its curve. Tooltips and
  coachmarks have the same arrow.
- **A popover's arrow is open to its panel at high contrast**, in Compose. The line round the
  arrow went across its base as well, and cut it off from the panel.
- **`fadingEdges` keeps its fade to the end of the scroll**, in Compose. In a lazy list or
  grid with padding after its content the fade had gone before that padding was reached. And
  in a grid whose last item was shorter than the one beside it, it went while that one was
  still cut off.
- **A mouse's wheel turned slowly turns a `WheelPicker`.** A notch that moved it less than half
  a row was undone each time, so one notch after another went nowhere: on a Mac or Linux
  in Compose, and in Chrome in Svelte. A turn that stops short of a row goes on to the next
  one now. A finger still settles it on the nearest.
- **A short `Tag` that can be pressed is easier to hit with a finger**, in Svelte. A press up
  to 8px to either side of it counts, as one just beside it does in Compose. Its size and the
  space round it are the same.

---

## 0.6.4 — 30 December 2026

Mostly sheets: a flick that opens one no longer scrolls its list, and the buttons at its top
are no longer cut off. Then what a mouse sees, the arrows of a row that scrolls and the hover
of a button among words, and in Svelte, parts that took their looks from what they were in.
Nothing in the API breaks.

### Added

- **`Modifier.sheetHeaderRoom()`, and `sheetHeaderRoom()` in Svelte**, for a list in a sheet
  that scrolls by itself and has a `SheetHeader` first. The header's buttons reach up into
  the drag handle's band, and the list cut the tops of them off when they were pressed or
  focused. The list starts 16dp further up with this. The title stays where it was, there is
  no more room above it, and nothing is drawn under the handle as it scrolls away. In
  Compose, give `scrollToItem` a `scrollOffset` of minus 16dp for a row to stop clear of the
  handle. What a Svelte sheet scrolls itself already had the room.

### Changed

- **A drag or a flick that opens a sheet scrolls nothing in it.** Once a gesture has moved a
  sheet, the rest of it and the throw are the sheet's, though the sheet is at its top before
  the finger lifts. They went on into the list, so a hard flick opened the sheet and had its
  list half way down as well. The next finger scrolls, and needn't wait for the sheet to land.
  In Svelte the browser scrolls the list for that one too.
- **A `Tag` or a `TagGroup` that is pressed is no wider than one that isn't**, in Compose, as
  in Svelte. On a touch screen it was laid out 48dp wide, so a short one, a route number in a
  title, had a gap on both sides. It still keeps 48dp from top to bottom, and a finger that
  lands beside it still presses it. A row of short ones is closer together: give it spacing.
- **`SheetHeader`'s title keeps 4dp from its buttons**, and not the 8dp of 0.6.3, which left
  too wide a gap after a back button. It still clears the shape a pressed or hovered button
  shows. With high contrast it is 12dp, as before.
- **A `TextButton`'s hover and press have room round the words**, and a `TextIconButton`'s
  round its glyph. The tint hugged the letters. It reaches 4dp further at the sides and 2dp
  above and below, or 4dp all round a glyph, and takes no more space, so nothing beside it
  moves. The focus ring goes round it.
- **`ScrollArrows`' arrows fade.** Each follows how far the row is from its end, over the last
  24dp, as `fadingEdges` does, and they come and go gently with the mouse. One with no more
  that way is gone at once, though it is still being clicked, and takes the rest of the clicks
  for a moment so that they don't open what it covered. A finger never brings them, even on a
  laptop with a mouse as well.

### Fixed

- **A `SheetHeader` that sticks to the top keeps the tops of its buttons**, in Svelte. Once
  the sheet had been scrolled they were cut off again, as if the header had scrolled away.
  What passes behind the header isn't seen above it either.
- **What takes another's place is still counted**, in Svelte. When one of these went as another
  came, as in a `PageTransition`, the one that went could take the new one off as well. A
  sheet cut off the top of its new `SheetHeader`'s buttons, a `Redacted` shut away the new
  part of it that was live, a new drop target took nothing, and a `NavGroup` lost its mark
  for the destination in it.
- **What is inside something keeps its own look**, in Svelte. A part that was told nothing took
  what was round it had been told. A `Tag` had the corners of the card, row or bubble it was
  in, a chip the card's edge, a `Table` a `ChatBubble`'s ground, a progress bar the track of a
  `Gauge`, and a group of rows the spacing of the group round it. A chip in the header of a
  row that opens didn't shrink when pressed.
- **A `TimelineList`'s and a `BranchTimeline`'s nodes are in the middle of their labels'
  first lines in any font**, in Svelte. They were placed by Outfit's proportions, and were up
  to a pixel and a half out in others.
- **A timeline's line stays a line while its page leaves**, in Svelte. In a `PageTransition`
  it took the page's width for its own, and was a solid block of its colour until the page
  had gone.

---

## 0.6.3 — 30 December 2026

**Fixes, and names that follow the library's own rules.** Ten names have changed, so an app
may have some to change too: [Migrating](migrating.md#062-to-063) has them in a table. The
fixes are to calendars, charts, sheets, timelines, the command palette and what a screen
reader hears. A Svelte app gets back the tone colours it lost in a production build. A
Compose app has to be compiled again.

### Breaking

- **`Motion.deliberate` is gone**, and Svelte's `--k-motion-duration-deliberate` with it.
  It was 600 milliseconds that no component used. If you did, write the number, or use
  `slow`, which is 400.
- **Ten names that didn't fit the rest of the library have changed**, in both libraries
  unless it says otherwise. [Migrating](migrating.md) has them in a table, with the code
  before and after:
  - `SwipeAction` and `SwipeToDismiss` take a `containerColour`, not a `background`.
  - `EventCalendar`'s `onDateClick` and `CalendarMonth`'s `onSelectedChange` are
    `onDayClick`, as on `ActivityCalendar`.
  - `MultiDatePicker` and `MultiDateField` have a `value`, not `values`, and the picker an
    `onValueChange`, as `MultiSelect` has.
  - A starting value says so: `initialRailExpanded`, and in Svelte
    `new SelectState({ initialExpanded })`.
  - `ActivityMark`'s `description` is `contentDescription`, and so is each decoration's of
    a Compose `Avatar`.
  - `pressable`'s `showsPress` is `showPress`.
  - A table's `selected` colour is `selectedContainer`, beside `selectedContent`.
  - `Stat` and `StateSwitcher` say `centre`, not `center`. This is Svelte only.
  - `RadioGroup` takes its `value` before its `options`. This is Compose only.
  - `Toolbar` and `VerticalToolbar` take a `PaddingValues` for their `contentPadding`. This
    is Compose only. Svelte's can differ from side to side now too: `"4px 12px"`.

### Added

- **`ScrollArrows`, for moving a row with a mouse.** Put it round a row that scrolls across,
  and an arrow stands at whichever end there is more past while the pointer is on it. The
  row can be dragged with the mouse too. Mark a picture that has words under it with
  `scrollArrowAnchor`, and the arrows are level with that. A finger, the keyboard and a
  screen reader meet none of it.
- **`CodeInput` takes a `shape`, `colours` and `metrics`**, as every other field does.
- **Defaults that were only written into a signature have names**, in Compose, so an app can
  say "twice the usual": `CodeInputDefaults.Length`, `BadgeDefaults.Max`,
  `AvatarGroupDefaults.Max`, `MarqueeDefaults.Iterations`, `SearchFieldDefaults.Debounce`,
  `FadingEdgesDefaults.FadeLength`, `EdgeVignetteDefaults.Height`,
  `RelativeTimeTextDefaults.ImminentThreshold`, `SpinnerDefaults.strokeWidth`,
  `AvatarDefaults.MaxCount`, `StepperDefaults.ValueRange`, `CardMaskDefaults.Groups`,
  `SheetDetentDefaults.PartsHeight`, and `SkeletonTextDefaults`' `Lines`, `LineHeight`,
  `LineSpacing` and `LastLineFraction`.
- **`BranchTimeline` takes a `nodeAlignment`**, as `TimelineList` does: `Centre` puts each
  node in the middle of its row, level with what is at the row's start.
- **Every parameter of a function in the Svelte packages is described**, where an editor
  shows it.
- **`joinSentences`** joins sentences into one announcement, with no second full stop after
  one that has its own. It is what `Strings.sentences` is made of, for an app that
  translates that itself.
- **`SupportingPaneScaffold` takes a `paneTitle`**, which a screen reader reads out as the
  supporting pane opens in a sheet. The sheet had no name, and no way to give it one. For
  Navigation 3 it is `supportingPane(paneTitle = "Filters")`.

### Changed

- **`CommandPalette` shows its commands' groups.** Commands next to each other with the
  same `group` are drawn as one, under its name. `group` was there before and did
  nothing, so check the order of your commands if you already give it: the palette keeps
  the order it is given, and a group in two places has two headings. Once something is
  typed there are no headings, and the closest commands come first as before.
- **`NavSearch`'s colours reach the field where it is typed in place**, as in an open
  rail. `containerColour` and `contentColour` coloured only the pill. Left out, both look
  as they did. In Compose their defaults are now `Color.Unspecified`. `contentColour` now
  also colours the pill's glyph and its placeholder, which stayed grey whatever you gave.

### Fixed

- **The list in a sheet scrolls while the sheet is still landing at its top.** Opened to full
  by a swipe on its list, a `BottomSheet` in Compose held a second swipe until it had quite
  settled, and in both libraries a second flick of a wheel or a trackpad did nothing. Pulled
  down before it lands, the sheet is still caught.
- **A `TopBar` or a `SheetHeader` drags the sheet it is in, wherever it is.** A mouse
  couldn't drag one by a `TopBar`, or by the ground of any other bar, and a finger on a
  header stuck to the top of a list only scrolled that list once it had moved. With the
  sheet at its top, a pull up on a header scrolls the list, as there is nowhere else to
  go. In Svelte, a browser no longer carries off a picture the sheet is being dragged by.
- **A modal sheet dragged right down and thrown back up stays open**, in Compose. Thrown by
  its handle, it was closed for being nearest the bottom as it was let go.
- **`transformGesture` moves with two fingers in the middle of a pinch or a twist**, where a
  trackpad reports it. That movement was dropped. A pinch straight after a scroll is
  heard at once too, where the Compose library left it to the browser to zoom the page.
  Moving with a trackpad outside a pinch still needs `scrollPans`, and the documentation
  of `pans` now says so.
- **One scroll moves a sheet one place, however long it lasts.** With a mouse's wheel or a
  trackpad, one of a little under half a second moved a `BottomSheet` or `ModalBottomSheet`
  one place and one of a little more moved it two, or went on into the list. Now the next
  place, or the list, takes another scroll: a pause, or a push that eases off and grows
  again. Two quick flicks are still two places, and a wheel's notches still add up.
- **A sheet with `scrollExpands` off can be lowered with a wheel or a trackpad.** Scrolling
  up from the top of its list lowers it one place, and never closes it. It could only be
  opened that way.
- **`SheetHeader`'s title keeps 8dp from its buttons**, as a `TopBar`'s does. The shape a
  button shows when it is hovered or pressed used to touch the title.
- **A `SheetHeader`'s buttons aren't cut off at the top** under a sheet's handle when they are
  hovered, pressed or focused, and can be pressed all the way up. The sheet is no taller.
  This is Svelte only.
- **A sheet opened from inside another sheet comes up from the bottom of the window**, and not
  from part of the way up. What is in any overlay now measures itself in the window from the
  start, wherever it is written. This is Svelte only.
- **A `Popover` over its anchor is in the right place from the first frame that what is in it
  changes height**, and so is a menu. It was drawn once from where it had been, and then
  jumped. This is Svelte only.
- **An open `Popover` or menu stays on its side while what is in it changes size**, and scrolls
  if that side runs out. One that grew used to jump over its anchor. It is placed again when
  the anchor, the window or the side you ask for changes, or when its side has almost no room.
- **Under reduced motion a short leg of a timeline still shows which way it goes.** With
  `TimelineMotion.Arrows`, a leg under 17dp, or one nearly travelled, had no arrow at all. It
  has one now.
- **What is wider than the window opens from its right edge in a right-to-left language**,
  where its words start.
- **A drag on a control that sets the size of type goes on under the finger.** Changing the
  font scale used to end the drag of a `SegmentedControl`, `Slider`, `Knob` or `Scrubber`,
  so a text size control stopped at the first size it came to. This is Compose only.
- **Enter in a `TextArea` that is in an `ImeChain` makes a new line.** It went to the next
  field, or submitted the form. This is Svelte only.
- **A `SelectionRow` with a half-ticked `TriStateCheckbox` is announced as mixed** before
  JavaScript has run, too. This is Svelte only.
- **`uppercaseLabels` reaches every label it does in Compose**: `Tag`, `TextButton`, a `TabBar`'s
  tabs and `NavExpandingSlot` ignored it. This is Svelte only.
- **A tone's colours are there in a production build.** This is Svelte only. A `Banner`,
  `Tag`, `TagGroupItem`, `ChipTag`, toast, `Span` with a `tone` or an `EventCalendar`'s
  events had none, unless the app also had a `Callout` or a coachmark. In development they
  were right. If you import `theme/tone.css` yourself to get round it, you can stop.
- **`IndexScroller`, and the seam between two panes, show the keyboard's focus** in an app
  that has no button. This is Svelte only, and for the same reason.
- **A screen reader can read through a date picker's month.** This is Svelte only. The
  calendar keeps weeks drawn above and below the ones on screen, and a screen reader was
  told of them all: "20 rows". In TalkBack, going on from the weekdays' names went to a
  week two months back, and took the calendar with it. Now it is told of the weeks on
  screen.
- **`Carousel` no longer cuts off what its pages draw above and below themselves**, such as
  a card's shadow or its focus ring. This is Svelte only. At the sides pages still go out
  of sight at the carousel's edge: give it a `contentPadding` for room there.
- **`CommandPalette` stops clear of the foot of a short window**, as it does of its sides.
  With a phone's keyboard up, a long list came down to touch it.
- **A `HorizontalTimeline` and a tooltip that scroll show a scrollbar.** This is Compose
  only: Svelte's did already. For a mouse, the timeline is a little taller where it
  scrolls, so that the bar isn't over its words.
- **A chart's `region` uses its style's `pattern` and `line`.** It took only the colour.
  A pattern hatches the region in its own colour, and a line is an edge round it. A
  `symbol` still does nothing, because a region has no points.
- **A chart's `region` or `rule` at a category the axis hasn't got is left out.** The region
  covered the whole chart, and a screen reader was told of both. One given a number that is
  `NaN`, such as the average of nothing, is left out too.
- **A half-ticked `TriStateCheckbox` in a `SelectionRow` is announced as one.** The row said
  "not ticked" over it. Pressing the row then asks for `true`, whatever its `selected` is.
- **A screen reader no longer hears two full stops** where a tooltip's title, a statistic's
  label or a chart's name ends in one of its own. A translated `sentenceSeparator` is the
  same. If you wrote a `sentences` of your own, make it of `joinSentences`.
- **`ContextMenuArea` has a "More options" button for a screen reader.** This is Svelte
  only: Compose had the action already. A screen reader can neither right-click nor hold,
  and wasn't told that there was a menu.
- **A row moved in a list with a header is read out by its place among the rows.** This is
  Compose only. The first row under a header was "2 of 7", and is "1 of 6". `itemCount`
  is counted as `index` is, header and all.
- **Alt with an arrow in a text field leaves the row it is in where it is.** This is
  Compose only. Away from a Mac, a field in a `ReorderableItem` let the keys go on to the
  row, which moved from under the typing.
- **A tap on an end of a `DateRangePicker`'s range no longer feels like a hold.** The tap
  starts a new range, and played the long press as the finger landed. Now an end has to
  be held to be felt.
- **A mouse that carries a row in a sheet leaves the sheet where it is.** This is Svelte
  only. A `ReorderableItem` dragged by the row itself, and anything else that is picked
  up with a mouse, took the sheet along with it.
- **A pinned `SheetPart` can take the place of another in one go.** This is Svelte only.
  With one in an `{#if}` and one in its `{:else}`, neither was drawn after a change.
- **A `TimelineRow` or `TimelineGroupRow` is no taller for a big node.** This is Svelte
  only, in Chromium. A short row with an icon or several nodes in it was up to 11px too
  tall.
- **`ActivityCalendar` no longer crashes with small days.** This is Compose only. With a
  `cellSize` under 9dp it threw `Cannot coerce value to an empty range`, whether or not
  its days had marks.
- **`ActivityCalendar`'s days keep the size they are given beside the weekdays' names.**
  This is Svelte only. Under about 12px the names made each day larger than its
  `cellSize`, and the days overlapped.
- **A mark's ring that has no room in a small day isn't drawn**, in both libraries. At 8
  pixels the first of two rings is drawn and the second isn't. In Svelte the second was a
  blob to one side. Its `contentDescription` is still said.

---

## 0.6.2 — 29 December 2026

**A Code Input, and rows reordered from the keyboard.** Both libraries also line up a
timeline's labels, start a new date range from a tap on an old one's end, and have Escape
clear a search before it closes anything. A Svelte app has nothing to change. A Compose
app has to be compiled again.

### Breaking

- **An app built with the Compose library has to be compiled again**, because of these. A
  call that names its arguments compiles as it is:
  - `TimelineList` and `timelineList` have a new parameter, `nodeAlignment`, defaulted.
  - `SystemIcons` has a new parameter, `notification`, defaulted and last.
  - `Strings` has three more, `rowPickedUp`, `rowPutDown` and `rowPutBack`, in the middle
    of its list. [Migrating](migrating.md) has what each says.

### Added

- **`CodeInput`**, in both libraries: a one-time code or a PIN, with a box for each
  character. It is one text field with the boxes drawn, so a paste, a backspace, a screen
  reader and the code a phone offers from a message work as they do in any field. `length`
  is how many boxes there are, six unless you say; `masked` hides the characters;
  `allowLetters` takes A to Z as well as digits; and `onComplete` is called each time the
  last box is filled. Spaces and dashes are dropped from what is pasted, and the boxes
  narrow to fit a small phone.
- **`ReorderableItem` can be reordered from a keyboard**, in both libraries. Alt (Option on
  a Mac) with Up or Down moves the row the focus is in by a place. With a `handleIcon`, the
  grip is a Tab stop: Space or Enter picks the row up, Up, Down, Home and End move it,
  Space or Enter puts it down and Escape puts it back. A row with nothing in it that takes
  the focus needs a `handleIcon`. Inside an `OverlayHost` each move is read out, "3 of 8",
  and so are a screen reader's Move up and Move down, which now also keep the row in view.
- **`TimelineList` can put its nodes in the middle of their rows.** `nodeAlignment` is
  `FirstLine` (`firstLine` in Svelte) as it was, beside the label, or `Centre` (`centre`),
  level with what is in the row's `leading`. A time there is centred on the whole row, so
  with a supporting line under the label it sat lower than its dot. The legs, the progress
  and a loading stop's spinner go with the node. `timelineList` in a `LazyColumn` has it too.
- **A bell in the icon sets**, `notification` in `SystemIcons` and in Svelte's `icons`.

### Changed

- **A held stack of toasts is a bell and a number**, in a pill no bigger than it has to be,
  where it was "3 notifications" in one as wide as the words. A screen reader still hears
  the words.
- **Tapping either end of a finished range starts a new one** in `DateRangePicker`. It did
  nothing you could see before: the tap was taken for a drag of that end that went nowhere.
  Dragging an end still moves it.
- **Escape clears a `SearchField` that has something in it**, and goes to whatever is round
  the field once it is empty. A `NavSearch` in a bar still shuts and keeps its words.

### Fixed

- **Labels in a `TimelineList` and a `BranchTimeline` start in one line beside their times.**
  Each row's `leading` was as wide as its own words, so the label after 08:12 and the one
  after 08:29 were 3px apart. They are all as wide as the widest now, with digits of one
  width. In a Compose `timelineList` or `branchTimeline`, inside a `LazyColumn`, only the
  digits are: times with different numbers of digits still differ there.
- **A `Pagination` keeps its width from page to page**, so its arrows stay under the
  pointer.
- **A `Switch` dragged past its end waits for the finger to come back.** Its thumb moved
  from the first pixel of the way back, with the finger still well outside it.
- **A `Rating`'s stars fill their `markSize`.** They were always an icon's medium size, so
  a larger rating was small stars a long way apart.
- **A `RangeSlider`'s focus ring is round the thumb that has the focus**, not the whole
  slider.
- **A `NavBar`'s names have room beside a search.** The widest was cut short, in both libraries.
- **A Svelte field with an error stays red while it has the focus**, as it does in Compose.
  Its edge and label went the focus's colour, just as the reader came to put it right.
- **Escape no longer goes back a page in Compose** in an app with no `OverlayHost`, or from
  a swipe-back container. It dismisses what is open, and nothing else.

---

## 0.6.1 — 26 December 2026

**Haptics on an iPhone's web, and Kotlin 2.5.0.** Both libraries can now be felt in Safari on
an iPhone. The Compose library is built with Kotlin 2.5.0, so an iOS or web app has to move
to it as well. No code has to change: the only additions to an API are Svelte's
`hapticPress` and `hapticSurface`.

### Breaking

- **An iOS or web app built with Compose needs Kotlin 2.5.0.** The Compose library is
  built with Kotlin 2.5.0 now, from 2.4.21, and an older Kotlin can't read it on those
  two. An Android or desktop app can stay on 2.4.20 or newer. Nothing in the API has
  changed. [Migrating](migrating.md) says what to move.

### Added

- **Haptics in Safari on an iPhone, in both libraries.** Safari has no Vibration API, but
  its own switch ticks under a finger, so kui puts a hidden one there. Pressing a control
  that has something to say gives one light tick, and so does each step of a drag.
  Every effect feels the same, a rumble plays nothing, and so does anything that
  happens with no finger down. No other browser changes.
  - In Compose the whole app is covered, from the second touch on, as long as the page
    round it doesn't scroll.
  - In Svelte the library's controls have it, and so does whatever your app plays from
    one of its buttons. For an element of your own there are `hapticPress` and
    `hapticSurface`, in `@kontour-labs/haptics`. Swipe actions, pull to
    refresh, carousels, wheels and a calendar's drags are still silent there, because
    a page can't be scrolled from a switch. So are long presses, `DragItem`,
    `DocumentTabs`' drags and a row that is reordered without its handle, and so are links
    and any button that submits a form or opens a popover by itself.

### Changed

- **A full Compose web app is a little smaller, and a tiny one is bigger.** Kotlin 2.5.0
  does both. The gallery's download is 38 KB less, compressed. An app with only a button
  in it is 30 KB more.

### Fixed

- **`Scrollbar` and `scrollbar()` in Svelte can be dragged with a finger in Safari on an
  iPhone.** While a page or a list glides, Safari tells it of no touch, so the first one
  only stopped it, and the bar had gone before a second. It now stays for 1.8 seconds
  there. The page's own bar also has as much room for a finger as a list's.
- **The documentation no longer says that Firefox on Android has haptics.** It has had
  none for years. On the web that leaves Chrome on Android, in both libraries.

---

## 0.6.0 — 24 December 2026

**A new name and a second library.** Kontour UI is now called **kui**. Only the name has
changed: the packages, `io.kontour:ui` and the rest, and the names in your code are the same.

**The second library is kui for Svelte.** The same design system as real HTML
elements, for SvelteKit, on npm as `@kontour-labs/ui`, `@kontour-labs/ui-kit`,
`@kontour-labs/ui-charts` and `@kontour-labs/haptics`. It has the components, tokens and
strings the Compose library has, under the same names, apart from what only one platform
can do. From here on, nothing is added to one without the other. To start, see
[Installing](https://docs.kontour.io/ui/installing) with the site's switch on Svelte.

Compose still runs on the web and is still supported there. **For a web app, we
recommend the Svelte library.** Its pages are HTML, so they are there before any script
runs, and a browser's own search, zoom, translation and screen reader work on them. It
is also far smaller.

For Compose there is one thing new in the API, and nothing to change:

- **`Modifier.transformGesture`** has `scrollPans`, off by default, which has a trackpad's
  two-finger scroll, or a mouse's wheel, move the content as two fingers on a screen do.
  It is for a map or a canvas that has the window to itself. The Svelte library's
  `transformGesture` has it too.

It also has these fixes, most of them found in making the second library:

- **`Chart` and `Sparkline`**: a line's value with a gap on either side of it, or the
  only one it has, is drawn as a dot. It wasn't drawn at all.
- **`Chart`**: a `rule`'s icon and tone stay on its pin while the chart moves to new
  data. For as long as the move took, the pin had its label in the axis's colour.
- **`ColourPicker`**: the colours end where the marker does. The marker stops short
  of the edge, to share the corner's centre, and the colours ran on past it, so at
  an end it stood on a colour that wasn't the one it had chosen. They now hold
  steady from there to the edge, in the area and both tracks.
- **`Meter`**: a vertical meter keeps the width of the widest number it has shown,
  and its figures are tabular, so it no longer shifts about as the number changes.
- **`Slider` and `RangeSlider`**: a thumb flicked into the end of its track is
  squashed as soon as it gets there. It went on growing against the end first.
- **`Stepper`**: with `animateValue`, the room kept for the value is measured as the
  rolling digits are drawn, so the buttons stay where they are.
- **`SwipeActions`**: the focus ring on an action is drawn in from the button's edge.
  It is in the action's own content colour, and at the edge a white one couldn't be
  told from a white page.
- **Date pickers**: the today button brings today back when its week has been scrolled
  off with its month still in the header. It did nothing there.
  `CalendarNavigationState.jumpTo` does the same for any date in the month on show.
  The days of the months either side are a little stronger, so that they can be read.
- **`Carousel`**: a quick flick turns the page however short it is. One that hadn't
  covered a quarter of the page slid back. A mouse's drag turns it at the same quarter
  a finger's does, or with a flick, where it had to go past the middle.
- **`Modifier.transformGesture`**: of two nodes one inside the other, fingers and a
  scroll with Ctrl held go to the inner one, as a trackpad's pinch did. The outer one
  took them. In a browser, a notch of a mouse's wheel with Ctrl held zooms by about a
  fifth, as it does elsewhere, where it was nearly three times.
- **`Scrollbar`**, as a component, is as thick as its `thickness` says: 6dp, and 10dp
  under a pointer, as `Modifier.scrollbar` always was. Its margins squeezed the thumb
  to 2dp whatever it was given. The bar is 8dp wider for it, over what it is beside.
- **`RangeSlider`**: a press moves the nearer thumb to it at once, as a `Slider`'s does.
  It chose a thumb and left it where it was until the finger moved or lifted.
- **`SegmentedControl`, `NavBar`, `NavRail` and `TabBar`**: a thumb or a marker dragged
  past the end waits there until the finger is level with it again, as a slider's does.
  It set off as soon as the finger turned round.
- **`WheelPicker`**: the chosen row stays on its band where the wheel has less room
  than it asks for.
- **`Table`**: the arrow of a sorted column keeps its size in a narrow one, over the
  cell's padding. It was squashed into what room the title left.
- **`ReorderableItem`**: a row held against a taller one changes places with it once.
  They traded places over and over for as long as it was held there.
- **`ReorderableItem`**: a screen reader's Move up and Move down never go to a header's
  or a footer's place, as a drag doesn't. The first row under a header was offered a way
  up, and `onMove` was given a place that isn't in the collection, which could crash an
  app. A row whose neighbour is off the screen scrolls it in first.
- **Cursors**: `ColourPicker` has them, a crosshair over the area and a hand to grab
  its tracks with, and a `Switch`, a `SegmentedControl` and a `PageIndicator` show
  a closed hand while they are dragged.
- **`PullToRefresh`**: with `pullsWithMouse` on, a wheel or a trackpad scrolled up from
  the top of the list pulls it too. A scroll that began further down still stops at the
  top.
- **`SwipeActions`**: a trackpad's swipe can be taken back past the point of no return,
  by scrolling the other way, even with the row pushed as far as the edge. It ran the
  action as it passed the point. It is now let go of when the fingers lift, or once it
  has stopped for a moment.
- **`SwipeActions`**: once a full swipe shows its tick, it is taken, and nothing pulls the
  row back. Swiped back and forth over the point of no return, a row kept starting the
  tick and undoing it. Until the tick shows, it can still be taken back.
- **`SwipeActions`**: a trackpad's flick in a browser or on a Mac moves the row up to
  72dp an event, and not 24dp, so it goes as fast as it is flicked. A click of a wheel
  moves it as far as before.
- **`SwipeActions`**: a row taken on its way home from a full swipe and swiped again runs
  its action again. It stayed at the edge.
- **`SwipeActions`**: a trackpad that pans, an iPad's or an Android tablet's, moves a row
  the way it moves a list. It moved it the other way.
- **`sharedBounds`**: the container is solid all the way across. Its two halves crossed,
  each half gone, and the page showed through. What is in it is held to its top and not
  its middle, so words no longer slide through a title on the way, and one that is
  getting smaller has its foot brought up with it.
- **`ConfirmHostState.confirm`**: a second question asked while the first is up waits
  for it to be answered and to leave. It took the first's place in the same dialog,
  under a finger that might have been on its way to answer it, and the first was
  answered no.
- **`OverlayQueue`**: what it is showing stays until it is dismissed. A dialog or a
  sheet shown from the queue suspended the queue, which closed it as it opened. Nothing
  new is shown while something else is up, as before.
- **`Scrubber`**: moved by a screen reader while it was still travelling to a tap, it
  is drawn at the value again. It stayed where it had stopped.
- **`DragHandle`**: an arrow key pressed while the sheet is still moving is a step from
  where it is going. Up and then Down quickly left it a place too low.
- **`Pagination`**: the last arrow keeps its width in a row that only just fits. The
  arrows were counted as page numbers, which are narrower.
- **`FabMenu`**: a long label is cut short in the room beside its button, and no longer
  covers the button.
- **`CommandPalette`**: commands taken away while it is open leave the highlight on the
  last of what is left. No row had it, and Enter ran nothing.
- **`Tooltip`**: a card asked for beside its anchor, where there is little room, opens on
  the other side if that has more. It was wrapped into what there was.
- **`IconToggleButton`** with a `strikethrough`: the slash has a gap on each side on
  every button. On one with no ground of its own it ran straight into the glyph.
- **`BottomSheet` and `ModalBottomSheet`**: a mouse's wheel or a trackpad moves the
  sheet before it scrolls what is in it, a size for each gesture. Down opens it, and
  scrolls the list once it is as far up as it goes. Up from the top of the list lowers
  it, but never closes it. The list used to scroll first, with the sheet opening only at
  its end, which `scrollExpands` turned off still does. See
  [Sheets](https://docs.kontour.io/ui/components/sheets).
- **Haptics**: a long press isn't cut short by a tick straight after it.
- **Accessibility**: a menu item and a command say their `shortcut`, and a `Combobox`
  says when nothing matches.
- **This site** is a new one, for both libraries. A switch chooses Compose or
  Svelte, and every page has the Svelte components running on it. Each page has an
  address of its own, `/ui/components/button`, and the old ones with a `#` still
  arrive. The Compose gallery is at `/ui/gallery` and loads when it is opened.
  There is full-text search, a list of what is on each page, and links to headings.
  `llms.txt` and the Markdown pages are where they were, and cover both.

---

## 0.5.19 — 21 December 2026

Two fixes found in an app, for a sheet with a `Top` floating control: a drag
on its content follows the finger, and the content no longer moves against
the sheet as the control's room opens.

### Fixed

- **A sheet's content no longer moves against the sheet as a `Top` control's
  room grows.** Over the last stretch of the sheet's way up, the content is
  held under the status bar while the sheet's edge goes on under it, and the
  room grew over that same stretch. A fling to the top pushed a page's header
  down while the sheet rose, and a drag down from the top lifted it, by the
  room's height. Now the room grows as fast as the content's top would rise
  without it: the content comes up with the sheet and stands still while the
  room opens and the control slides in.
- **A drag on a sheet's content follows the finger through a `Top` control's
  room, with a peek.** A peek measured from a `sheetPeekAnchor()` left out
  all of the room, as if it were always above the content, but since 0.5.17 a
  page can take it with `floatingControlsRoom()`, and an anchor beside that
  page has none above it. The peek changed with every pixel of the room, the
  sheet's anchors with it, and a drag down from the top was put back to the
  top on every frame: the sheet twitched under the finger instead of
  following it. Now a peek leaves out only the room above its anchor.

---

## 0.5.18 — 21 December 2026

A fix found in an app: a sheet's `Top` control stays put over content that
fits.

### Fixed

- **A sheet's `Top` control no longer bounces over content that fits.** At
  full height its room collapsed under any scroll up, whether the content
  could scroll or not: the last of a fling that lifted the sheet to its top
  took the room, and the page and its status jumped up into it, and a touch
  drifting up at the top nudged everything up and back. Now the first scroll
  up of a gesture goes to the content, and the room collapses only once the
  content has scrolled.

---

## 0.5.17 — 20 December 2026

The room a sheet's `Top` floating control makes can belong to one page in the
sheet, so pages without a control at the top stay put as one with it comes and
goes.

### Added

- `Modifier.floatingControlsRoom()`: a page in a sheet takes the room a
  `FloatingControlPlacement.Top` control makes as its own top padding, so the
  room comes and goes with the page. The room was one space above all of the
  sheet's content, so in a push, a pop or a predictive back between a page
  with a control at the top and one without, the page without moved down as
  the control came in and up as it left. While any layout in the sheet takes
  the room, the sheet takes none itself.

---

## 0.5.16 — 20 December 2026

A sheet's `Top` floating control scrolls with its content now, as the first
thing in it, and can be told to stay where it was.

### Added

- `FloatingControlPlacement.top(scrolls)`: `top(scrolls = false)` keeps a
  `Top` control in the top of the sheet while the content scrolls under it,
  as every one did before.

### Changed

- **A `FloatingControlPlacement.Top` control scrolls with the sheet's
  content.** It stayed in the top of the sheet while the content scrolled
  under it, so a trip's status sat over the page with the trip's own header
  gone from under it. Now, once it is in, its room collapses under the
  content's scroll before the content moves, as a collapsing top bar does, and
  the control goes up with it, cut off under the handle, and out of the reading
  order once it is out of sight. Scrolled back to the top, it comes back before
  a drag moves the sheet. `FloatingControlPlacement.top(scrolls = false)` keeps
  it where it was.

---

## 0.5.15 — 19 December 2026

Two fixes found in an app. A sheet's content now always moves down for a
control going into its top. A menu closing as its page goes now leaves from
where it was, not from the window's corner. Nothing in the API changed.

### Fixed

- **A sheet's content always moves down for a control going into its top.**
  On Android, about one open in two, a `FloatingControlPlacement.Top` control
  that arrived after the sheet was up went into the top of the sheet at full
  height, but the content stayed where it was, under the control. Dragging
  the sheet down from there was hard, because it was thrown back to the top
  on every other frame. The sheet now measures its content again whenever the
  control's room changes. Seen where the controls arrive with a page shown in
  a sheet that is already up.
- **A menu closing as its page goes leaves from where it was.** Choosing an
  item that opens another page closed the menu as the old page went with the
  navigation's transition. That transition clips the page, and the menu
  jumped to the top left of the window to leave from there. An anchor
  clipped entirely out of sight now keeps the last place it was seen, for
  `DropdownMenu`, and for tooltips, popovers and anything else anchored with
  `Modifier.anchorBounds`.

---

## 0.5.14 — 18 December 2026

A sheet's floating controls that know where to go when it is full, and a
timeline to drag through. Where a sheet at full height would carry its
controls off the screen, `Modifier.atFullHeight` takes a group into the top of
the sheet, to its foot, or beside it on a wide screen. `Scrubber` scrolls a
recorded day under a still playhead, slowing as it is pulled up and, where an
app asks, going faster pulled down. On the web, text is in its own face from
the first frame.
[Migrating](migrating.md#0513-to-0514) has the break, and the new strings.

### Breaking

[Migrating](migrating.md#0513-to-0514) has the before and after.

- **`BottomSheet`'s `floatingControls` runs in a `FloatingControlsScope`**,
  not a bare `RowScope`. The scope is still a `RowScope`, so the slot's code
  compiles as it is. A slot kept in a value of its own type,
  `RowScope.() -> Unit`, takes the new type. A library of your own built
  against 0.5.13 is rebuilt against 0.5.14.

### Added

- **Floating controls that move when the sheet is full.** Where a sheet's
  floating controls would go off the top of the screen, `Modifier.atFullHeight`
  on a group of them says where that group goes instead, with a
  `FloatingControlPlacement`: into the top of the sheet (`Top`), sliding down a
  little, to the foot of the sheet above its content (`Bottom`), coming up from
  the bottom of the screen as it leaves the top, or beside the sheet where the
  screen has room (`beside()`), as map apps dock their controls on a tablet.
  `beside` also says where the group goes on a phone. A group with
  no placement rides off as before. `Top` and `Bottom` move with the sheet over
  the last of its way up, under a finger or on its own curve, and stop when it
  does, and so does `beside`, which stops at the top of the safe area before it
  goes along a belt, out of the side and down it, the control nearest the
  side first and at the foot, none ever over another. `ControlGroup` gives
  each of a group's buttons its own placement, so beside the sheet they stand
  one under another. The sheet makes room for what comes into it, screen readers keep
  reading the controls first, and under reduced motion the moves are fades. See
  [Bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet).
- **`Scrubber`: a timeline a person drags through.** A bar of coloured
  `ScrubberSegment`s with tick lines and a playhead, for scrubbing a recorded
  day, a track or a replay. It scrolls under a still playhead by default, a
  quarter of the range across, and moves as the library's scrollers do:
  thrown, it carries on with the platform's fling, and it fades into an edge
  it goes on past. `visibleSpan = null` fits the whole range instead, and moves
  as a slider does. With `steps` the value lands on a step, and the playhead
  settles onto it on the slider's spring when let go, or a throw lands on one.
  Page keys and the screen reader's actions move a segment at a time, and it
  ticks as the playhead crosses one. A drag pulled up off the band slows to
  half, a quarter and a tenth, the timeline zooming in round the playhead by
  as much, its bars standing taller and finer ticks coming in between its
  own, with a label and a click at each speed. `speeds` takes an app's own
  (`ScrubberSpeed`, `ScrubberSpeeds`), and pulled down, given
  `ScrubberDefaults.faster()`, it goes at twice and four times, the timeline
  zooming out. A mouse drags it as a finger does. See
  [Scrubber](https://docs.kontour.io/ui/components/scrubber).
- **`Strings.nextSegment` and `previousSegment`**, the scrubber's actions, and
  **`halfSpeedScrubbing`, `quarterSpeedScrubbing`, `fineScrubbing`,
  `doubleSpeedScrubbing` and `quadrupleSpeedScrubbing`**, its speeds, labelled
  as rates: *0.5×*, *0.25×*, *0.1×*, *2×* and *4×*. They are at the end of
  `Strings`, so a `Strings(…)` or a `copy(…)` compiles as it is; a
  `Strings.from` bridge has [seven keys to add](migrating.md#0513-to-0514).

### Changed

- **A slider, a range slider and a scrubber show the grab cursor**, open
  over them and closed while held, as a scrollbar's thumb does, where they
  showed the pointing hand a button shows; and a knob, which was open already,
  closes while it is turned. On the web and Android it is the platform's own
  grab; the desktop has none, and keeps the pointing hand.
- **A collapsed part whose place has scrolled away fades in at the top** as
  the sheet collapses to its parts, where it slid out from under the handle
  from above, from nowhere the reader had seen it. Where its place is still in
  view it is carried up from there as before.

### Fixed

- **On the web, text is in its own face from the first frame.** With nothing
  in the browser's cache, an app laid out and drew every word in the browser's
  fallback face, then measured it all again when Outfit arrived: text changed
  face and whole columns moved by a few pixels a couple of seconds after the
  page appeared, and a click aimed at a button as it moved missed. The
  outermost `KontourTheme` now holds its content until the bundled faces are
  in, Outfit's five weights and JetBrains Mono's two, which is a frame or two
  once they are cached. Nothing waits off the web, where they load at once.
- **A mouse's click on a button in a sheet is a click, though the mouse
  moved.** The sheet's drag took a mouse at an eighth of a dp of travel, and a
  click made with the mouse still moving goes further than that, so the sheet
  took it as a drag and the button saw a cancel. On the web every button, row
  and back arrow in a sheet needed the mouse stopped dead, or a second click.
  A press that something inside the sheet takes is now never the sheet's drag
  for a mouse, and a trackpad's click, which a browser reports as a mouse's,
  with it. A mouse still drags the sheet from its handle, its header's ground
  and anything that takes no click. A finger is unchanged.
- **A settling sheet no longer stands still while something it measures
  changes.** Foundation starts a running animation again on every new set of
  anchors, and the sheet handed it a new set whenever an input moved, though no
  anchor had: a peek header nudged a pixel a frame held a let-go sheet where it
  was until the nudging stopped, then it went the rest of the way at once.
- **`ColourPicker`'s marker at either end of a strip** sits in the middle of
  the strip's rounded end. It stopped as far in as its own rings reached, a
  little short of the end's centre, so the ring and the end didn't share a
  middle and the outer ring stood past the strip.
- **`ColourPicker`'s marker in the spectrum's area** keeps the rounded
  corner's distance from the edges, so in a corner it shares the corner's
  centre. The finger is read across the same inset square, so the marker stays
  under it and every colour is still in reach.

---

## 0.5.13 — 13 December 2026

Sheets that keep what they hold, and three things apps made for themselves. A
scroll a sheet's content makes for itself no longer moves or closes the sheet,
and changing `dragHandleFloats` while a sheet is up keeps its content's state.
`Text` shrinks a line to fit, `pressable` taps without a pressed look, the
theme's haptics level is there for an app's own haptics, and an app's own back
gesture moves a sheet as a modal's does.
[Migrating](migrating.md#0512-to-0513) has the break.

### Breaking

[Migrating](migrating.md#0512-to-0513) has the before and after.

- **`Text` has a new parameter**, `autoSize`, defaulted, after `minLines`. A
  call that names its arguments compiles as it is.
- **`Modifier.pressable` has a new parameter**, `showsPress`, defaulted, after
  `pressScale`. A call that names its arguments compiles as it is.

### Added

- **`SheetState.followBack` and `cancelBack`: a sheet that follows an app's
  own back gesture.** A `ModalBottomSheet` follows predictive back by itself; a
  `BottomSheet` now follows the app's back handler the same way, by its own
  offset, towards the detent back takes it to. Its top corners, its morph and
  what rides its edge follow too, where an app that moved the sheet with a
  `graphicsLayer` of its own kept them as they were: a sheet square at the top
  of the screen slid down square. `travel` says how far the whole gesture
  takes it, nearly all the way by default.
  [BottomSheet](https://docs.kontour.io/ui/components/bottom-sheet).

- **`Text(autoSize = …)` shrinks a line to fit its room.** Compose's own
  `TextAutoSize`, so `TextAutoSize.StepBased(minFontSize, maxFontSize,
  stepSize)` tries sizes from the largest down until the text fits; the rest
  of the style stays. For a figure in a fixed box, or a small window's title,
  without dropping to `BasicText` and losing the theme's colour and
  redaction. [Text](https://docs.kontour.io/ui/components/text).
- **`pressable(showsPress = false)`: a tap with no pressed look.** No wash,
  no shrink and no hover wash, and everything else `pressable` gives: the
  focus ring, the pointer, the role and the labels, the target and the long
  press. For a picture that opens or a card that closes, which an app made
  with a bare `clickable` and the rest put back by hand.
  [`Modifier.pressable`](https://docs.kontour.io/ui/components/modifier-pressable).
- **`LocalHapticsLevel`: the theme's haptics level, for an app's own
  haptics.** `KontourTheme`'s `hapticsLevel` filters the library's feedback, and
  a haptic the app plays itself never passed that filter or could read the
  level, so an app kept a copy. [Theming](https://docs.kontour.io/ui/theming).

### Fixed

- **A scroll the content makes for itself never moves the sheet.** What a
  list in a [`BottomSheet`](https://docs.kontour.io/ui/components/bottom-sheet) could not scroll of a
  `bringIntoView` went on to the sheet as a drag's would, and could close it:
  clicking a plan in a paywall on the web focused it, focus brought it into
  view, and the paywall shut. Compose hands that scroll on as user input, so
  the sheet now moves for its content only while a finger is on it. A
  keyboard's scroll is the content's alone too.
- **A sheet's content keeps its state when `dragHandleFloats` changes.**
  [`BottomSheet`](https://docs.kontour.io/ui/components/bottom-sheet) and `ModalBottomSheet` composed
  their content again from nothing whenever `dragHandleFloats` changed while
  the sheet was up, so everything it remembered was lost: saved values, scroll
  positions, a navigation's view models. An app that floats the handle only
  under a page with a picture rebuilt every page in the sheet each time one
  came or went. The content is now composed in one place in both modes, and
  each mode's layout is as it was.

---

## 0.5.12 — 12 December 2026

A sheet's content to its top edge, and a steadier drag. With
`dragHandleFloats` the handle floats over the content, so a hero's picture runs
to the sheet's edge and, at full height, under the status bar, with its back
button and title clear of both. And a stepped slider, a range slider and a
rating hold their step under a trembling finger.
[Migrating](migrating.md#0511-to-0512) has the break.

### Breaking

[Migrating](migrating.md#0511-to-0512) has the before and after.

- **`BottomSheet` and `ModalBottomSheet` have a new parameter**,
  `dragHandleFloats`, defaulted, after `dragHandle`. A call that names its
  arguments, or passes the content as a trailing lambda, compiles as it is.

### Added

- **`BottomSheet(dragHandleFloats = true)` and `ModalBottomSheet`'s: the
  content runs to the sheet's edge, under the handle.** The handle is drawn
  over the content rather than in a band above it, and at full height the
  content runs under the status bar too. It is told how far both reach in the
  top of its padding, so a list still starts below them, and a hero's picture
  can reach the sheet's edge.
- **`TopBarDefaults.windowInsets`, what a `TopBar` keeps clear of by
  default.** The status bar, as before, or in a sheet whose handle floats the
  handle's row and the part of the status bar the sheet is under, so a hero at
  the top of the sheet has its back button and title clear of both while its
  picture runs under them. A `SheetHeader` there keeps clear of them too.

### Fixed

- **A stepped `Slider`, a stepped `RangeSlider` and a `Rating` hold their
  step under a trembling finger.** Each rounded the finger to the nearest
  step with no give, so a finger wobbling a pixel or two at the halfway point
  between two steps flipped the value across it and back, and the caller's
  `onValueChange` heard every flip. The tick's rate floor hid most of the
  second ticks, but not when the flips came more than 80ms apart. A drag now
  keeps its step until the finger is 4dp past the halfway point, as the
  segmented control already did. A press still lands on the step nearest it.

---

## 0.5.11 — 12 December 2026

What the GTurbo app's mock-ups needed that the library didn't have: a picker
for several separate days, a word at the end of a wide rail's row, an icon in a
chart's event pin, "or" in a divider, and toasts that stand above a page's own
bar of buttons. And a mouse's wheel over a sheet opens it only past the end of
what it scrolled, and the icons are Tabler 3.57.0.
[Migrating](migrating.md#0510-to-0511) has the breaks.

### Breaking

[Migrating](migrating.md#0510-to-0511) has the before and after.

- **`NavScope.item` has a new parameter**, `trailing`, defaulted, after
  `badge` and before the label. A call that passes the label as a trailing
  lambda compiles as it is.
- **`ChartScope.rule` has two**, `icon` after `label` and `tone` after
  `style`. A call that names `style` compiles as it is; one that passes it
  fourth by position does not.
- **`HorizontalDivider` has a new parameter**, `label`, straight after
  `modifier`. A call that passes `thickness` second by position no longer
  compiles.
- **`FieldPicker` has a new parameter**, `done`, defaulted, after `modifier`.
  A call that passes the picker as a trailing lambda compiles as it is.

### Added

- **`MultiDatePicker`, for several separate days.** A `DatePicker`'s header,
  weeks and decorations, holding a set: a tap toggles a day, every chosen day
  is its own circle even beside another, and `maxSelected` stops the rest
  taking taps once it is reached. A line under the weeks says what is chosen,
  "2 days chosen: Mon 14 and Tue 15 Dec", and why no more can be, and a screen
  reader hears it after each tap. For a booking's "which days suit you?",
  where the days are alternatives and a range would read as a stay.
- **`MultiDateField`**, its closed form for a form, writing the days as a
  list and "and 2 more" when they don't fit on its line. Both write the days
  in the locale's own order and words, "Mon, Dec 14" in American English and
  "12月14日月" in Japanese, from its date patterns.
- **`FieldPicker(done = true)`** ends a phone's sheet in Done rather than a
  close button, for a picker that takes several taps and stays open between
  them.
- **`Theme.strings.daysChosen`, `noDaysChosen`, `upToDays` and `countMore`**,
  the words those say.
- **A word at the end of a rail's row.** `item(…, trailing = { Tag(…) })` is
  drawn at the end of the row in a rail wide enough for labels and in a
  group's menu, fading in with the label, and is read after it: "The Prado,
  Waiting". A bar or a collapsed rail leaves it out, so pair it with a `badge`
  dot where the state matters there.
- **An icon in a chart's event pin.** `rule(x = …, label = …, icon = …)` shows
  the icon in the pin instead of the label, for events a map beside the chart
  marks with the same glyphs; the label is still what a screen reader hears.
  `tone` colours a rule's line and pin in the theme's status colours.
- **A labelled divider.** `HorizontalDivider(label = "or")` sets the word in
  the middle of the rule, in `labelSmall` and `contentSubtle`, put in capitals
  by the style so a translation keeps its own case. A screen reader reads the
  word as it was passed, and the rules stay silent.
- **`Modifier.toastClearance()`**, for a foot pinned some other way than a
  scaffold's bottom bar, a sheet's footer or a pane's: a bottom toast stack
  stands above it as it does above a `NavBar`.

### Changed

- **The icons are Tabler 3.57.0**, from 3.54.0: `io.kontour:tabler-icons-outline` and `-filled`, which the library's own icons are drawn from.
- **A mouse's wheel over a sheet opens it only past the end of what it
  scrolled.** A turn of the wheel over a short list in a half-height sheet
  opened the sheet a detent, onto nothing, because the list's box runs below
  the screen however few rows it holds. A wheel now opens the sheet only when
  it carries on past the end of a list it has scrolled, or over content shorter
  than the sheet that the screen cuts off, as a form.
- **A bottom toast stands above a `Scaffold`'s `bottomBar`**, 8dp clear of it,
  as it does above a `NavBar`, or above the keyboard where that is higher. It
  landed on the bar's buttons before.

---

## 0.5.10 — 10 December 2026

Dragging and typing on the web, and a sheet that meets the top of the screen.
Rows carried along a scrolled list stay under the pointer, and a mouse can be
made to hold before it picks one up. A field in a browser no longer freezes the
page after a refused keystroke, and Paste, Cut and the caret work again on a
phone's browser. A bottom sheet resting on the screen's top edge squares its top
corners as it arrives. [Migrating](migrating.md#059-to-0510) has the one break
and what to check.

### Breaking

[Migrating](migrating.md#059-to-0510) has the before and after.

- **`dragItems` has a new parameter**, `start`, defaulted, after `contentType`
  and before the item's content, and **`ReorderableItem` has one**, `start`,
  defaulted, after `handleSide`: anything built against 0.5.9 recompiles, and
  every call that passes its content as a trailing lambda compiles as it is.

### Added

- **A mouse can be made to hold before it picks a row up.**
  `dragItems(state, start = DragStart.LongPress)` and
  `ReorderableItem(…, start = DragStart.LongPress)` wait for a hold from a
  mouse as well as a finger, as `Modifier.dragSource` could already be told
  to. For rows that are also clicked, a sidebar's, where a click with a little
  movement in it should never move one. A grip still picks up at once.
- **A reorderable list scrolls when a row is held near either end**, as a drop
  list does, so a row can be carried past the rows that were on the screen.

### Changed

- **A bottom sheet meets the top of the screen square.** Its top corners
  flatten over the last corner's height of its travel and are square once it
  reaches the top, so a sheet narrower than the window, on a tablet or a
  desktop, no longer shows the page through two notches either side of it.
  Only a sheet that comes to rest on the screen's top edge does it: one that
  stops short of it, or sits in a box lower down the screen, keeps its
  corners round. They follow the sheet, under a finger or a spring, and
  moving them composes nothing.
- **Squircle corners take less working out.** A corner with room on both its
  edges needs no trigonometry at all, and one that is clamped needs a sine
  and a cosine a side, where every corner took about eleven. The curve is the
  same to within a ten-thousandth of a pixel.

### Fixed

- **Typing in a browser no longer freezes the page.** Since Compose 1.13
  (Kontour 0.5.7) the browser edits the element a field types through
  itself, and an edit the field refused, a letter in a `NumberField` or a
  character past `limit`, stayed in that element unseen. Later keystrokes
  landed a character or two out, and once the caret was put past the
  element's end Compose threw inside its frame and the page stopped drawing:
  select all in a number field, type a letter and press → did it every time.
  `TextField` and every field built on it set the element back to the
  field's text after a refused edit, and a caret put past its end is kept
  inside it, so a field of an app's own costs a caret out rather than the
  page.
- **On a phone's browser, Paste and Cut from its menu work at the caret.**
  Since 0.5.7 a paste went in at the very start of the text, wherever the
  caret was, and a cut took nothing out.
- **On an iPhone or an iPad, a tap in a focused field puts the caret where
  the finger was again**, not a word on where Safari puts its own. 0.5.4's
  fix watched for Compose setting the caret in a way Compose 1.13 no longer
  does, so from 0.5.7 the browser's caret won, and typing went in there.
- **A row carried along a scrolled list stays under the pointer.** A lazy list
  keeps its scroll on its first visible item, and that was the item being
  carried when it was picked up from the top of a scrolled list: the list
  scrolled after it, and the place under the pointer moved on again. A card
  carried 320px down a drop list at row 10 took it to row 31. Drop lists and
  `ReorderableItem` keep the list where it is while their rows move.
- **A reorderable row no longer falls behind the pointer.** It read the
  pointer inside its own 2% lift and lagged by 2% of every move, 6px over
  320; a wheel turned while it was held carried it off with the list; and on
  each frame it crossed another row it was drawn a whole place low.
- **A tab carried into a strip of wider tabs takes one place.** Moving on
  past where it had traded counted as coming back, so a tab carried onto a
  second strip took the place before a neighbour, then after, then before, on
  one smooth move.

---

## 0.5.9 — 6 December 2026

A patch for 0.5.8's back button on two panes. The back that leaves a page stays
at its leading edge, in the list's bar beside a detail and in the main
content's bar beside a supporting pane, rather than moving to the pane beside
it or going away while that pane is open.
[Migrating](migrating.md#058-to-059) has what to check.

### Changed

- **On two panes the list has the back again, and the detail and placeholder
  have none.** 0.5.8 moved the page's back from a list to the placeholder beside
  it, which put the arrow in the middle of the window, belonging to nothing. A
  list with a page behind it now reads `pageBack()` on two panes whatever is
  beside it, and with a detail open it leaves the page and the detail with it,
  as the back in a split view's list does on an iPad or a Mac. A detail and the
  placeholder read null on two panes: another row replaces the detail, and the
  system's back, a key or a gesture still closes it first. One pane is
  unchanged. [Migrating](migrating.md#058-to-059) has the before and after.
- **The main content keeps its back while a supporting pane is open beside
  it.** Its `pageBack()` read null while the pane was open, so opening the pane
  took away the back button at the page's leading edge, the same fault as the
  list's above. Pressed, it now leaves the page, the pane with it. The pane's own
  back, and the system's, still close only the pane.

---

## 0.5.8 — 6 December 2026

Escape and back, each doing what it does on its own platform. Escape closes
the topmost dialog or sheet and never goes back, while ⌘[, Alt+← and a mouse's
back button go back on the desktop, ⌘[ on an iPad, and a list beside its detail
no longer offers a back of its own. A sheet that opens partway over a map lets
its list be scrolled while it is still landing, and keeps a button at its foot
as it moves. `:ui` drops a dependency it never used.
[Migrating](migrating.md#057-to-058) has what to check.

### Added

- **Back from the keyboard and the mouse on the desktop.** ⌘[ on a Mac and
  Alt+← on Windows and Linux go back, as they do in Finder, Explorer and a
  browser, and so does a mouse's back button, wherever it is pressed. ⌘[ goes
  back on an iPad with a keyboard too. Each goes back in the same order as
  Android's back gesture: the topmost overlay, a stack inside it, a pane, then
  the page. A text field that uses a key itself (Alt+← moves by a word on a Mac)
  keeps it, and nothing needs focus for them. On the web the browser already
  does this through its history.
- **A finger's swipe from the leading edge goes back in a desktop app**, as on
  an iPad, with the page following the finger; a mouse dragged from the edge
  is still a drag. Windows and a touchscreen Mac have no back gesture of their
  own. It waits on Compose: its desktop window reports every finger as a mouse
  for now, and JetBrains' native touch support for Windows
  ([compose-multiplatform-core#3218](https://github.com/JetBrains/compose-multiplatform-core/pull/3218))
  is not yet released. Once a finger arrives as touch, it works.
- **`Modifier.atVisibleFoot(state)` keeps something at a sheet's visible
  foot while it moves.** A button placed with a `scrollExpands = false`
  sheet's bottom padding sat where the foot was when the sheet last rested, and
  jumped when it settled; this draws it where the foot is on every frame, in
  its layer, so nothing is laid out again. [Bottom
  sheet](https://docs.kontour.io/ui/components/bottom-sheet)
  has a floating action button example.

### Changed

- **Escape dismisses; it no longer goes back.** On the desktop, the web, an
  iPad with a keyboard and an Android tablet or phone with one, Escape closes
  the topmost dialog, sheet or side sheet that may be dismissed and does
  nothing else. With nothing open it no longer pops the page or closes the
  detail of a `ListDetailPaneScaffold`, and a sheet with a stack of pages in
  it closes whole rather than going back a page. A dialog that has to be
  answered still stops it. Until now Escape was Android's back under another
  name, which nobody expects of it on a desktop; on Android builds whose key
  map makes Escape a back, the outermost `OverlayHost` now takes every Escape
  the app leaves, so it can't. Back is the bar's back button, the keys and
  mouse button above, and the browser's. [Migrating](migrating.md#057-to-058)
  has what to check.
- **A list beside its detail pane never has a `pageBack()`.** On two panes,
  `rememberListDetailSceneStrategy`'s list reads null whether a detail or the
  placeholder is beside it, and the placeholder now reads the back from the
  list, so an app can give it a top bar with a back button. Until now the list
  had the back while the placeholder showed, and the placeholder had none. On
  one pane nothing changes.
- **`:ui` no longer depends on `ui-tooling-preview`.** It never used it: it
  has no previews of its own, and nothing of it reached a web or iOS app,
  which keep only the code they reach. It was still on every Android and
  desktop app's runtime classpath for nothing. An app with previews of its
  own declares it itself, as it already had to, since it was never on an
  app's compile classpath.
- **A `scrollExpands = false` sheet on its way open leaves a finger on its
  list to the list.** Swiped open from its list, the sheet can be scrolled
  straight away, and goes on to where it was heading; until now every finger on
  a moving sheet caught it, and the list waited out the whole landing. The
  handle, a part pinned to the top, and anything that doesn't take the drag
  still catch it, as does any finger while it goes down to its lowest size or
  away.
- **A `scrollExpands = false` sheet's padding waits while its list pulls it.**
  The room at the padding's foot was read whenever the sheet was neither
  settling nor dragged by its handle, so while a list pulled the sheet the
  content was laid out again on every frame. It now waits for the sheet to rest
  however it moves.

---

## 0.5.7 — 4 December 2026

Compose Multiplatform 1.13, and gestures that go where the hand means. A
date picker's weeks scroll up and down as the event calendar's do, and a range
is drawn across them by setting off sideways, holding a day or picking up an
end. A swipe back up a sheet's list stops at its top instead of dragging the
sheet down, and a sheet opened again while it is thrown away comes back. A pinch
and a twist reach an app from a trackpad as well as a touchscreen, a mouse no
longer pulls to refresh, and a desktop app can start in half the time. A
screen reader reaches a context menu, a refresh and a chart's range. Kotlin
2.4.21 and a `compileSdk` of 37.1 come with it; [Migrating](migrating.md#056-to-057)
has what to check.

### Added

- **`Modifier.transformGesture`, `magnifyGesture` and `rotateGesture`.** A
  pinch, a twist and a two-finger pan, from a touchscreen or a trackpad, with
  the totals since the gesture began and the change since the last report, as
  SwiftUI's `MagnifyGesture` and `RotateGesture` give them. They hear what
  Compose's own gestures do not: a Mac's trackpad on the desktop, an iPad's
  trackpad, Safari's pinch and twist, an Android touchpad's pinch, and a
  scroll with Ctrl held, which is how Chrome, Edge, Firefox and Windows send a
  trackpad's pinch. A Mac's desktop app adds
  `--add-exports=java.desktop/com.apple.eawt.event=ALL-UNNAMED` to its
  `jvmArgs` for the trackpad. See
  [`Modifier.transformGesture`](https://docs.kontour.io/ui/components/modifier-transform-gesture).
- **A desktop app that starts in half the time**, with Compose 1.13's
  ahead-of-time cache: [Installing](https://docs.kontour.io/ui/installing) says how. The
  gallery's window drew its first frame in a median of 446ms against 984ms
  without it.
- **`pullsWithMouse` on `PullToRefresh`**, off: see **Changed**.
- **A refresh action on `PullToRefresh`, for a screen reader.** TalkBack's
  actions menu and VoiceOver's actions rotor offer the refresh, labelled by the
  new `refreshLabel` parameter and `Theme.strings.refresh`; a screen reader
  cannot pull. The pattern on [Patterns](https://docs.kontour.io/ui/patterns)
  also puts a refresh button in the top bar, for a mouse and a keyboard.
- **A context menu for a screen reader.** A `ContextMenuArea`'s menu is a
  *More options* action on the `ListItem` or pressable `Card` in it, or on the
  area round anything else: a secondary click, a hold and Shift+F10 reach no
  screen reader. See [`ContextMenuArea`](https://docs.kontour.io/ui/components/context-menu-area).
- **A chart's range without a drag.** Each place on a chart with a
  `rangeSelection` has *Start range here* and *End range here* actions for a
  screen reader, and in `ChartRangeMode.Box` Shift with Up or Down moves the
  box's top edge, and with Alt its bottom. `ChartStrings` has the two new
  fields at its end, `startRangeHere` and `endRangeHere`. See
  [Chart](https://docs.kontour.io/ui/components/chart).
- **`Strings` has a new field**, `refresh`, at the end, so an app that builds
  its own with named arguments needs nothing; one that passes them by
  position, or overrides `Strings.from`'s keys, recompiles.
- **How the components are laid out, written down in one place.**
  [Patterns](https://docs.kontour.io/ui/patterns) has a
  table of what space each component gives and what the caller adds — rows
  in a list, sections, a page, fields, buttons, cards, dialogs, sheets and
  empty states — with what not to write beside it, and the `CLAUDE.md` an
  app copies from [Agents](https://docs.kontour.io/ui/agents) names the rules. The spacing table in
  [Tokens](https://docs.kontour.io/ui/tokens) no longer says `sm` is the gap between rows in a group:
  they sit `ListItemDefaults.Spacing` apart.

### Changed

- **Compose Multiplatform 1.13.0, Kotlin 2.4.21, Navigation 3 1.2.0.** An app
  moves with the library: Kotlin 2.4.20 at least, and on Android a
  `compileSdk` of 37.1. On an iPad, Compose now reports a trackpad's pinch
  itself, which `transformGesture` hears, and a trackpad's two-finger scroll
  as a pan, which every handler that heard only a wheel now hears too. See
  [Migrating](migrating.md#056-to-057).
- **The icons are Tabler 3.54.0**, from 3.52.0: `io.kontour:tabler-icons-outline`
  and `-filled`, which the library's own icons are drawn from.
- **In a browser, checkboxes, switches and tabs are left to Compose**, which
  since 1.13 gives the accessibility tree their roles and states itself. The
  library still writes a radio's `aria-checked`, which Compose 1.13 gives as
  `aria-selected`, and a menu's checkbox and radio items' roles. See
  [Accessibility](https://docs.kontour.io/ui/accessibility).
- **A date picker's weeks scroll, up and down, as the event calendar's do.**
  `DatePicker`, `DateRangePicker` and `DateTimePicker` paged sideways a month
  at a time; now six weeks are in view, settling with a week at the top, the
  month with most of the screen in the header and the days either side of it
  fainter. A range across a month's end is one band. A finger draws a range by
  setting off across from its first day, or holding it still for a quarter of
  a second, felt as a long press, or picks up a range's end at once to move
  it, and a mouse or a pen drags one out as before; carried near the top or
  the bottom, the weeks scroll under it. A month more than half a year away,
  today's included, slides in a screen's height as the event calendar's does,
  rather than scrolling through every week between. The sideways swipe, the sideways scroll and the
  dwell on a month's edge are gone with the paging. See
  [`DatePicker`](https://docs.kontour.io/ui/components/date-picker) and
  [Migrating](migrating.md#056-to-057).
- **A mouse no longer pulls to refresh.** Dragging a list down at its top
  with a mouse refreshed it since 0.4; it felt like a phone's gesture worn by a
  computer. A finger and a pen still pull, a laptop's touchscreen included.
  `pullsWithMouse = true` puts it back.

### Fixed

- **A scrollbar dragged past the top of a refreshable list.** The thumb's drag
  was taken for a pull: the list went off the foot of the screen and letting go
  refreshed it. It now only scrolls.
- **A pull straight after a fling into the top.** On iOS the bounce of a fling
  that reached the top of a list took a finger's pull for itself until it was
  back, so a refresh had to wait for it. The pull is heard at once.
- **The first touch after a mouse, on a laptop with a touchscreen.** A gesture
  read whether a finger or a mouse was pressing a frame late, so the first touch
  was handled as the mouse's: a reorderable row or a drag source picked up as
  the finger landed, where a finger has to hold, and took the list's scroll;
  and a tooltip's or a context menu's long press was missed.
- **A sheet's edges at high contrast.** A sheet collapsed to its pinned parts
  drew a thick bar between its header and its footer, where each ruled a line
  with nothing behind it; the lines now go as the sheet collapses to its
  parts, and a footer keeps `sm` below its line, so a field pinned there is not
  drawn along it. A sheet's outline went round all four sides, so at full
  height it ran along the bottom and the sides of the window, and a side sheet's
  down the window's edge: it is now drawn only where the sheet meets the page.
- **Cmd+P on the docs site froze it for good.** A print redrew the app's canvas
  at the paper's size, blank, and a lost drawing context was never restored.
  The site now keeps its size while printing and prints a note pointing to each
  page's text, and reloads where it was if the context is lost.
  [Installing](https://docs.kontour.io/ui/installing) has the same script and
  stylesheet for an app's own page.
- **A swipe back up a sheet's list dragged the sheet down.** What was left of
  a drag once the list reached its top went on to the sheet, so a long swipe
  to the top of a list pulled the sheet down, or shut it, in the same movement.
  A drag that scrolls the list now stops at its top, flicked or not, where a
  flick on past the top used to close the sheet as an iPhone's does; one that
  starts there moves the sheet, as before. See [`BottomSheet`](https://docs.kontour.io/ui/components/bottom-sheet).
- **A sheet opened again while it was thrown away.** A modal sheet thrown down
  told its caller only once it had landed, so an open tapped during the slide
  set `visible` to true when it already was, and the landing then closed the
  sheet: it took a second tap. `onDismissRequest` now comes as the finger lets
  go of the throw, and an open during the slide turns the sheet back round.
- **A range picker's band.** It was cut square where a week ended and began
  again on the next row, and went grey over the days in it that could not be
  chosen, a weekend in a run of weekdays, so one stay read as two. It is
  rounded at a week's ends, and only a disabled picker greys it. A
  `CalendarMonth` rounds it at the month's first and last days too.
- **A date picker given a width.** With `fillMaxWidth` or a `width` wider than
  its cap, its header stretched across the whole of it while its days stopped
  at the cap, the arrows far out past the weeks. Both are one width now,
  centred in what it is given.
- **A time picker's day period, with an earliest in the afternoon.** The
  half of the day the bounds did not reach was left off the wheel, so a wheel
  of one row still looked as if it turned, and every drag sprang back to `PM`.
  It is on the wheel now, greyed, and a drag onto it turns back.
- **A time picker's hour as its clock changed.** Switching a picker that was
  showing to or from the 12-hour clock kept the hour wheel's row, not its
  hour, so 8:15 became 9:15. The hour stays.
- **A pinch in Safari, on a page with a `transformGesture` somewhere on it.** A
  trackpad's pinch went to the zoomable node wherever the pointer was, even
  scrolled out of sight, and the page's own zoom never happened. It goes to a
  node only while the pointer is over one; anywhere else it is the page's.

---

## 0.5.6 — 21 November 2026

Things that should hold still, and things that should not stop. A collapsed
rail's icons, header and footer sit on one centre line at any width and beside
a cutout, and its search icon holds still as the rail grows; a scroll over a
dimmed overlay's backdrop leaves it open; at high contrast a sheet header's
title keeps clear of its buttons' rings. A time picker can be given an earliest
and a latest time that its wheels stop at, and a wheel set by its caller as it
comes to rest stops on a row. Drag and drop works by mouse inside text that can
be selected, and by a finger at the top of a web page, and a timeline's leg of
its own colour moves in it. The icons are Tabler 3.52.0. Nothing to change in
an app that names its arguments; [Migrating](migrating.md#055-to-056) has what
to check.

### Added

- **An earliest and a latest time on `TimePicker` and `DateTimePicker`.**
  `earliest` and `latest`, a `LocalTime` on the time picker and a
  `LocalDateTime` on the date and time picker: the wheels have no rows past
  them, so a finger turning towards one stops there, with the give of a wheel's
  end, rather than an app letting the wheel stop on 9:10 and setting 9:15 after
  it. The hours start at the earliest's hour, and on that hour the minutes at
  the first step at or after its minute, opening up past it; on a 12-hour clock
  the hours read 12 to 11 and the day period offers only the halves of the day
  the bounds reach. The date and time picker refuses days outside them and
  bounds the wheels on the bounds' own days. The keys and a screen reader have
  the same rows. Both default to `null`, and sit after `infinite`: a call
  naming its arguments compiles unchanged.

### Changed

- **The icons are Tabler 3.52.0**, from 3.51.0.1: `io.kontour:tabler-icons-outline`
  and `-filled`, which the library's own icons are drawn from. Some icons are
  drawn differently, as Tabler redrew them.
- **A timeline leg of its own colour moves in that colour.** On a `Timeline`
  item or a `TimelineList` stop with its own `connectorColour`, the band
  sweeping the leg being travelled and the arrows marching along it are now
  drawn in that colour, over the leg drawn faint; the part already travelled
  stays in the timeline's `progress` colour. Both were the progress colour, so
  a timeline with a quiet progress ran grey arrows along a green leg, and a
  journey on several lines could not have each leg's in its own colour. A leg
  without a colour of its own is as it was, and `BranchTimeline` already
  worked this way.
- **A rail's header and footer sit on its icons.** Anything in them narrower
  than a glyph box, 48dp, is centred on the destinations' icons rather than
  starting at their edge: an `IconButton` in a footer and a rail's search
  pill, both 44dp, move 2dp, in a `NavRail`, a sidebar and a `ModalNavRail`
  alike, and something smaller moves further. Wider content starts where it
  did, and a button an app had wrapped in a glyph-wide box to centre it stays
  put. Nothing moves sideways as a rail grows, as before.
- **A rail is wider by the insets on its sides.** A cutout or a navigation
  bar on the rail's edge came out of its width, so on a landscape phone the
  icons were pushed off its centre and past its far edge. The rail now has
  its whole width beside them, and the content beside the rail is that much
  narrower. Nothing changes where there are no side insets: a desktop window,
  a browser, a phone upright.

### Fixed

- **A sheet header's title keeps clear of its buttons at high contrast.** At
  the high-contrast tier a ghost `IconButton` draws its edge round its whole
  box, and a `SheetHeader`'s title, placed straight after the back button
  with the button's own padding as the room between them, ran into the ring.
  At that tier the title now keeps `sm` from the back button and the
  trailing controls, in every style, and a `TopBar`'s keeps the same; a
  centred title stays centred. Nothing changes at the standard tier.
- **A rail's search icon holds still as the rail grows.** A `NavSearch` in a
  rail's header put its icon 2dp short of the destinations' icons as a pill
  with its word, and 6dp short as the field it becomes, so the icon stepped
  left twice on the way open. Both now put it on the icons, as the round pill
  of a collapsed rail does. The field's clear button sits as far in from its
  end.
- **A wheel set by its caller as it comes to rest stops on a row.** A wheel
  that goes round, given a value while it was still settling, skipped it and
  never followed it, and a turn to a value was counted in whole rows from
  wherever the drum was: a drum once left between two rows, as a fling's end on
  iOS could leave it, stayed half a row out for every value after. Reported
  from a `TimePicker` whose `onValueChangeFinished` set a later time. Now a
  drum turns from the row it shows, follows a value set while it moved once it
  is still, puts itself back on a row if it is left between two, and says it
  has come to rest only once it is on one. Both kinds of wheel.
- **A collapsed rail of a width of its own centres its icons.** They were
  centred at the default 88dp and nowhere else: a `NavRail(collapsedWidth =
  80.dp)` had them 4dp right of centre. The rail's edge is now worked out from
  `collapsedWidth`, and is the same 8dp at 88.
- **A mouse picks things up inside a selection region.** A `dragSource`, a
  drop list's item and its `dragHandle()` inside a `SelectableText` (or any
  `SelectionContainer`), `DisableSelection` or not, could not be picked up by
  a hand on a mouse or a trackpad: the selection consumed the first few small
  movements, and the pick-up gave up on them before it reached its slop. Every
  page of the documentation is one selection region, so its drag-and-drop demo
  could not be used on a desktop browser at all. A mouse's press on something
  that can be picked up is now the pick-up's, and a selection round it does not
  start; what is inside it, a button on a card, still has the press first.
- **A card held at the top of a web page keeps its touch.** In a browser on a
  phone, a finger drifting down a few points while it held a card at the top of
  a page made the page's list begin a scroll it had no room for, and the
  browser took the touch from the app: the card never lifted, or let go of
  itself. While a finger holds something to pick it up, a scroll's leftover at
  an edge is now kept from the browser. A finger that means to scroll the page
  still does. The web only.
- **A scroll over a dimmed overlay's backdrop leaves it open.** A mouse wheel
  or a trackpad turned anywhere over the scrim of a `Dialog`, a modal sheet,
  the command palette or a rail's opened drawer closed it, as though it had
  been tapped. Anything that dims now stays open through a scroll, which does
  nothing, as the page behind is not the reader's while it is up; a tap or a
  click on the scrim still closes it. `OverlayEntry.dismissOnScroll` defaults to
  false for a dimmed entry, and so does `Popover`'s with `ScrimStyle.Dimmed`.
  A menu, a dropdown and a light popover still close on a scroll, so the page
  under them can move.

---

## 0.5.5 — 10 November 2026

Plain Jetpack Compose apps, said and checked: an Android app that is not
multiplatform takes the same artifacts, and on Android the library runs on
Jetpack Compose itself; it no longer brings `ui-tooling` with it. A segmented
control's options can have icons, and a page scrolls from one. A sheet let go
ticks as it snaps rather than once it has landed, and `SheetState.animateTo`
says what a finger catching the sheet does to the code that moved it. The
icons are Tabler 3.51.0.1, the same icons kept as path data, about a quarter of
the size each in an iOS app. Nothing to change in an app;
[Migrating](migrating.md#054-to-055) has what to check.

### Added

- **[In a Jetpack Compose app](https://docs.kontour.io/ui/installing).** An
  Android app that is not multiplatform takes the same artifacts with no
  multiplatform plugin: on Android the library runs on Jetpack Compose itself.
  Now said, and checked with a plain Android app on a phone.
- **A segmented control's options can have icons.** `optionIcon`, or `icons`
  by position on the overload taking strings, puts a glyph before each
  option's words, in their colour and fading with them. The words stay, and
  the icon's room counts in whether the segments fit side by side. Both are
  defaulted parameters at the end, so a call as it stands compiles unchanged.

### Changed

- **An Android app no longer gets `ui-tooling` from the library.** `:ui` named
  it for Android though nothing used it, so every app's release build carried
  it, previews' activity in its manifest and all. An app that uses
  `@Preview` adds `ui-tooling` itself, as a `debugImplementation`.
- **`SheetState.animateTo` says that it throws when another move takes the
  sheet from it.** A finger landing on a moving sheet catches it, and the code
  that sent it gets a `CancellationException`, as from any Compose animation
  sharing a mutex. Thrown inside a `collect`, it ends the collect: an app's
  watcher meant to send a sheet away whenever it came to rest stopped after
  the first catch, and the sheet stayed up. Nothing changed in the sheet; the
  documentation says what to do, and both halves are checked on every build.
- **The icons are Tabler 3.51.0.1**, from 3.51.0: the same icons, each now
  kept as Tabler's own path data and drawn from it the first time it is read,
  rather than compiled as code. An icon an app draws is about a quarter of the
  size it was in an iOS release build (3.4 KB against 12.4 KB, measured), and
  the sets are a third of the size on the JVM. `io.kontour:tabler-icons-outline`
  and `-filled`, which the library's own icons are drawn from.

### Fixed

- **A sheet let go ticks on the snap, not on the landing.** Released, it
  waited for the sheet to stop before it ticked: a gentle spring spends its
  last third of a second on the final few pixels, so the tick came well after
  the sheet had visibly gone where it was going. It now ticks as the release
  sends it to a detent, a frame or two after letting go. A drag still ticks as
  the sheet arrives under the finger, and a sheet moved in code is still
  silent.
- **A page scrolls from a segmented control.** Side by side, its track took
  the first pixel of a drag whichever way it went, so a page or a sheet could
  not be scrolled from one: its thumb moved instead, and letting go chose the
  segment under the finger. A drag now has to start within about 68 degrees of
  the track to be the control's (2.5 across to 1 along); a drag from one end to
  the other on a slant still is, and so is one begun along the track that
  wanders far off it. Found in a first run with three in a row in a sheet.

---

## 0.5.4 — 9 November 2026

The web, and a phone's browser above all. On an iPhone a field's first tap opens
the keyboard, a tap puts the caret where it landed, the browser's own selection
and menu work in a field, and Safari on iOS 27.2 no longer piles a screen into
its corner, which needs the page's new script. Shadows on the web stop growing
memory, a window resizes about three times cheaper, and the first sheet or the
first visit stutters less. An audit of accessibility, localisation, layout and
input against these docs: the keyboard stays in a modal and reaches sheets,
splitters, ratings and page indicators; disabled controls say so; nothing is
cut mid-letter at 200% type; right to left, a carried item, a FAB menu and a
progress ring go the right way. A tag group can flow as arrows, a timeline's
icon takes a colour, a swipe row no longer crashes as it appears, and the icons
are Tabler 3.51.0. Two signatures grew a defaulted parameter and `TagJoin` an
entry: [Migrating](migrating.md) has what to change and what to check.

### Added

- **A tag group can flow.** `TagGroup(join = TagJoin.Flow)` cuts each join to a
  point, one part an arrow into the next: a journey, a process, a version made
  from another. `flow = TagFlow.Backward` points the arrows from the last part
  to the first. Both are in the reading direction, so a forward flow points
  left right to left.
- **A timeline's dot icon can be given its colour.** `TimelineItem` and a
  `TimelineList` or `BranchTimeline` row's `item` take `iconColour`, beside
  `icon`. Unspecified, as before, it picks light or dark to read on a solid dot,
  or the ring's own colour inside a hollow one.

### Changed

- **The icons are Tabler 3.51.0**, from 3.50.0: `io.kontour:tabler-icons-outline`
  and `-filled`, which the library's own icons are drawn from. Thirty icons are
  new and none is gone. Three are redrawn: `Calendar`, outline and filled, no
  longer has a 1 drawn on its page, and `ShoppingCartCopy` draws two pages, the
  sign for a copy, where it drew a tick. The library draws none of the three
  itself, so only an app that uses them looks different.

### Fixed

- **`SwipeActions` no longer crashes when a row is dragged as it appears.** A
  row gets its anchors from its measured width, set from an effect on the frame
  after it first appears, and until then it has no offset. A finger already
  moving when a row scrolled into view landed in that frame, and the drag threw
  `IllegalStateException: The offset was read before being initialized`. Seen
  on Android. A drag or a sideways scroll in that frame now moves nothing, and
  the row follows the finger from the next.
- **On a phone's browser, a field's caret stays on its text.** While a field is
  focused, the browser's own input lies over it so taps, the selection, its
  handles and its menu are the browser's. A tap or a drag on an iPhone's space
  bar moved the browser's caret, but Safari tells only the input it moved, not
  the page Compose listens on, so Compose kept typing where its caret had been.
  It now hears each move that is not the typing's own, which Compose already
  places. The caret is also Compose's own again, drawn at the
  letter the next one goes in after: the browser's was drawn where Safari's
  layout of the letters ended, a fraction of a pixel a letter narrower than
  Compose's, and drifted further from the text the more was typed.
- **A password's caret is where its last dot is, on an iPhone.** Safari draws a
  hidden password in its own dots, 9.7 to 14.5px wide at 16px depending on the
  fonts asked for, where Compose's are 5.3px in Outfit; every letter put the
  browser's caret and selection further past the dots. The input's letter
  spacing now makes up the difference, measured in the browser.
- **A field's first tap opens the keyboard on an iPhone.** iOS 27.2 opens the
  keyboard only for a tap that starts on an input, and the keyboard primer's
  hand-over of focus no longer counted, so a field took a second tap. While
  nothing is being typed in, each text field now has a transparent input of the
  browser's over it, which the tap lands on and which hands the keyboard to the
  field. Its touches go on to Compose too, so a drag that starts on a field
  still scrolls the page, and its buttons are left out of it. The same goes for
  tapping back into a field after tapping beside it closed the keyboard.
- **A tap on a focused field puts the caret where it landed, on an iPhone.** The
  keyboard primer blurred and refocused the field's input on every tap, which
  lost the caret and now and then let the field go. And once that was left to
  the browser, Safari moved its own caret after Compose had placed one, to the
  end of the word, and Compose followed it: the caret went in about a word late.
  Compose places it from the tap, and the browser's move straight after is put
  back.
- **Text in a field can be selected again on a phone's browser.** A touch on a
  focused field went to Compose from the moment the finger went down, so a long
  press or a double tap selected the word and Compose then put its caret back
  down as the finger lifted, or a frame later. Only a tap goes to Compose now,
  once it is one: a long press, a double tap and a drag along the text are the
  browser's, with its handles and its menu, on an iPhone and on Android.
- **Dragging the caret with an iPhone's space bar no longer jumps to the
  start.** On a line longer than its field, the caret went to the beginning as
  it passed either edge. The browser's input was as wide as the text and clipped
  to the field, and the space bar's trackpad aimed into the part clipped away.
  The input is now the field's size and scrolls with it.
- **A button in a field no longer opens the keyboard on an iPhone and closes it
  again.** A field opens the keyboard during the tap, for iOS to allow it, and
  its eye, its clear button and any icon button in its trailing slot were part
  of that area. Icon buttons are now left out of it.
- **Safari on iOS no longer piles a screen's controls into its top left
  corner.** On iOS 27.2, a Kotlin/Wasm app's calls into Skia start arriving
  with their floating-point arguments wrong after a few hundred of them, and
  from then on a shadow's blur failed with `RuntimeException: Can't wrap
  nullptr` on every frame and text measured to nothing. A WebKit bug, avoided by
  calling Skia through a plain JavaScript function: the docs site's page now has
  the script that does it, and an app's page needs it too. **Add the script in
  [The page's script](https://docs.kontour.io/ui/installing) to your app's `index.html`.**
- **A shadow on the web is blurred onto the canvas, with no bitmap.** Compose's
  `dropShadow` made a bitmap the size of the element for every layer, again each
  time the element was composed, and Safari freed them long after Chrome would:
  an iPhone's Skia heap grew by about 4 MB every time a side sheet opened. Kontour's
  shadows on the web are now drawn with Skia's own blur, the same blur for the
  same tokens, and the heap stays where it is. Android, iOS and the desktop still
  use `dropShadow`.
- **The first sheet opened on a phone's browser stutters less.** The GPU
  programs a sheet draws with, its squircle and shadow, the scrim and the page
  drawn smaller behind it, were compiled as it slid in, and on a Pixel its
  first opening had frames of 107ms and 86ms. On a phone's or a tablet's browser the overlay host
  now draws each of them once, out of sight, as the app appears, and that
  opening's worst frames are about 70ms and 50ms. Later openings were already
  smooth. A desktop's browser does it differently, below. Android, iOS and the
  desktop apps are as they were.
- **A first visit on a desktop's browser stops less as it is read.** Chrome on
  a Mac compiles each kind of drawing through Metal the first time it is
  asked for, at 30–50ms each and far more for a large shadow's blur, and a
  first visit to the docs site stopped for 54–484ms at a time as it was read:
  the first hover, the first scroll, the component pages and the icons, about
  a second in all. A desktop's browser now draws the commoner pieces once,
  out of sight, one at a time while the browser is idle and the reader has
  left the page alone for a moment: text and icons through rounded corners,
  the controls, the panels and their shadows. Measured again, nothing the
  reader did stopped for more than 130ms. Chrome keeps what it compiles, so a
  later visit pays for none of it. On a phone's browser the overlay's pieces
  are drawn at once as the app appears, as above: drawn that way on a Mac, they
  were a frame of nearly a second.
- **Resizing a browser window is about three times cheaper, and no longer grows
  Skia's memory.** Compose web makes a new Skia context every time the window
  changes size, and Skia rebuilt its GPU programs, its glyph atlas and its paths
  for each one: 15–21ms a step of a window being dragged in Chrome on a Mac, and
  Skia's heap from 18MB to 54MB over a hundred steps. The page's script now keeps
  one context for each canvas: 0–8ms a step, and 18MB throughout. **If your app's
  page has the script from [The page's script](https://docs.kontour.io/ui/installing),
  replace it with the new one.**
- **A drag across steps is felt once per step, however still the finger.** A
  finger resting on the boundary between two segments, two destinations, two
  letters or two quarter-hours is reported a pixel or two either side of it,
  frame to frame, and each of those reports crossed the boundary again: a
  haptic, and the selection, the marker, the list or the event moving back and
  forth. A segmented control's drag that paused near a boundary was felt seven
  times in a test of two pixels' wobble. The boundary now has a few pixels'
  give, 4dp past it before the next step is taken, in `SegmentedControl`, a
  `NavBar` or `NavRail` marker's drag, `IndexScroller`, `ThumbnailStrip`'s scrub
  and an event dragged or resized in `EventCalendar`.
- **A sheet dragged by its content snaps as it reaches a detent.** A sheet is
  moved by a list inside it, pulled past its top, as often as by its handle,
  and that drag reaches the sheet through nested scrolling, which was left out
  of what counted as a hand on the sheet: no haptic as it reached a detent, and
  none as it landed there. It is felt the same now whichever part was held. A
  list scrolled inside a still sheet stays quiet.
- **The page round the canvas is the theme's background, in every browser.** On
  a phone that is what shows behind the status bar and the address bar, and it
  was plain white or black. The page's background and its `theme-color` now
  follow the theme, dark mode included.

From an audit of accessibility, localisation, layout and input against these
docs, in November 2026:

- **The keyboard stays in an open modal.** The page behind a dialog or a modal
  sheet was kept from focus by a property that stopped at the first scrolling
  list in it, so Tab walked out of a dialog into the page, and a sheet under a
  dialog was a Tab away. Tab now comes round the top modal's own controls. One
  opened from the keyboard takes the focus at its first control, rather than
  leaving it nowhere. Where it goes on closing is the app's, and
  [Overlays](https://docs.kontour.io/ui/overlays) shows how.
- **A carried item is under the finger right to left.** It was drawn at the
  mirror image of the pointer, across the screen from it, in every drop list
  and `DocumentTabs`.
- **Disabled controls say so, and do nothing for a screen reader.** A disabled
  `ColourPicker`'s tracks still took `setProgress`, a disabled `Carousel` still
  turned through its actions, and a disabled `PageIndicator`'s dots and
  `ThumbnailStrip`'s thumbnails withheld their press without saying why.
- **A toast with no close button can be dismissed by a screen reader**, through
  an action named with its close label. It could only be swiped away. Its
  reported bounds are the card's own, no longer 16dp larger.
- **A field's error is announced as it appears**, as a polite live region.
- **`SplitButton`'s menu half and a floating `SubMenu`'s row say whether their
  menu is open.**
- **A tooltip opens as the keyboard reaches its control**, as tooltip.md says,
  on a control with no `interactionSource` passed.
- **A `ContextMenuArea` opens from a long press over something pressable.** A
  `clickable` inside took the press first, and the menu never came.
- **A pressable `PageIndicator` is a Tab stop**, with the arrows along it,
  mirrored right to left, and Home and End.
- **A D-pad's centre activates** a calendar day, an activity calendar's cell,
  an event chip and a knob's edit, as Enter and Space do.
- **"+3" keeps its plus in front right to left** in an event calendar's "+3
  more", an activity calendar's mark and an event's "+2" days.
- **At large type, nothing is cut mid-letter.** A `Stat`'s figure, a menu
  row's label and a `FabMenu` label end in an ellipsis, and a menu's row takes a
  second line past a font scale of 1.3. A wheel's row is never shorter than its
  line of text. A `NavRail` section title and a `Pagination` jump field grow
  with the type, and the field's hint is in the reader's digits.
- **A `TagGroup` too narrow for all of it gives every part a share.** A wide
  first part took the room, and the parts after it vanished while a screen
  reader still read them.
- **A standalone `Checkbox` shows the hand**, and a sheet's handle and a pane's
  splitter draw no hover for a stylus.
- **A sheet's detents and a pane's splitter move from the keyboard.** Each was
  moved by a drag or a screen reader's actions, and took no focus. A
  `DragHandle` on a sheet with more than one size to open to is now a Tab stop:
  Up and Down step the detent, as do Page Up and Page Down, and Home and End go
  to the tallest and the shortest, never to hidden. A resizable pane scaffold's
  seam is one too: Left and Right move it a fiftieth of the width, mirrored
  right to left, Page Up and Page Down a tenth, and Home and End to the panes'
  minimums.
- **An event calendar's views are a menu whenever their words don't fit in a
  row.** The header chose from a word's width at the default type, so at 200%
  its six segments were kept in 480dp and stacked into a column. It now asks the
  segmented control's own measurement, at the width the segments would have.
- **A horizontal `FabMenu`'s labels lean up and to the left right to left**, from
  the foot of each, and stay inside the window by the left wall. They leaned up
  and to the right in every language, so a right-to-left label read downhill
  into its button.
- **`CircularProgress` runs counter-clockwise right to left**, as
  `CircularStepProgress` and the bars do. It ran clockwise in every language,
  beside a stepped ring that did not.
- **An `InputChip`'s remove button is the platform's minimum wide under a
  finger**, 48dp on Android and 44 on iOS, and as tall as the chip. It was the
  24dp it is drawn. The chip is the difference wider on a phone, with the cross
  where it was at its end; under a mouse nothing moves.
- **Shift+F10 or the menu key opens a `ContextMenuArea`'s menu**, from the focus
  anywhere in its content, below the area. It opened by a pointer alone, where
  `DocumentTabs` had both keys.
- **A chart's legend at the start or the end goes under the plot when it is
  taller than the plot**, or over it at the start, as a `SectorChart`'s does.
  It was held to the plot's height, and at 200% type its entries ran on over
  whatever was under the chart.
- **A `Dialog`'s buttons scroll with its content when they would take more than
  half its room.** At 200% type in a short window with the keyboard up, the
  pinned row was taller than the dialog had, and the content had no room left
  to scroll in.
- **The arrows move a `Rating`'s score**, a half at a time with `allowHalf`,
  mirrored right to left, with Home and End to its ends. Enter and Space on a
  mark gave only its whole score, so a keyboard had no way to a half.
- **A pickable `ActivityCalendar` that is disabled says so.** Its weeks dropped
  their actions and nothing else, so a screen reader heard the picture a
  calendar without `onDayClick` is, and could not tell this one would pick a
  day another time.
- **A disabled `Table`'s headers are in the disabled grey**, with its rows.
  They kept their colours, so the sort controls were the strongest thing on a
  table that could not be sorted.
- **A disabled `PageIndicator` is in the disabled grey**, its current page in
  the grey and the rest on the sunken ground, as a slider's fill and track
  are. Its near-black pill was the strongest mark on an indicator that could
  not be pressed.
- **A disabled `Pagination`'s current page is on the sunken ground**, not the
  accent's, and its ellipses are in the disabled grey with the pages.
- **A disabled menu item's or command's shortcut is in the disabled grey**, as
  its label is. The key cap was the one dark thing on the row.
- **A disabled calendar's chosen day is in the disabled grey**, as a checked
  box's ground is, and so are its range, today's ring and the weekday initials,
  in `CalendarMonth` and the date pickers built on it. The chosen day kept its
  near-black fill, with a grey number on it.
- **A day's number is never cut at large type**, in `CalendarMonth`, the date
  pickers and an `EventCalendar`'s month. A week is at least a line of the
  day's type tall, and a number too wide for a narrow column reaches past its
  circle, centred, where it was wrapped or clipped: at 200%, "20" was a "2" over
  a "0" cut at the top and bottom, and "28" was clipped to the "2".
- **A label with a line limit ends in an ellipsis.** A list row's two lines, a
  top bar's title, a chip's label and every other part with a limit of lines
  cut what did not fit at a line's end with nothing to say there was more,
  which at 200% type was most of a label.
- **`Modifier.marquee`'s examples ask for an ellipsis**, for when it does not
  run. Under reduced motion it truncates, and a text truncated with none ends
  at a word as if that were all of it: "Elizabeth Quay" for "Elizabeth Quay Bus
  Station".
- **Shift+Tab no longer leaves a `CommandPalette` for the page under it.** The
  palette's panel was a Tab stop of its own, with no ring and nothing to do,
  and stepping back from it went out of the palette. It takes no focus now;
  the field and the commands do.
- **A `DisclosureListItem`'s header shows the focus ring**, just inside it. The
  card clips the header to its shape, and cut away the ring drawn round it.
- **A `ThumbnailStrip` shows the focus ring** that thumbnail-strip.md says it
  has. The clip that cuts the thumbnails at its ends cut the ring away too.

### Breaking

[Migrating](migrating.md) has the before and after for each, and the
behaviour that changed while still compiling under **Check**.

- **New parameters partway through.** `TimelineItem` and `TimelineRowScope`'s
  two `item` functions take `iconColour` straight after `icon`. It is
  defaulted, so anything built against 0.5.3 recompiles, and a call that names
  its arguments needs nothing. One that passes the arguments after `icon` by
  position names them: it fails to compile rather than meaning something else.
  See [Migrating](migrating.md#name-the-arguments-after-icon-on-a-timeline).
- **`TagGroup` has a new parameter**, `flow`, defaulted, after `shape` and
  before the content, so anything built against 0.5.3 recompiles; every call
  site still compiles as it is. **`TagJoin` has a new entry**, `Flow`: a `when`
  over a `TagJoin` with no `else` needs a branch for it. See
  [Migrating](migrating.md#give-a-when-over-tagjoin-a-branch-for-flow).

---

## 0.5.3 — 4 November 2026

Back that keeps working: a swipe back cut short by a dialog, a sheet or its page
going is cancelled rather than left holding back for good, and a page closed
while its swipe springs away goes alone. A sheet goes to detents given after it
was made, ticks as it gets to one, can let its list scroll where it is, and
lets a swipe across it reach a carousel while it is still moving. A popover or
a menu opens where all of it fits, and a tooltip's icon is beside its words
rather than over them. The toast stack can be held and sent away whole, around
a toast that stays until the app takes it down. Tags join into a `TagGroup`, a
marquee can go back and forth, a pressable can be an option, a timeline's stops
move into place, and a scrollbar's thumb gives way on Android while the finger
is still down. Four signatures grew a defaulted parameter:
[Migrating](migrating.md) has what to rebuild and which workarounds to take
out.

### Added

- **`TagGroup`, tags joined into one.** A route and where it goes, a version and
  its state: each part takes what a `Tag` takes, its own tone or colour and its
  own `onClick`, and the group rounds only the outside corners. Parts meet square
  across or, with `join = TagJoin.Diagonal`, on a slant. `spacing` stands them
  apart as separate tags in a group, and two parts of one colour keep a hairline
  between them. A group of plain labels is read as one announcement.
- **A marquee that goes back and forth.**
  `Modifier.marquee(travel = MarqueeTravel.BackAndForth)` glides the text until
  its end reaches the box's end edge, waits, and glides back to its start,
  rather than looping a second copy round behind it. It suits a now-playing
  line or a long stop name, where a wrap-around would put the end of the text
  beside its start. A pass is there and back, so it always settles at its
  start. With `draggable = true` it pulls only as far as either end, and under
  reduced motion it stops as a looping one does. Looping stays the default,
  drawn as it was. The gallery's marquee demo has a *Travel* knob.
- **A sheet whose list scrolls where it is.** `BottomSheet(scrollExpands =
  false)`: above its lowest size, dragging the list up scrolls it and the sheet
  stays put, so a map above it stays in view; collapsed, a drag up still brings
  the sheet up, and down past the list's top is still the sheet's. The padding
  handed to the content grows at its foot by what is under the screen, so a
  list's last rows come up. UIKit's `prefersScrollingExpandsWhenScrolledToEdge`.
  An app had built it round the sheet with a drag of its own. `BottomSheet`
  only; a modal sheet covers what it would keep in view. The gallery's bottom
  sheet has a *List scrolls in place* knob, and
  [the bottom sheet's page](https://docs.kontour.io/ui/components/bottom-sheet) has the rest.
- **Hold the toast stack to send it all away.** A finger resting still on the
  front toast for a long press gathers every toast that can be dismissed into one
  pill saying how many, which goes as one when dragged past the line and comes
  apart again when let go short of it. A drag that stops is never a hold; a hold
  started on the action does not press it; a toast arriving mid-hold waits
  until it is let go; a toast that cannot be dismissed stays, and is drawn just
  behind the gathered pill while it is held, even one queued off screen, so the
  reader sees what will be left; the clocks stay stopped throughout. Under
  reduced motion the pill forms at once. A screen
  reader gets **Dismiss all** on the front toast. `Strings` gains `dismissAll`
  and `toastCount`.
- **A toast that stays until the app takes it down.**
  `ToastHostState.show(dismissible = false)`: no close control, a swipe springs
  back, and holding the stack leaves it. For a state of the whole app with no
  screen of its own for a `Banner`, the phone offline; an app had consumed every
  drag over its toasts to keep one up, and stopped the rest being swiped away
  with it. The gallery's toast demo has *One that stays*.
- **A pressable that is an option.** `Modifier.pressable(selected = …)` makes
  something drawn by hand, a tab, a chip, a choice, one of a set: it is
  reported as selected or not, keeps its long press, and takes the role of the
  kind of option it is. Null, the default, is an action, as before. Its page
  now also says that `minimumTouchTarget = false` keeps a touch's reach, by the
  platform's own reach for a small target, without the room round it.

### Fixed

- **Back never stops working after a swipe is interrupted.** Every back in an
  app goes through one processor, which runs one gesture at a time and drops
  every other back — a page's back button, a key, the iOS edge, Android's
  system back — until that gesture ends. A swipe back was left unended two
  ways. A dialog, menu or modal sheet opened while it was held or still
  springing home, and the overlay host turned the page's back off under it,
  which drops a gesture's end without a word. Or the page was taken away
  mid-swipe, closed or replaced, which removed its input without ending what
  it had begun. The page was left a little way across, and from then on its
  back button, the edge and the system's back did nothing for the rest of the
  session: reported from an app as a back button that did nothing however
  often it was tapped. Either way the swipe is now cancelled while
  back can still hear it, and the page springs back. An app that went round it
  by going back itself when `pageBack()` seemed to take nothing can drop that;
  see [Migrating](migrating.md).
- **A page closed as its swipe springs away goes alone.** Closed in code while
  a released swipe was still carrying it off — a close button tapped as it slid
  — the page finished its swipe as well, and the stack popped the page under it
  too: one swipe and one close went back twice. The swipe is cancelled once the
  stack under it changes.
- **A swipe row in a bottom sheet takes a thumb's swipe.** A row decided which
  way a finger was going on its first few pixels and gave the gesture away for
  good if they were steep, and a thumb lands steeply before it flattens into a
  swipe. In a sheet, which waits longer than a list before it takes a finger,
  the sheet moved instead. A row now keeps watching until something else has
  taken the gesture, so a swipe that turns sideways opens it, and a drag that
  is really the sheet's or the list's is still theirs. The same goes for every
  control that decides its drag by direction: a `WheelSelect`'s wheels, a
  `DatePicker`'s and an `EventCalendar`'s swipes between pages, and a `NavBar`'s
  marker.
- **A swipe across a sheet that is still moving is the swipe's.** A finger on
  a sheet that has not settled — just opened, just let go — catches it, and the
  catch took the gesture on a few pixels up or down whatever else the finger
  did, so a carousel or a swipe row in a sheet only answered once the sheet had
  come to rest. A finger that catches a sheet now goes by the slope a settled
  sheet does, about sixty degrees: flatter is let go to what is under it, and
  the sheet, held while the swipe goes on, carries on to the detent it was
  going to once the finger lifts.
- **A popover or a menu opens where all of it fits.** It opened on the side it
  was asked for whenever that side had a line's room, bounded to it and
  scrolling, however much more there was across its anchor: a date-time
  picker's time chip, low on a phone, opened its wheels below with a third of
  them showing and the screen free above. One that does not fit whole on the
  side asked for, and does on the other, opens there. One that fits whole on
  neither still opens where it was asked and scrolls.
- **A tooltip's icon is beside its words.** A `Tooltip`'s slots and
  `Modifier.tooltip { … }`'s are documented as text with an icon beside it,
  and since 0.5.0, when the bubble took slots, they had no layout of their own:
  an icon and the words were drawn one over the other, in the gallery's own
  tooltip demo too. They are a row now, the icon at the bubble's small size and
  a small gap from the words.
- **A timeline's stops move into place.** `timelineList` and `branchTimeline`
  rows jumped when the list changed, a fold opened or a stop gone, where a
  `listSection`'s rows slide and fade: `animateItem` has to be on an item's
  root, which only the builder holds, and an app wrapped the whole
  `LazyListScope` to reach it. Keyed rows now move as a section's do, without
  the slide under reduced motion. `listGroup`, whose item holds several rows,
  is unchanged.
- **A sheet's tick plays as it gets to a detent.** Dragged by hand, it ticked
  as the detent a release would land on changed, which is half way between
  two, with nothing under the finger. It now ticks as the sheet arrives, within
  a few pixels of the detent; a throw still ticks as it lands, and the
  threshold for dragging a sheet away is still felt where letting go would
  close it.
- **A sheet goes to a detent it was given after it was made.** `SheetState`
  read the detents it was created with for the whole of its life, so a detent
  assigned later, or passed to `rememberSheetState` on a later composition, had
  no anchor, and the sheet would not go there by code or by hand. It does now,
  as `detents`' own docs always said; a screen whose list changes finds the
  sheet doing what it says, which [Migrating](migrating.md) lists under
  **Check**.
- **A scrollbar's thumb gives way on Android while the finger is down, and by
  as much as the list has moved.** Since 0.5.2, pulled past the end of a list,
  it kept its length until the finger lifted and then shrank in one go. The
  thumb read what the overscroll said it had taken, and Android's stretch says
  it took nothing as it pulls out. It now reads the drag the list did not
  take, which every platform's overscroll has, so it shrinks frame by frame on
  Android as it does on iOS, where the first frame past the end was missed in
  the same way. It also gave too much, the same for every length of list: it
  now gives what iOS's own indicator does, the share of the scroller the
  bounce has left empty, about a sixth of the thumb for a pull a third of the
  list's height where it took nearly a third, and under Android's stretch,
  which moves nothing, less than half of that.

### Breaking

[Migrating](migrating.md) has the before and after for each, and the
behaviour that changed while still compiling under **Check**.

- **`Modifier.marquee` has a new parameter**, `travel`, defaulted and last, so
  anything built against 0.5.2 recompiles; every call site still compiles as it
  is.
- **`BottomSheet` has a new parameter**, `scrollExpands`, defaulted, after
  `draggable`: anything built against 0.5.2 recompiles, and a call passing the
  arguments after `draggable` by position names them.
- **`ToastHostState.show` has a new parameter**, `dismissible`, defaulted and
  last, and **`Strings` has new fields**, `dismissAll` and `toastCount`, at the
  end: anything built against 0.5.2 recompiles, and every call compiles as it is.
- **`Modifier.pressable` has a new parameter**, `selected`, defaulted, before
  `interactionSource`, so anything built against 0.5.2 recompiles, and a call
  passing `interactionSource` by position names it.

---

## 0.5.2 — 1 November 2026

A theme that reaches every corner the library draws, at rest and in motion,
with `squareShapes()` for a square one in one call and the default theme drawn
as it always was, pixel for pixel. A coach mark tour's Skip goes where the app
says, and its Back stands after its position with the same room as the other
buttons. A text button and a link in a `Text` answer a tap you can see. A
scrollbar's thumb gives way as its list is pulled past its end, and the event
calendar's today slides in from a year away rather than cutting there.

### Added

- **A theme can square everything.** `Shapes` takes `mark`, the corner of a
  `Checkbox` and a `Kbd`, and `lineCap`, how the library's drawn lines end: a
  progress ring, a spinner, a gauge's and a knob's arc, a timeline's rail, a
  pull-to-refresh arc and a chart's lines. `kontourShapes` takes `pillCap` and
  `lineCap` beside `capsuleCap`. `squareShapes()` is a square theme in one
  call, with three choices: `corner`, to take the sharpness off; `roundPills`,
  to keep avatars, switches, dots, spinners and progress rings round; and
  `lineCap`. A radio button stays round in any theme, since round is how it
  says it is not a checkbox. The gallery's theme picker has the square theme
  as *Square*, and its apps follow the picker.
- **A coach mark tour's Skip goes where the app says.** `rememberCoachmarkTour(skipTo = …)`
  takes a [`CoachmarkSkip`](https://docs.kontour.io/ui/components/coachmark): `ToLast`,
  the default and what Skip always did; `End`, which leaves the tour there and
  then, last step included; `to(step)`, on to a step of the app's choosing; or
  a rule of the app's own. Skip only goes forwards, and a bubble offers it only
  where it would go somewhere, never on the last step. `tour.skipTo(step)` jumps
  forwards for an app that drives the tour itself.
- **A scrollbar's thumb gives way while its list is pulled past its end.**
  Where the content overscrolls, Android's stretch or iOS's bounce, the thumb
  on `Modifier.scrollbar` stays against the end it has reached and gives up
  some of its length, up to half of it on a long pull, and has it back on the
  theme's spring once let go, as a phone's own scroll indicator does; a fling
  that reaches the end gives it a brief squish as the content bounces. It is
  read from the overscroll itself, which `KontourTheme` now keeps an account
  of: see *Changed*. Where nothing overscrolls, a desktop's, it stays as it
  is, and a pull that moves a sheet rather than its list leaves it whole.

### Changed

- **Every corner the library draws reads the theme.** These named their own
  radius and now take it from the shape scale, so a theme that squares the
  scale squares them too. The default theme draws them exactly as before,
  pixel for pixel:
  - from `capsule`: the ends of a `LinearProgress`, a `StepProgress`, a
    `Slider`'s and a `RangeSlider`'s track, a toast's countdown bar and a
    `ColourPicker`'s strips;
  - from `pill`: a slider's ticks, a `Scrollbar`'s thumb, a `Carousel`'s
    travelling page dot, a timeline's stops and the halo round the stop
    reached, a `Meter`'s and a `Gauge`'s thumb, a `ColourPicker`'s cursor, the
    dots on an `ActivityCalendar`, a month's days, a `YearGrid` and an
    `IndexScroller`, a `YearGrid`'s today ring, the time grid's now dot, and a
    redacted line of text;
  - round the `pill`: a `Spinner`, a `CircularProgress` and a
    `CircularStepProgress` run round a square in a square theme, and so does
    the pull-to-refresh arc, round its badge; a square step ring keeps its
    gaps clear of its corners;
  - from `mark`: a `Checkbox` and a `Kbd`, which were their own 6dp;
  - from `lineCap`: the line ends listed above, a timeline's dotted, dashed and
    solid connectors, and a `Meter`'s and a `Gauge`'s ticks, which follow
    their `cap`;
  - an `ActivityCalendar`'s cells, and a chart legend's swatches, are no
    rounder than `extraSmall`; a `NavExpansion` panel's corner no rounder
    than `container`; a selected `DocumentTabs` tab curves out into the page
    no further than its own corner.
- **A theme's shapes hold while they move.** A slider's or a switch's thumb
  pushed into the end of its track squashes as the theme's shape where that
  is squarer than round, rather than into an egg; the default thumb squashes
  as it did.
- **Grouped corners are no rounder than the group's.** Where grouped list rows,
  a `ButtonGroup`'s or a `SplitButton`'s buttons, or a run of `ChatBubble`s
  meet, the corner is 4dp (2dp in a button group) or the shape's own,
  whichever is smaller. A square theme's rows used to meet at rounded corners.
- **A square `ChatBubble`'s tail bends out of its side** from as high up as a
  round one's does. On a bubble whose corner was smaller than the tail, it was
  a spike out of the last half dp of the side.
- **A ring round a square corner is square.** `outset`, which a focus ring and
  a `Toolbar` use to sit round what they hold, leaves a square corner square.
  It used to round it by the gap.
- **`Meter` and `Gauge` default `cap` to the theme's `lineCap`**, round unless
  the theme says otherwise, and their ticks end as `cap` does. They were round
  whatever `cap` was.
- **A coach mark tour's Back follows its position** at the start of the
  bubble's row, on the left, or the right in a right-to-left language, with the
  same room round it as every other button. Skip stands beside Next. Back used
  to stand beside Next with Skip, and at the high contrast tier Skip's and
  Back's outlines overlapped; every button keeps a gap now.
- **A text button answers a tap you can see.** `TextButton` and
  `TextIconButton` draw a press as the accent's container behind the label,
  with the label in its `onContainer`, held for the same floor every other
  control's press has, so a quick tap shows. Before, the tint followed the
  press state, which a tap holds for less than a frame, as every press inside a
  scrolling column does. A hover is the ground alone, and only for a pointer
  that can hover. At high contrast a press inverts, to the accent's `solid`
  with `onSolid` on it. A `TextIconButton` also shrinks a little, as a ghost
  `IconButton` does, except under reduced motion. Nothing is laid out again:
  the button keeps its size and the words beside it stay where they were.
- **A link in a `Text` answers a press and a hover the same way**, behind just
  its own words, line by line, in the theme's `small` shape. A link that wraps
  is grounded on both of its lines, and a finger that lands on a link to
  scroll does not light it up. `LinkDefaults.styles()` no longer paints a
  background on hover or press: its `hoveredStyle` is `null` and its
  `pressedStyle` has no `background`, because `Text` draws both grounds for
  any link whose styles have a `pressedStyle`.

- **`KontourTheme` wraps the overscroll it finds.** The platform's
  `LocalOverscrollFactory` is provided again below the theme, wrapped so each
  effect keeps an account of how far it has taken its content past an end,
  which a scrollbar's thumb reads. The stretch and the bounce draw exactly as
  they did. See [Theming](https://docs.kontour.io/ui/theming).
- **The icons are Tabler 3.50.0**, from 3.49.0.1: `io.kontour:tabler-icons-outline` and `-filled`, which the library's own icons are drawn from.

### Fixed

- **The event calendar's today slides in from a year away.** In the month
  view, today pressed more than half a year from it cut straight there, where
  a nearer month scrolled; in the year view, the same past two years. The month
  or year it goes to now stands in just past the screen and slides in, as the
  date picker's far months do, so a jump of years looks like a step to the next
  month and is in place as soon as one would be. The header's arrows,
  `state.show` and `state.step` going as far do the same. Under reduced motion
  it still jumps.

### Breaking

- **`ActivityCalendarDefaults.CellShape` is composable**, because it reads the
  theme. A call from a composable compiles as it is; one from anywhere else
  reads it in a composable and passes it in.
- **`Shapes` has two more properties**, `mark` and `lineCap`, at the end. Source
  that builds a `Shapes` compiles as it is; a library compiled against the old
  constructor has to be rebuilt.
- **`rememberCoachmarkTour` takes `skipTo`**, after `showSkip`. It comes after
  the `vararg` of steps, so it can only be passed by name, and a call compiles
  as it is; a library compiled against the old signature has to be rebuilt.

---

## 0.5.1 — 29 October 2026

Less work on a slower phone, with nothing looking or moving differently, and
what testing on phones asked for: a marquee you can drag; arrows along a
timeline's leg, one at a time or a run of them like an escalator, and a
journey that can run back along the timeline, the arrows turning round with
it; a time picker whose wheels go round; and tooltips that go at a press
anywhere else and open on a button by touch, which they never did. Tooltips
and coach marks open where they fit whole, a list in a sheet bounces past its
end, a theme switch takes the controls with it, a menu's list let go from
still springs back, and a faded edge no longer shows what is under its
surface.

### Added

- **A marquee you can drag.** `Modifier.marquee(draggable = true)` lets a
  finger or a mouse pull the text sideways to read it at its own pace. Held, it
  stops. Let go, it coasts, then carries on after the pause and finishes the
  pass it was in. It is off by default, because it takes the sideways drag
  within the label from a pager or a row's swipe actions around it. Under
  reduced motion it still drags, and never sets off by itself.
- **Arrows along a timeline's leg.** `Timeline`, `HorizontalTimeline`,
  `TimelineList` and `BranchTimeline` take `progressMotion`, which shows the
  leg a journey is on with arrows towards the stop ahead instead of the band
  sweeping it: `TimelineMotion.Arrow`, one at a time along the whole leg, or
  `TimelineMotion.Arrows`, a run of them moving on together like an escalator.
  Each grows in at the stop behind and fades out at the next. Under reduced
  motion the arrows stand still on the part still to cover, and still say
  which way the journey is going.
- **A journey back along a timeline.** `Timeline`, `HorizontalTimeline`,
  `TimelineList` and `timelineList` take `progressReversed`: the journey runs
  from the last stop towards the first, a return trip on the same stops.
  `progress` is still counted from the first; the stops reached are the ones at
  and after it, and the band, the arrow and the run of arrows all run back.
  Turned round while the arrows move, they stop, turn in place on the bouncy
  spring a chevron turns on everywhere else, and set off the other way. All of
  it is worked out as the rail draws, from the frame clock, so nothing composes
  as it moves or turns.

### Changed

- **Less work on a slow phone, and nothing looks or moves differently.** Each
  of these was measured before and after, has a test that counts it, and leaves
  every screenshot as it was:
  - A control makes its press animations on its first press rather than when
    it appears, and a `Text` that is not redacted keeps no redaction state: a
    pressable control costs a quarter less to bring on screen, and a theme
    switch over a hundred of them a third less.
  - A text or search field recomposes nothing on a keystroke once it has text.
    A `Rating`'s fill and a `Knob` being turned no longer recompose every
    frame, and a row with `SwipeActions` is composed once as it scrolls in,
    not twice.
  - A collapsed `TopBar` following a list does no work as the page scrolls on,
    a one-line large title is not redrawn on each frame of a collapse, and a
    page sliding under `pageEffects`, or a pane dragged back in `:ui-nav3`, is
    moved rather than redrawn. Tab bars, nav bars and segmented controls stop
    asking for frames once their marker is still.
  - A menu, a popover, a sheet that does not recede or a dialog that cannot
    blur no longer redraws the page behind it on every frame it opens and
    closes, and a receding page's corners are worked out once and kept.
  - A `Chart` dragged or hovered no longer measures its labels again each
    frame, keeps its dashes, shapes and where its data lies, and recomposes
    only the places whose selection changed. A moving `Sparkline` keeps its
    paths.
  - A list's `fadingEdges` draws only its two fade strips into layers, and the
    list between them straight on: a frame of a full-height list scrolling
    took 78ms in the software renderer and takes 15ms.
  - A tab's, a filter chip's and a segment's label fades its colour as it
    draws rather than by composing every frame, a segmented control's thumb
    travels without composing, and content arriving through `revealOnScroll`
    no longer composes the page around it.
  - A dialog, a sheet or any other overlay is composed once as it opens, not
    a second time two frames later. It is composed where it is first
    measured, after its caller has had its say in the frame, so content that
    changes as it opens still shows the change. One thing follows: an
    `OverlayHost` measured for its intrinsic size is the size of its page,
    whatever is open over it, where an open dialog used to count.
- **A theme switch moves every control with it.** A button, a switch, a
  field, a tab, a chip and the rest each faded their colours over 150ms of
  their own after the theme changed, so with a theme that cuts — the default,
  and always under reduced motion — they faded behind a page that had already
  changed, and with `animateThemeChanges` they lagged the theme's own fade.
  They now change with the theme, on its frames. A control's own change,
  pressed or disabled or selected, fades as before.
- **Lists in a sheet bounce past their end.** A scrollable inside a draggable
  sheet was given no vertical overscroll, so the sheet answered a finger that
  had run out of list. That is still so at the top, where pulling down moves the
  sheet, but past the list's end, where nothing else can move, it bounces on iOS
  and stretches on Android as any other list does. Nothing changes on desktop,
  which has no overscroll.
- **Tooltips and coach marks open where they fit whole.** A tooltip, a
  `Modifier.coachmark` and each step of a `CoachmarkTour` used to be bounded to
  the side asked for whenever that side had room for a line or two, and scroll
  the rest, even when all of it would have fitted on the other side. They now
  open on the side asked for if they fit there whole, then on the other side,
  then beside the control, and scroll only when no side has room for all of
  it. Menus and popovers, which are meant to scroll, are as they were.
- **A tooltip goes at a press anywhere else.** A touch tooltip waited out its
  four seconds, or a tap on the control itself. However it opened, a press
  anywhere but on its control or on the tooltip now puts it away, and the
  press goes on to do what it was aimed at: a tap on the button beside it
  presses that button too. A tap on the tooltip leaves it open, as a plain
  tooltip does everywhere. A `Tooltip` the app shows is asked, through its
  `onDismissRequest`, as a dialog is.
- **A time picker's wheels go round.** `TimePicker` and `DateTimePicker` take
  `infinite`, true by default: past :59 comes :00 and past 23 comes 0, so 23:30
  to half past midnight is one row on rather than twenty-three back. On a
  12-hour clock the day period turns with the hour, so 11 PM turned on is
  12 AM, not noon. Only the wheel goes round: the minutes passing :00 leave the
  hour, and the hours passing midnight leave a date-time picker's day.
  `infinite = false` keeps the ends.

### Fixed

- **A tooltip on a button opens from a long press.** `Modifier.tooltip` on an
  `IconButton`, a `Button` or any control with a press of its own never opened
  by touch: the control kept the press, and the long press was looked for after
  it. It is watched ahead of the control now, as Compose's own `TooltipBox`
  does, and the lift that ends it is the tooltip's, so letting go does not press
  the button too. A tap on the control while its tooltip shows puts it away and
  presses the control.
- **A menu's list let go from still springs back.** Pulled past its end and
  held still before the finger lifted, a `Menu`'s, a `Select`'s or a
  `Combobox`'s list stayed stretched on Android and floating on iOS: the lift
  went unsaid to the overscroll when it came at no speed at all.
- **A `KeyValueList` in a `ListSection` lays out.** The list composed its rows
  while measuring them, in a `SubcomposeLayout`, and a section reads its body's
  row edges as it measures, which places the body early, before it was ready.
  It is plain layouts now: the label column is the widest label, asked of the
  rows, and nothing is composed while measuring. It no longer composes every
  label twice a measure, and a list asked for its intrinsic width answers
  rather than throwing.
- **A list under a following `TopBar` no longer shifts by a pixel as the bar
  collapses.** The bar's open height, which the list's top padding is, could
  come out a pixel taller on some frames of a collapse and back again.
- **A faded edge no longer shows what is under its surface.** A list's
  `fadingEdges` in a sheet over a map could erase the sheet's surface as well as
  its rows, and the map showed through the top of the sheet. The fade, a cut
  title's, a `TopBar`'s collapsing second line, a `WheelSelect`'s next row and a
  table's narrowed pinned columns each draw their erase in a layer of their own
  opened in the same drawing, rather than relying on a layer switched on beside
  it.

### Breaking

- **`Modifier.marquee` has a new parameter**, `draggable`, defaulted and
  last, so anything built against 0.5.0 recompiles; every call site still
  compiles as it is.
- **`Timeline`, `HorizontalTimeline`, `TimelineList`, `timelineList`,
  `BranchTimeline` and `branchTimeline` have a new parameter**,
  `progressMotion`, defaulted, straight after `progress`, and the first four
  `progressReversed` after that, so anything built against 0.5.0 recompiles. A
  call that names its arguments, as every one in these docs does, needs
  nothing. One that passes the argument after `progress` by position fails to
  compile rather than meaning something else, and names it. See
  [Migrating](migrating.md#name-the-argument-after-progress-on-a-timeline).
- **`TimePicker` and `DateTimePicker` have a new parameter**, `infinite`,
  defaulted, straight after `minuteStep`, so anything built against 0.5.0
  recompiles. A call that passes `now` after `minuteStep` by position names
  it; it fails to compile rather than meaning something else. See
  [Migrating](migrating.md#name-the-argument-after-minutestep-on-a-time-picker).

---

## 0.5.0 — 22 October 2026

Charts, in a module of their own, `io.kontour:ui-charts`: a `Chart` of lines,
areas, bars, points, ranges and rules, mixed as it needs, a `SectorChart` and a
`Sparkline`, each read out to a screen reader place by place and told apart by
more than colour, with a place to choose and a range or a box to mark. The fill
patterns they are told apart with are in `:ui` for any surface, and an event
calendar's events take them. Every glyph the library draws on its own is the
theme's, `Theme.icons`, for an app to replace.

And alongside them: [`DocumentTabs`](https://docs.kontour.io/ui/components/document-tabs), a browser's
or an editor's tabs; a list row you type into; a tooltip drawn as a card; a
step measured within itself, and steps of different lengths; pinned columns
that narrow as a table scrolls across; and a modal sheet that leaves the page
behind it where it is, over a map or a video. An event calendar's three days
swipe a day at a time, and outline where a carried event will land.

Then a round of fixes, much of it for a mouse, a wheel and a trackpad: a sheet
scrolls what is in it rather than opening, a swiped row is calmer and stays
inside its row, something carried follows the pointer, and a pointer passing
over something plays no haptic. And a good deal more is said to a screen reader
in the reader's own words: a sortable column, a command palette's arrows, a
coach mark, an activity calendar's cursor.

`SystemIcons` is `Theme.icons`, and a good many components,
`ComponentDefaults`, `Strings`, `CalendarEvent` and `Tooltip` have new
parameters — see **Breaking** and [Migrating](migrating.md#046-to-050). Side
sheets take the panel's corner, and a modal bottom sheet is wider on a wide
window — see **Changed**.

### Breaking

- **`SystemIcons` is a class, read as `Theme.icons`.** `SystemIcons.Close` is
  `Theme.icons.close`, every glyph in lower camel case, and
  `DatePickerDefaults.TodayIcon` is `Theme.icons.today`. `KontourTheme` and
  `ProvideTokens` take `icons`. See
  [Migrating](migrating.md#systemiconsclose-is-themeiconsclose).
- **Glyphs by default where there were none.** `SearchField`'s search and
  clear icons, `NavSearch`'s search icon, the password and secret fields'
  reveal, and `Accordion`'s and `ExpandingListItem`'s chevron default to
  `Theme.icons` rather than to `null`, so each has its control without being
  given a glyph. A side sheet's back is the chevron a top bar's is.
- **New parameters partway through.** `Select`, `MultiSelect` and `Combobox`
  have `chevron`; `FileField` `attachIcon` and `removeIcon`; `Stepper`
  `decrementIcon` and `incrementIcon`; `Pagination` `previousIcon` and
  `nextIcon`; `ToastHost` `dismissIcon`; `TopBar`, `SheetHeader`, `SideSheet`
  and `ModalSideSheet` `backIcon`; `EventCalendarDefaults.Header`
  `previousIcon`, `nextIcon` and `todayIcon`; `Table` `sortAscendingIcon` and
  `sortDescendingIcon`; `StepProgress` and `CircularStepProgress`
  `stepProgress` and `weights`; `KeyValueList` `compact`; and
  `ModalBottomSheet` and `ModalSideSheet` `recedes`, at the end of their
  looks, after `fadeUnder` and after `paneTitle`. Each is defaulted, so
  anything built against 0.4.5 recompiles, and a call that names its
  arguments needs nothing. One that passes the arguments after a new one by
  position names them: it fails to compile rather than meaning something
  else. See
  [Migrating](migrating.md#name-the-arguments-after-a-new-parameter).
- **`Table` has a new parameter**, `narrowStickyColumns`, defaulted, after
  `stickyColumns`, so anything built against 0.4.5 recompiles. A call that
  names its arguments, as every one in these docs does, needs nothing; one
  that passed `striped` by position still compiles, and narrows the pinned
  columns instead, so it names it. See
  [Migrating](migrating.md#table-has-narrowstickycolumns-after-stickycolumns).
- **`Tooltip` has a new parameter**, `style`, defaulted, before `content`, so
  anything built against 0.4.5 recompiles. A call that passes its content as
  the trailing lambda, as every one in these docs does, needs nothing.
- **`CalendarEvent` has a new parameter**, `pattern`, defaulted and last, so
  anything built against 0.4.5 recompiles; every call site still compiles as
  it is.
- **`ComponentDefaults` has `modalSheetMaxWidth`**, 560dp, at the end, so a
  theme built against 0.4.5 recompiles; one that names its arguments, or
  gives them by position, needs nothing.
- **`Strings` has new fields**, `labelledValue`, `selectAllRows`,
  `sortAscending`, `sortDescending`, `notSorted`, `showDay`, `moveLeft`,
  `moveRight`, `newTab`, `closeTab` and `moreOptions`, at the end, so an app
  that builds its own with named arguments needs nothing; one that passes
  them by position, or overrides `Strings.from`'s keys, recompiles. See
  [Migrating](migrating.md#046-to-050).

### Changed

- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s three days swipe a
  day at a time, and a carry shows where it will land.** Asked for: *"snap to
  any starting day, not just days that land on a multiple of 3"*. Let go, the
  three days come to rest on the day nearest where the finger left them,
  where a swipe used to turn a page of three or nothing; a flick carries them
  on as a fling would, at least a day and at most three. The title,
  `visibleDates` and the state's `date` go with them, and the arrows still
  step three from there. The week and the day page as they did.

  And asked for: *"can we show a faint outline of the event where we're going
  to drop the event?"* While an event is carried, an edge dragged or a new
  event drawn out, a faint dashed outline of it in its tone sits on the step it
  would land on, under the lifted copy, which leans toward the pointer off it.
  In the hours, the all-day strip and the month alike, in the event's shape,
  and at high contrast in the tone at full strength.
- **A modal bottom sheet is wider on a wide window, holds the page back the
  whole way, and costs less to draw.** It stops at
  `ComponentDefaults.modalSheetMaxWidth`, 560dp, rather than the 480 a
  `BottomSheet` beside the page keeps, at which it stood in the middle of a
  tablet as a narrow strip; set it to `sheetMaxWidth`'s for the old width.
  Once open it holds the page back and dims it the whole way at any detent,
  as a side sheet does, where at `Half` or a peek it did so only as far as it
  showed, with a corner part of the way between the screen's and the card's.
  And the black band round the receding page and its rounded corners, one
  screen-sized path cut and filled afresh on every frame the sheet arrived,
  left or was dragged, are four rectangles and four corner pieces now, cut
  once per step of the corner's ramp and drawn under each frame's scale. The
  picture is the same.
- **Side sheets take the panel's corner, 28dp**, not a sheet's 34. Facing the
  content in the middle of the window, a side sheet meets no device corner,
  and at 34dp its smoothed top corner crowded the title and the back button
  in it. `Theme.shapes.sideSheet` is `large.leadingCornersOnly()`; pass
  `shape` for the old corner.
- **Swipe actions are calmer under a trackpad and a wheel, and close at a
  scroll anywhere else.** A pan, a browser's pixel scroll, and on the desktop
  a Mac's trackpad, which comes as fractions of a wheel's notch and was
  moving the row two and a half times as far as a list, follow the fingers as
  a list on that platform scrolls, at `SwipeActionsDefaults.TrackpadGain`,
  0.6, so a small flick no longer carries the row past its actions. A pan or
  scroll is the row's only once it has gone a whole touch slop and twice as
  far across as up or down, and a pan let go is thrown open only at 1200dp/s.
  A mouse wheel's notches are as they were, and slow notches of a sideways
  wheel each still move the row.

  Carried past the point of no return by a scroll, the row runs its action at
  once, and the scroll a trackpad coasts on after the fingers lift no longer
  holds it there or cancels the settle under way. A sideways scroll keeps the
  whole of itself: its ups and downs no longer scroll the list out from under
  the row being swiped, until it has been let go of.

  And an open row closes at a scroll anywhere else, from a wheel or a trackpad,
  as it does at a press: a carousel, a table or a row of chips scrolled across,
  or the list scrolled down. Asked for as *"can we apply that too if you start
  side-scrolling somewhere else?"*. A finger's scroll starts with a press and
  always closed the row; a mouse's and a trackpad's left it open. Seen at the
  app's `OverlayHost`, as presses are. See [Swipe
  actions](https://docs.kontour.io/ui/components/swipe-actions).
- **A pointer passing over something plays no haptic.** A mouse or trackpad
  moving over a chart, a pie or anything else with no button down is silent,
  where a Mac's trackpad ticked under each place. A click, and a drag with
  the button held, still play.
- **A mouse picks things up deliberately.** On a reorderable row it goes a
  few dp first, and mostly up or down, as a swipe decides: at a mouse's own
  slop a pixel of jitter in a click picked the row up and lost the click, and
  a drag sideways lifted the row before the swipe inside it could take it. A
  grip still takes the mouse at once, and a mouse no longer waits for a hold
  because a touch was the last input used. And it picks things up with its
  own button only: a right press is a context menu's and a middle one closes
  a tab, where either dragged a row or a card away with it.
- **A drop list laid out as a row says "Move left" and "Move right"** to a
  screen reader, the other way round right to left, rather than a column's
  "Move up" and "Move down".
- **A nav bar's, a nav rail's and a tab bar's marker waits for the tap, and
  follows a mouse when the row scrolls.** A press on a destination or a tab
  no longer leans the marker toward it: switched between all day, its twitch
  toward each before it went looked eager. A drag still leans it as it goes,
  and a segmented control's thumb still leans toward a segment pressed. And a
  mouse drags a nav rail's or a tab bar's marker when the row scrolls, as it
  does when the row fits: a mouse scrolls the row with its wheel, so the drag
  has nothing to take from. A finger's drag along a row that scrolls still
  scrolls it.
- **A top bar opens as far as a wheel or a trackpad went** at a list's top,
  rather than all the way at the first piece of scroll the list declined,
  which made a slow trackpad scroll jump.
- **An index scroller shows its bubble for the letter a mouse rests on**,
  before it is clicked, and moves nothing until it is.
- **A lone coach mark is a tour's bubble.** `Modifier.coachmark` and a tour's
  steps drew their bubbles apart, and only the tour's way on was filled in
  the bubble's ink, where a ghost button on the accent read as words. "Got
  it" is filled now, and a tour's step scrolls when its words run past the
  room beside what it points at, as a lone mark's did.
- **An app on the web is about 18 KB smaller.** Six small regular expressions
  in the theme's formats, plurals and keyboard handling brought a
  regular-expression engine into every web app. Each is a loop now, with the
  same answers. `KontourTheme` alone costs 18,533 gzip bytes less, measured
  by the [`theme`
  probe](https://github.com/kontour-labs/ui/tree/main/probes).

### Added

- **Charts**, in their own module, `io.kontour:ui-charts`. A
  [`Chart`](https://docs.kontour.io/ui/components/chart) is made of marks, `line`, `area`, `bar`,
  `point`, `rectangle` and `rule`, as many and as mixed as it needs; a `bar`
  can run from `yStart` to `yEnd` for a range, `stem` draws dumbbells,
  lollipops and error bars, `box` box plots, from samples or from five
  numbers, and `cell` a heat map, shaded along `ChartColours.ramp`, with a
  scale and, with patterns on, its numbers written in its cells. Bars and
  areas stack, group or normalise, and `ChartStacking.Centred` makes a
  streamgraph. `SectorChart` draws a pie or a donut, and `Sparkline` a trend
  the size of a word.

  **Axes.** Number, date and category axes, and `ChartAxis.instant()` for
  moments ticked on a time zone's clock, all written by `Theme.formats`.
  `endYAxis` puts a second axis down the end edge, and what the content draws
  in `onEndAxis { }` is measured against it: two series in different units,
  each on its own scale, the end axis's labels on the start axis's gridlines.
  See [Chart](https://docs.kontour.io/ui/components/chart).

  **Told apart by more than colour.** Series take their colours from a palette
  chosen to stay apart under colour blindness, and with `showPatterns`, on at
  the high contrast tier and where the reader asks, a dash, a symbol and a
  hatching each as well. `seriesVisibility`, a `ChartSeriesVisibilityState`
  from `rememberChartSeriesVisibilityState()`, makes each entry in the legend a
  switch that hides its series and shows it again, the axes and stacks closing
  in on what is left; a hidden entry keeps a name that can be read, beside a
  hollow swatch, and the legend is off on a chart that is not `enabled`.

  **References beside the data.** `region` shades and names a span, a launch's
  fortnight or everything after today; `band` fills a forecast's or a day's
  range between two values at each place; and a `rule` up the plot is an event,
  its label in a pin above the plot, stacked where pins would touch. Each is
  said to a screen reader by its label and where it is.

  **Read out, and chosen.** A screen reader hears a summary and then each place
  along the chart, and a selection moves by touch, pointer, keys or screen
  reader; a `SectorChart` takes one too, chosen by tap, pointer, arrow keys or
  a screen reader on each sector's own node. `hoverSelection`, a
  `ChartHoverSelection`, says what a resting pointer does:
  `ExceptWhileDragging`, the default, chooses what it is over and pauses while
  a range is dragged out, `Always` keeps choosing under the drag, and `Never`
  leaves it to a click. `Modifier.onPressOutside`, below, lets a choice go at a
  tap elsewhere. `ChartDataTable` sets a chart's numbers out as a table, from
  the same axes and content, a row for each place and a column for each series,
  the end axis's too, for the readers a picture does not serve.

  **A range marked.** `rangeSelection`, from
  `rememberChartRangeSelectionState()`, lets a reader mark a stretch across the
  chart, or with `ChartRangeMode.Box` a box across and up for a scatter plot's
  points: a pointer drags, a finger holds and then drags, marking from exactly
  where it started to where it stops on any chart, and Shift and the arrows
  stretch one a place at a time from the selected place, or the first. Lines,
  areas and bands are whole exactly to its edges and points only where they are
  inside it, while bars, box plots, cells and rectangles are taken where it
  reaches into them; along categories it reports the same, and on a date axis
  the day each end falls in. While a range is marked, the marks outside it fade
  to 60%, 80% at the high contrast tier, and the fade comes and goes with the
  range. A finger's hold that starts one plays the long-press haptic, and the
  range shows at once as a line, a box as two crossing lines, opening as the
  finger moves; until then nothing is reported, said or faded. A chart with
  only a range leaves plain drags and the arrows to the page. A tap, on the
  chart or off it, or Escape lets go; a screen reader hears it with the place,
  in `ChartStrings.selectedRange` and `selectedBox`. Optional, and separate
  from `selection`. See [Chart](https://docs.kontour.io/ui/components/chart).

  **The tooltip is a card beside the selected place.** The place, quietly, over
  a row for each series with its value at the card's end, in figures of one
  width written to one number of digits, the total's too, so that they line up,
  and a stack's total under a rule; a name takes the room the figure leaves. It
  stands to the end of the place, or to its start where it does not fit, never
  over the bars and the line it reads out. Among bars the selected place is
  washed behind them, its whole width. A `SectorChart`'s stands over the
  pointer or the finger that chose its sector, moves with a pointer, and fades
  as the pointer leaves the circle. A touch's tooltip stays while the finger is
  down and goes four seconds after it lifts, and a tap on the place already
  chosen brings it back; a pointer that lands on the tooltip chooses the place
  under it; and a mouse leaving the chart takes the tooltip, and the place it
  rested on, with it. A line's value is ringed only where the line is, and a
  stacked area's only where it has some thickness. `tooltip` replaces what it
  says; the energy app's hours show one of their own. A chart that is not
  `enabled` still says what is chosen on it.

  **How they move.** A change of data moves from the old chart to the new, and
  a `Sparkline`'s line from the shape it had to the new one, except under
  reduced motion or with `animateData = false`. First data rises into place: a
  `Chart`'s marks rise from their baseline as its first data arrives, whether
  that is at once or after a wait while it loads, and a series added later
  rises too; a `Sparkline` draws itself in when its first values come, and
  under reduced motion each fades in. Along a date or number axis, a day that
  has gone goes down as the axis closes in.

  Moving between ways of drawing its data, a chart keeps its marks together. A
  stack rises as one from its foot. Bars leaving a stack for side by side
  narrow and move apart as they come down; a stack turned to shares takes its
  percent axis at once and each part moves to its share; and bars turned to a
  line or an area fade into it, the line going from their tops. Into a stack,
  bars side by side rise to their places first and then close up, and out of
  one they part first and then come down, so no part hangs over the one it
  lands on.

  **Drawn.** Bars, rectangles and sectors are cut with the library's squircle
  corners. A bar's end is rounded by how much of it another bar covers in each
  frame, so corners ease square as parts meet and round as they part, and a
  part within a corner's reach of its stack's end is cut from the whole stack's
  rounded outline, so a thin top part is not a cap on a square column. Bars
  along a date or a time axis end half a bar past the first and the last, as
  along a number axis. A rule's label sits at the first end of its line with no
  data under it, chosen from where the data is going, so it stays put while the
  data moves, and rules and regions, and a region's label, move with their
  axes. A legend whose entries hide series is laid out as one whose entries do
  not, and a touch just off an entry still reaches it. A sector at 100% is
  drawn as the whole circle, with no dividing line across it.
- **`FillPattern` for any surface**: the hatching, dots and cross-hatch a
  chart's series take as a second cue beside colour are in `:ui` now, with
  `Modifier.fillPattern` to draw one over any background and `PatternBrushes`
  for a canvas of an app's own. A `CalendarEvent` takes one as its `pattern`,
  drawn over its block and its bar. Beside the named ones (`Diagonal`,
  `Dots`, `CrossHatch`, `Grid` and the rest), `FillPattern.lines` takes a
  direction, a spacing and a weight, `FillPattern.dots` a spacing, a size and
  staggered rows, and `FillPattern.custom` repeats a tile you draw.
  `FillPatternDefaults` has the spacing and weight a pattern is drawn with
  and the order a chart's series take them in.
- **[`DocumentTabs`](https://docs.kontour.io/ui/components/document-tabs)**: open documents as a
  browser's or an editor's tabs. The selected one is raised and joined to its
  page by feet that curve into it; the others sit flat, each with a ×, and a
  "+" opens another. Tabs grow in as they open and shrink away as they close,
  and share the width down to a minimum and then scroll. Middle click, Delete
  (which hands the focus to the next tab, or the previous at the end), the
  arrow keys and a screen reader's actions all work, and
  `closeOnMiddleClick`, on by default, lets an app keep the middle button for
  itself.

  They drag along the strip with a detent at each place, or, with
  `movesBetweenStrips`, off it into another strip, as a split view's panes
  exchange them. Riding its strip, a tab stays on the line of the others,
  stretching a few dp towards a pull, and comes away only 64dp past the strip's
  edge; carried back, it is drawn onto a strip's line as it nears and taken in
  from the strip's height away, above, below or past its ends.

  `tabMenu` and `addMenu` are menus for a tab and for the "+", opened by a
  right click, a finger held still, Shift+F10 or the menu key, or a screen
  reader's "More options"; a right click does not choose the tab, and a tab
  held and moved is carried as before, closing its menu.
- **[`TextFieldListItem`](https://docs.kontour.io/ui/components/text-field-list-item)**: a list row
  you type into, with a `ListItem`'s ground, corners and `position`. A label
  at the start and the value at the end, or with no label the field from the
  start and its placeholder. A leading icon, a supporting or error line, a
  trailing slot, and `imeChain`. Focused, read-only or not, it takes a
  field's focused edge. `field` on `ListGroup` and `listGroup` draws one in
  place.
- **Steps of different lengths, and progress within a step.** `StepProgress`
  and `CircularStepProgress` take `weights`, one a step, for a short step
  before a long one, even by default as before; and `stepProgress`, from 0 to
  1 as `LinearProgress`'s `progress` is: the steps before the current one
  full, and the current one filled as far as it has got, in place of
  `working`'s bars. It defaults to `null`, which draws a step reached full as
  before. See [Progress](https://docs.kontour.io/ui/components/progress).
- **A tooltip drawn as a card, and its slots from the modifier.**
  `Tooltip(style = TooltipStyle.Card)` is a small card on the raised surface
  a menu takes, edged and shadowed, standing off what it is about with no
  arrow, for a few lines with figures in them; it opens on the other side
  where it does not fit whole on its own. A chart's tooltip is one. See
  [Tooltip](https://docs.kontour.io/ui/components/tooltip). And `Modifier.tooltip
  { … }` takes a tooltip's slots, an icon or a painter beside its words, as
  the component does.
- **`ModalBottomSheet(recedes = false)`**, and `ModalSideSheet`'s: the page
  behind stays where it is, still dimmed, for a screen with a map, a video or
  another platform view behind the sheet, which Android and iOS move on every
  frame of the shrink. See
  [`ModalBottomSheet`](https://docs.kontour.io/ui/components/modal-bottom-sheet).
- **`Table(narrowStickyColumns = true)`**: pinned columns narrow to about two
  thirds of their width over the first stretch of a scroll across, cut and
  faded at their ends, giving the scrolling columns the room, and widen again
  as the table returns to its start.
- **`KeyValueList(compact = true)`**, for a small container of its own: the
  rows take the style around them and the list is as wide as its rows.
- **`Theme.icons`**: every glyph the library draws on its own behalf,
  Tabler's unless `KontourTheme(icons = SystemIcons(…))` replaces some. A
  select's chevron, a toast's close, a stepper's minus and plus, a sorted
  column's arrow and a calendar's today were Tabler's and nothing else. The
  components that draw them also take them as parameters; see **Breaking**
  for which.
- **`bottomCornersOnly()`** and **`trailingCornersOnly()`** beside
  `topCornersOnly()` and `leadingCornersOnly()`, which the charts' bars use.
- **`Modifier.onPressOutside`**: told of a press anywhere but on its node,
  without taking it, for a selection that lets go when the reader taps
  elsewhere. A chart's selection and its range do.
- **`differentiateWithoutColour()`**, from iOS's *Differentiate Without
  Colour* and Android's colour correction, with
  `LocalDifferentiateWithoutColour` for an app's own answer.
- **For a module with words of its own beside `Theme.strings`**:
  `StringLookup.phrase`, a key's translation from an app's lookup, in its
  plural form where it has one and filled with its arguments, read as
  `Strings.from` reads its own; and `LocalPseudoLocale`, the pseudo-locale a
  `PseudoLocalised` is drawing in, or `null` outside one, so that the
  module's words follow it as `Theme.strings` does and the gallery's sweeps
  catch an English word there too. The charts' `ChartStrings` use both.
- **[Installing](https://docs.kontour.io/ui/installing) says what an app ships.**
  On the web, iOS and Android, a component or an icon the app never uses is
  not in it at all; on the desktop that needs ProGuard, and the section gives
  the one rule the library needs there.

### Fixed

- **A wheel or a trackpad over a half-height sheet scrolls what is in it, and
  its scrollbar fits what it shows.** A mouse wheel or a trackpad over a list
  in a sheet that was not fully open opened the sheet to full height first,
  and only then scrolled the list, as a finger dragging the list up does on a
  phone. It scrolls the list now, both ways, and the sheet stays where it is;
  a Mac's trackpad, which pans rather than scrolls, as well as a wheel. At
  the end of the list, if the sheet's content carries on below the screen, a
  turn further down opens the sheet a detent. A turn up at the list's top
  never closes the sheet or moves it down, a wheel or trackpad that stops
  never flings the sheet, even under a list with a fling of its own, and a
  scrollbar's thumb let go however fast leaves it where it is. A finger still
  opens the sheet first. See [Sheets](https://docs.kontour.io/ui/components/sheets).

  A sheet's content is as tall as the window at every detent, so at half height
  a list's lower half was below the screen, and so was its scrollbar: the thumb
  was sized for twice the list that could be seen, and ran off the bottom of
  the screen half way down. `Modifier.scrollbar` stops its track at the bottom
  of the screen now, at every detent and while the sheet is dragged between
  them.
- **A sheet or dialog and the keyboard keep together.** A field focused as
  its overlay arrived asked to be seen while it was still low on the screen,
  nothing in the overlay answered, and on Android the window panned
  everything, sheet and page, to show it. A request from inside an overlay
  now ends at the overlay: a field in a sheet the keyboard covers waits until
  the sheet has stopped, and is then scrolled clear by the content's own
  scroller, into the room the keyboard's padding makes, and the rest scrolls
  behind the keyboard.

  A sheet opening with the keyboard rises with it, where it stood still for the
  whole of the keyboard's slide and came up after it, while the page behind
  receded, came forward and receded again: the keyboard is the sheet's bottom
  padding, so the sheet's resting place moved on every frame of it, and each
  move started the sheet's slide again from rest. The slide now carries on
  towards wherever its detent has got to, and the page recedes once. And the
  keyboard goes as a sheet or dialog starts to leave, where it went when the
  overlay had finished leaving and its field had gone with it, a sheet's slide
  late; only when the focus is in the overlay.
- **A sheet drag the system takes away is not a throw.** Android sends a
  cancel to each part of a sheet in turn, and the drag could hear it before
  the part that tells a cancel from a lift: a pull the phone took for its own
  gesture was thrown on at the pull's speed, as much as a detent further than
  the finger had taken it. It settles where it is now.
- **A side sheet comes in from its own side right to left.** An end sheet in
  a right-to-left layout came in at the start, across the content it was
  meant to sit beside, rounded on the wrong edge and sliding the wrong way:
  its edge was worked out for the direction and then flipped again by the
  alignment and the slide. [`SideSheet`](https://docs.kontour.io/ui/components/side-sheet) and
  [`ModalSideSheet`](https://docs.kontour.io/ui/components/modal-side-sheet) are placed by the
  physical edge now.
- **An overlay shows content that changed as it opened.** A dialog, sheet,
  popover, menu or tooltip whose content changed in the frame it appeared
  could keep the content it opened with, from a caller in a `Scaffold`'s body
  or a lazy list, which is most screens: a rollback dialog stayed on
  "Comparing…" with its button disabled about one time in three. The host
  draws an overlay's content once more, a frame after it appears, from what
  it has been given since.
- **A dialog's buttons stack rather than break a word.** At large type in a
  narrow window, "Cancel" came out "Cance / l" and "Remove" "Remo / ve" in
  their halves of the row. Where one of them cannot fit its longest word, the
  buttons are a column, the answer first and the way out last; a label that
  wraps between its words stays in the row as before.
- **A submenu opened in place closes as it opened.** It opened on the theme's
  spring and closed on its fastest tween, so a long one collapsed its whole
  height in a fraction of the time it took to grow. It closes on the same
  spring now, and the menu beneath takes taps again as soon as it starts to.
- **A tooltip never takes a tap, and its arrow meets its bubble.** A
  tooltip's bubble scrolls, for text too long for its side at a large type
  size, and the scroller took every tap on the bubble whether it had anywhere
  to scroll or not, so a tap on whatever was under a
  [`Tooltip`](https://docs.kontour.io/ui/components/tooltip) went nowhere; it scrolls, and takes the
  pointer, only while its text overflows. And a tooltip's or a popover's
  arrow was kept one arrow's width from its panel's ends, while the panel's
  squircle corner curves away for further than that, so an arrow pushed to
  the end — a popover's beside a button at the window's edge — floated off
  its bubble. It is kept past the corner's whole curve now.
- **A [toast](https://docs.kontour.io/ui/components/toast) waiting behind the front one is never
  bigger than it.** A card pushed back by a newer toast turned into a pill by
  animating its size, so for the length of it a three-line card stood out
  round a one-line "Saved" on every side; and a pill is 72dp wide whatever is
  in front of it, so behind an "OK" it stood out at the sides for as long as
  the two were stacked. The ones behind are measured no bigger than the front
  card now, in the same pass as it, so a card pushed back takes the new one's
  size on the frame it arrives and only its peek shows. Brought back to the
  front, it grows back to its own size.
- **A toast waits for a reader who needs it to.** Its time follows Android's
  *Time to take action*, which someone using TalkBack or switch access sets
  so that anything with a control in it waits for them, and its clock stops
  while keyboard focus is on its action or its close, as it does under a
  finger or a pointer.
- **A swiped row stays inside its row, and shows its focus ring.** A
  [`SwipeActions`](https://docs.kontour.io/ui/components/swipe-actions) row slid open drew whatever
  it carried past its own edge, cut off only by what stood round it: the
  screen on a phone, and nothing in a list pane, where a chat swiped open on
  Pin drew its avatar, name and time over the conversation beside the list.
  The slide is clipped to the row's sides now. And the row's clip to its own
  shape cut away the ring a `ListItem` draws outside itself, so a keyboard's
  focus on a swipeable row showed nothing; the ring is drawn just inside the
  row there now.
- **A thing carried between drop targets follows the pointer.** Off one
  target and on its way to another, the carried copy was moved by a spring
  that each move started again, so it stood where it came away until the
  pointer stopped, as far as 680px behind it; it is drawn under the pointer
  on the frame of each move now, and only its jump off a target, or onto one,
  is eased. And it grows from where it is held as it lifts, so what is under
  the pointer stays there, where it grew from its middle and slid out from
  under it.
- **A drop list that refuses what is carried over it makes no room for it.**
  A full column moved its items aside for a card it was about to send home.
  It now shows the refusal and keeps its items where they are.
- **A reorderable row carried by its grip is no longer put down on the way.**
  On a touchscreen, a slow carry by the grip dropped the row after a crossing
  or two. The row moves with the finger, so its own long press saw a finger
  held still and came true half a second in, then took the carry from the
  grip. The row's hold now stands aside while the grip has the row.
- **A [segmented control](https://docs.kontour.io/ui/components/segmented-control)'s thumb and its
  shadow are there on the first frame the control is.** Scrolled into a lazy
  list, the thumb was missing for five frames and then faded in with its
  shadow cut square, the shadow whole about twelve frames late. A selection
  marker whose item is selected when its bar, rail or control first appears
  is drawn with it now, whole; one that turns up later, or under reduced
  motion, fades in with its shadow, the fade laid on each thing it draws
  rather than on an offscreen copy that cut the shadow away.
- **A large [top bar](https://docs.kontour.io/ui/components/top-bar) with
  no controls keeps room above its title.** With no back button, navigation
  or actions, a `Large` bar leaves its first line out, and the status bar was
  all that stood above the title: in a desktop window, with none, the title
  started on the window's top edge, higher than a `Small` bar's. It keeps
  `Theme.spacing.md` above it now, or the status bar where that is deeper,
  rather than both, so a bar on a phone is as it was. Collapsed, it is a
  `Small` bar as before.
- **Dragging a scrollbar collapses a large top bar as a scroll does.** The
  thumb moved its list past the scroll chain a collapsing bar listens on, so
  the bar stayed open over a list dragged to its middle. A drag of the thumb
  now goes through the chain, as a swipe does, and the bar settles when it is
  let go.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s events are hovered
  and pressed in their own shape.** The wash over an event was a capsule
  whatever the event was: on a block in the hours, cornered more squarely,
  the block's corners stood out past it, and on a bar or block that runs on
  into the next day or week, square at that end, it was round there. It is
  cut to the event now, square ends and all, and so is the focus ring. In the
  schedule the row's edge was drawn over the wash and the wash shrank under a
  press while the row stayed, so a press was a smaller box inside it; the
  wash covers the whole row now, which no longer shrinks, as a list's row
  does not.
- **A calendar's weekdays are whole at large type and in long-name
  languages.** A month and a week went to a weekday's letter only below a
  fixed column width, which held English at 100% and nothing else, so a
  longer name was cut at its column's edge; they measure the widest name now.
  A year's rows and the hours of a day grow with the type too. At 100% in
  English nothing moves.
- **A press on a field off its text puts the caret at the nearer end.** A
  press on a text field's leading icon or padding, or on a
  `TextFieldListItem`'s label, focused it with the caret wherever it was last
  left. It now goes to the end of the text nearer the press, and in a
  `TextArea` to the nearer end of the line level with it.
- **A selection is drawn over code and highlights.** Dragged across a
  sentence with `code` in it, a selection lit up the words either side and
  left the code looking unselected, though it was selected and copied. A
  span's background is now painted behind the selection rather than over it,
  for [`richText`](https://docs.kontour.io/ui/components/text)'s `code` and `highlight` and for any
  background a caller gives a span.
- **Numbers in other scripts animate.** `RelativeTimeText` looked for its
  number in the sentence as `toString()` writes it, which is not how it is
  written in Arabic-Indic digits or with a thousands separator, so it fell
  back to fading the whole sentence. `AnimatedCounter`'s cells were measured
  from Western digits and clipped wider ones.
- **What the library says is joined the reader's way.** A key-value row was
  read "label, value" with a comma written into the component, and a stat's
  supporting line and trend, and an activity day's meaning, were joined with
  an English ". ". The row is now `Strings.labelledValue`, and the rest go
  through `Strings.sentences`, as the parts around them already did. A
  table's select-all checkbox has its own `selectAllRows` rather than
  borrowing the text editor's `selectAll`, which some languages word
  differently.
- **A colour picker's swatch is named by its hex code as a unit.** In a
  right-to-left language the `#` took the line's direction and the code read
  "E53935#"; it is isolated now, as a badge's count is.
- **More is said to a screen reader, and said once.**

  A sortable column's header said nothing until it was the sort, so a reader
  could not tell it from one that sorts nothing, and its tap had no label. It
  is "Not sorted" until it is, and the tap is said as what it will do: "sort
  ascending", or "sort descending" on a column already sorted the other way.

  A schedule's day button had no name, and said the date as what pressing it
  does; it is named by the date now, and pressing it is `Strings.showDay`. Its
  column and today's ring grow with the type, where at 200% the number was cut.

  An activity calendar's grid is one stop for the keyboard, and the cursor
  moving inside it was drawn and never said; the day it is on, with its count
  and its mark, is now the grid's state.

  A command palette published its highlighted command as selected, so every
  arrow told a screen reader a choice had been made, and nothing said which
  command the arrows had reached. It is drawn as before and said politely from
  the field, "Saved trips, 2 of 3", or "No matching commands".

  A coach mark's bubble said its title and message, and then each again from
  the texts inside it, and its place in the tour as "2 / 5", which a screen
  reader reads as "two slash five". It is one sentence now, ending "2 of 5".

  And a drop zone turning a drag away said so with colour alone: taking it and
  refusing it were the same solid edge on a tinted ground, accent or danger.
  Refusing now shows `Theme.icons.danger` in place of the zone's icon.

---

## 0.4.6 — 21 October 2026

Two crashes, found in an app on 0.4.5, fixed by themselves ahead of 0.5.0.

### Fixed

- **A list on `rememberScrollbarListState()` no longer crashes an app as it
  leaves.** Leaving a page, a tab or a sheet while its list was still measuring
  its rows for the scrollbar could crash with "LayoutNode should be attached
  to an owner": the rows it held were let go of after the list had gone, and
  a frame already under way could still run work for it. Now they are
  forgotten with it, since the list's leaving disposes them, a row of a list
  that has gone is never let go of, and no work runs for a list that is
  leaving.
- **A `ListSection` in a lazy list no longer crashes a row's layout.** To
  inset its header and footer beside rows, a section asked its body for an
  alignment line while measuring, and Compose laid the body out to answer,
  placing its rows inside the section's measure. In a lazy list on Android
  that placed a node Compose had not filed: "LayoutNode … not found in
  RectList". The section now reads the line where it places the body.

---

## 0.4.5 — 16 October 2026

Smoother on iOS: clips and shadows on Skia's fast path, a scaffold that does
not recompose its screen as the keyboard or a top bar moves, and a floating
sheet that no longer masks itself again on every frame it is dragged. A sheet
caught on its way back holds where it was caught; a floating sheet keeps the
same margin at its foot as at its sides; a large or hero top bar no longer has
its page slide up under it on iOS. Selects draw their options with a slot, a
combobox's text can be selected, list sections line up with what they hold,
the default schemes' selected tint stands further off the page, a phone shows
a date-time picker's date and time together, and an event calendar's month
scrolls freely under a mouse's wheel.

And a round of fixes from an audit of the whole library: a modal sheet that may
not be hidden no longer hangs the app as it closes, a list beside a detail and
the screen inside a navigation suite keep their state, a control keeps its
press feedback through a change of input, sliders and ratings land where they
should, the text menu respects a field's rules, and a good deal less is
composed, measured or animated on every frame — a list in a floating sheet
above all, which was measured again on every frame the sheet moved.

Then a round from testing on phones: an event calendar's carried events keep
their shape and bring the rest of themselves along, a title runs on across a
swipe once rather than twice, the year flashes today, and an evening that ends
the next morning reads "22:30 – 06:15⁺¹". Long selects compose only what they
show, a drag on an open list stays in it, a rail's or a tab bar's marker drags
wherever its row fits, a pull to refresh knows where its list is, a dialog's
blur is cheaper to draw, and Android's back gesture keeps the screen's own
frame rate.

And after that: a [`SplitListItem`](https://docs.kontour.io/ui/components/split-list-item), two rows
side by side as one, with `split` in a `ListGroup`; wheels turned from the
keyboard and by a screen reader; menus that take the arrows and typing; a swipe
row's full-swipe action growing as the others give way; a dropped card landing
as it settles; and smoother curved edges and crisper grid lines on the web, the
desktop and iOS.

Last, from measuring the gallery on two phones: a busy page is no longer
composed whole while it arrives, a pull to refresh comes down with the finger,
an iOS fling stops where it stops being seen and a slow release does not
fling, and the patterns guide says what makes an app feel slow.

**It is the first release on Kontour's own Maven repository,
`https://maven.kontour.io`, which needs no token** — the library was on GitHub
Packages, which needed one even to read — and the documentation is public, with
a new [patterns](https://docs.kontour.io/ui/patterns) guide to the mistakes apps on the library tend to
make.

The repository moves, `PullToRefresh` takes its list's scroll state,
`NavBarMarkerDrag` is `NavMarkerDrag`, and `Select`, `MultiSelect`, `Combobox`,
`ListSection` and `Strings` have new parameters — see **Breaking** and
[Migrating](migrating.md). A scrollbar's list state measures its rows only
once the list is still, and on iOS a fling ends sooner and a slow release does
not fling — see **Changed**.

### Breaking

- **The library and its icons are on `https://maven.kontour.io`**, Kontour's own
  Maven repository, and no longer on GitHub Packages. It is public: no token, no
  `gpr.user`/`gpr.key`, nothing to set up in CI. An app swaps the
  `maven.pkg.github.com` repository and its credentials for
  `maven("https://maven.kontour.io")`, as the only source of `io.kontour` —
  [Installing](https://docs.kontour.io/ui/installing) and [Migrating](migrating.md#044-to-045)
  have the lines. Versions up to 0.4.4 stay on GitHub Packages only.
- **`Select`, `MultiSelect`, `Combobox` and `ListSection` have new
  parameters** — `valueContent` and `optionContent` on the three selects,
  `textInset` on the section — so anything built against 0.4.4 has to be
  recompiled. They are defaulted and come last, so every call site still
  compiles as it is.
- **`Strings` has new fields**, each defaulted: `inRange`, which a date range
  picker says of a day inside its range; `time`, a date-time picker's time row;
  and `endDayOffset`, `endDaysLater` and `untilTime`, for an event that ends on
  a later day than it starts. A `Strings(…)` written with its arguments by
  position, rather than by name, has to name them.
- **[`PullToRefresh`](https://docs.kontour.io/ui/components/pull-to-refresh) takes the content's
  `scrollState`**, third, after `onRefresh`: the `LazyListState`,
  `LazyGridState` or `ScrollState` of the list it holds, which says whether the
  list is at its top. Required, and `null` for content that does not scroll or
  whose state cannot be had, so leaving it out is a choice rather than an
  omission. Without it a mouse drag halfway down a list moved by its scrollbar,
  a key, `animateScrollToItem` or a restored position pulled to refresh —
  nothing Compose makes reachable says where a child is scrolled to.
- **`NavBarMarkerDrag` is `NavMarkerDrag`**, now taken by
  [`NavRail`](https://docs.kontour.io/ui/components/nav-rail), `ModalNavRail` and
  [`TabBar`](https://docs.kontour.io/ui/components/tab-bar) as well as `NavBar`; and
  [`NavigationSuiteScaffold`](https://docs.kontour.io/ui/components/navigation-suite-scaffold)'s
  `barMarkerDrag` is `markerDrag`, and reaches the rail and the modal rail too.

### Changed

- **`rememberScrollbarListState` measures its rows once the list is still.**
  It composed every row ahead from the first frame, each one whole, so a page
  of heavy rows — the gallery's date and time page — was composed in full while
  it arrived, and dropped frames on both phones. It now waits until the list
  has been still for 300ms, stops while it scrolls, and takes a row a frame.
  The thumb is exact a moment after the list comes to rest rather than within
  its first frames; until then it is estimated, as on a plain list.
- **On iOS, a slow release is not a fling, and a fling ends where it stops
  being seen.** The library's iOS fling flung every release however slow, and
  ran until 1px/s, two seconds of sub-pixel creep after a list looked still. A
  list's overscroll relaxes only when its fling returns, and a fling on an
  inner list at its top goes on moving the page round it, so a list pulled at
  its top and let go stayed stretched — for 4.2s on the gallery's Frames page,
  and for good if a touch cancelled the fling first. A release under 500px/s
  is handed back at once, as Compose's own iOS fling does, and a fling ends at
  30px/s, which gives up 15px of a throw.
- **The icons are Tabler 3.49.0.1**, from 3.49.0: the same icons,
  `io.kontour:tabler-icons-outline` and `-filled`, re-released by
  `kontour-labs/tabler` to `maven.kontour.io`.
- **Curved edges are smoother, and grid lines crisp.** Two causes of the rough
  look reported on the web, the desktop and iOS, where nothing about a
  component's shape or size changes:
  - Rows, buttons, chips, fields, menu rows, tabs and the rest clipped their
    content by the squircle's path and then filled the same path, so each edge
    pixel was smoothed twice and came out thinner and harder than one fill.
    They clip by the rounded rectangle a `Surface` already used, which sits
    within a fraction of a pixel of the squircle, and the squircle is drawn as
    the edge — once, smoothly, and cheaper to clip.
  - The calendar's day and hour lines and a table's column lines were centred
    on a pixel boundary, which draws a 1dp line as two pale pixels; and at a
    density of 1.25 or 1.5 a 1dp line is a fraction of a pixel too. They are
    whole pixels now, on whole pixels.
- **A [dropped](https://docs.kontour.io/ui/drag-and-drop) card lands as it settles into its place**, not
  a fraction of a second after. The drop waited for the card's flight to finish
  on a spring that ran on to a hundredth of a pixel, and for its shadow to come
  down: on a short flight, `onDrop` ran about a sixth of a second after the eye
  had seen the card arrive. The flight now ends within half a pixel of its
  place and the drop happens there, the shadow finishing beside it.
- **A [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) let go and caught again on its
  way back is held where the finger caught it**, and follows the finger from
  there. A full-height sheet pulled down, let go and pulled again before it was
  back went to the top anyway: a throw of the sheet's surface was not counted as
  the sheet moving, so the new finger had to travel the drag's slop first, and
  the throw carried the sheet home meanwhile. A finger laid on a moving sheet
  now holds it at once, and once the finger moves, the rest of that gesture is
  the sheet's, not a list's inside it; a press that does not move is left to
  whatever it is on.
  `SheetState.isMoving` is true through a throw of the sheet itself too.
- **A floating [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) keeps the same margin
  at its foot as at its sides**, 12dp by default: from the window's edge under
  iOS's home indicator or Android's gesture handle, which are drawn over the
  app, and above Android's three buttons or the keyboard rather than on them. It
  kept the larger of its margin and the window's inset, so on an iPhone it stood
  34dp off the bottom against 12 at the sides, and over three buttons it sat on
  the bar with no margin at all. Its content is handed the part of the bottom
  safe area it now stands in — 22dp on an iPhone, 12 over a gesture handle,
  none over three buttons or the keyboard — where it was handed none.
- **A floating [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) is cheaper to drag and
  to expand to the edges, on iOS most of all.** Its surface clipped its content
  to the squircle's path, and a sheet's height changes on every frame it is
  dragged, so the clip's mask was made again on every frame of a drag, over most
  of the window. It clips to a rounded rectangle with the same corners now, which
  Skia works out rather than masks; the ground and the edge are still the
  squircle, and the two differ by under half a dp at the corner.
- **A large or hero [top bar](https://docs.kontour.io/ui/components/top-bar) no longer has its page
  slide up under it on iOS.** On a page only just long enough to scroll, a push
  past its end went to iOS's rubber band, which moves the whole content: up
  under a bar that had not finished collapsing, or, for a hero following its
  list, under a bar left where the scroll had stopped. With `topBarCollapse` on
  the content, the bar takes that push itself, through a band as stiff as the
  system's, and the two come back together when the finger lifts. A hero that
  follows its list gets this with `Modifier.topBarCollapse(collapse)` on the
  list itself, ahead of its `verticalScroll`; without it the bar follows the
  list as before. A large bar over a page that cannot scroll at all opens again
  when the finger lifts, where it could be left collapsed over nothing. Android
  and the desktop are unchanged.
- **An open [combobox](https://docs.kontour.io/ui/components/combobox)'s field is a text box like any
  other.** A click or a tap in what has been typed moves the caret, a
  double-click or a double-tap selects a word, and a drag selects a run, without
  closing the list. The first press used to land on the list's scrim, which
  closed the list and threw away what had been typed. A press on the field
  around the text puts the caret in it; the chevron closes the list. A selection
  there is in the field's selection colour, and a right-click offers Copy and
  Cut. Its hint sits over the empty input, where the caret is, rather than at
  the far end of the field against the chevron.
- **A [list section](https://docs.kontour.io/ui/components/list-section)'s title and footer line up with
  what they sit beside.** Over rows they start 16dp in, where a row's content
  starts, as before. Over anything else — a paragraph, a field, a control, a
  card — they start at its edge. They were 16dp in whatever the section held, so
  over a paragraph the title hung in from a column that was not there. The title
  follows whatever is first in the section and the footer whatever is last; a
  row in `SwipeActions`, an open `DisclosureListItem` and an `ExpandingListItem`
  count as rows, and a row inside a padded card does not.
- **The default schemes' selected tint stands further off the page.**
  `accent.container` is `#E9D7FD` in light and `#3D2E50` in dark: 1.35:1 and
  1.52:1 from the page where it was 1.21 and 1.35, and 1.25 and 1.43 from the
  rows a selected row sits among, where it was 1.12 and 1.26. Selected chips,
  rows, pages, table rows and navigation items, and a focused filled field, all
  show it. The demo GTurbo scheme's is 1.40:1 from its page, from 1.11.
- **Dark's secondary text and control edges are lighter**, which is what made
  room for the tint. `contentMuted` is `#B2AABB` and `contentSubtle` `#A49CAC`,
  5.17:1 on a raised ground where it was 4.61; `outlineStrong`, and with it
  `inactive`, is `#847C8D`, 3.42:1 on a raised ground where it was 3.06. A
  switch's off track is 3.58:1 from its on track, where it was 4.01. In light,
  `outlineStrong` and `inactive` are `#7C7C7C` and `contentSubtle` `#616161`.
- **A [`DateTimePicker`](https://docs.kontour.io/ui/components/date-time-picker) shows the date and
  the time together at every width.** Side by side wherever a calendar of 40dp
  days, 8dp and the wheels as wide as they measure fit across — 390dp on a
  24-hour clock at the default type size, 453dp on a 12-hour one — and
  narrower, as UIKit's inline picker does: the calendar, and under it a row
  that says **Time** and the chosen time in a pill. Pressed, the pill opens the
  wheels, with **Now**, in a popover anchored to it. It replaces the segmented
  control that showed one half at a time below 560dp, which on a 12-hour clock
  was every phone. Only the width given decides, never the height. The pill is
  a button named "Time" that says its time; opened from the keyboard, the focus
  goes to the hour wheel and back to the pill as it closes. The wheels open into an
  `OverlayHost`, as a menu does.
- **A `DateTimePicker`'s wheels are narrower**: the hour and minute wheels as
  wide as their widest number with 12dp either side, about 48dp from 72, and
  the am/pm wheel as wide as its word. A `TimePicker`'s are as they were.
- **A date picker is 8dp shorter**: its header has no padding of its own past
  its arrows' touch targets, on `DatePicker`, `DateRangePicker` and
  `DateTimePicker` — 310dp on a phone, from 318. A `DateTimePicker`'s calendar
  and wheels are 8dp apart side by side, from 24.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s month scrolls freely
  under a mouse's wheel or a trackpad, and stays where it stops**, as a
  desktop's calendars do. Each turn of the wheel was slid on to the nearest week
  150ms after it stopped, which for a turn under half a week was back where it
  had been, so a slowly turned wheel went nowhere and a quick one lurched. A
  finger's swipe or fling still settles with a week at the top.
- **A [`Scaffold`](https://docs.kontour.io/ui/components/scaffold)'s padding is read in its layout, not
  its composition**, so the keyboard sliding up, or a large top bar collapsing
  over the list, re-measures the content rather than recomposing the whole
  screen on every frame. The padding handed to `content` is one object for the
  scaffold's life whose sides change; content that reads them in composition is
  recomposed a frame after they do.
- **`KontourIndication`'s `hoverEnabled` means "may draw a hover"**, and the
  hover still waits for an input that can hover. It used to draw a hover under
  any input; `kontourIndication()` behaves as before.
- **`WindowSizeClass.widthDp` and `heightDp` are documented as what they always
  were**: the window's size when its class last changed, not as it is now.
- **`dismissible` is read when the reader tries to dismiss, not when the overlay
  opened**, on [`ModalBottomSheet`](https://docs.kontour.io/ui/components/modal-bottom-sheet),
  [`Dialog`](https://docs.kontour.io/ui/components/dialog), [`ModalSideSheet`](https://docs.kontour.io/ui/components/modal-side-sheet)
  and [`CommandPalette`](https://docs.kontour.io/ui/components/command-palette). A sheet given
  `dismissible = !form.dirty` could still be tapped or backed away after typing,
  and the typing went with it; the other way round, it never became dismissible.
- **A sheet's [drag handle](https://docs.kontour.io/ui/components/sheets) offers only the actions that
  would do something**: expand where there is a taller detent, collapse where
  there is a shorter one, and dismiss where the user may put the sheet away. The
  default modal sheet offered two that did nothing, and no way to dismiss it.
- **A timed event that runs into a later day reads as a flight or a shift
  does.** A [schedule](https://docs.kontour.io/ui/components/event-calendar) shows it on each day it is
  on: "09:00 – 17:00⁺²" on its first, the end raised by the days it is on;
  "All day" between; and "Until 17:00" on its last. It said "All day" on every
  day, and an overnight event under a day long said its times on both. An end
  at the midnight that closes the first day is that day's: "18:00 – 00:00". A
  block in the hours shows "22:30 – 06:15⁺¹" too, and a screen reader hears
  "09:00 – 17:00, 2 days later", never "plus two".
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s year flashes today**
  when the header's today, or `state.showToday()`, is pressed, as its other
  views do: today's month is brought in first, even from elsewhere in the same
  year, which it was not, and flashes once it is there.
- **A carried event keeps its shape.** The copy a carry draws is square and out
  to the edge where the event runs on into another day, week or past midnight,
  and rounded only where it really ends, as it was before it was picked up; it
  was a capsule drawn in from both edges. Carried sideways in a day, three days,
  a week or a month, the rest of the event comes with it, its far end sliding
  into view, rather than the copy pulling away from the edge.
- **An all-day bar that runs on into the next page shows its title once as the
  pages slide.** The title stays where it is on the screen, and goes with the
  bar once the bar's end reaches it; both pages drew one each.
- **An event calendar's bar is on the same line on every day, three days and
  week it is in**, so swiped mid-way its two pieces meet. Each page packed its
  own bars, so a bar under one that had started before it was a line lower on
  one page than the next. The bars are packed across the whole calendar now,
  earliest first, each on the first line free on its first day — so now and
  then a page has an empty line above a bar run on from a busier day. The same
  holds in a month's weeks and a condensed list, and a bar past what a day has
  room for goes up to a free line rather than into the "+N".
- **An event calendar's all-day strip goes from one page's height to the next
  as far as a swipe has gone**, where it jumped to the taller page as a finger
  set off and back as the page came to rest; and a condensed page swiped in
  opens its list where the page beside it has scrolled to, so their lines are
  level, where it always opened at the top.
- **A [rail](https://docs.kontour.io/ui/components/nav-rail)'s marker can be dragged while the rail has
  nothing to scroll, and a [tab bar](https://docs.kontour.io/ui/components/tab-bar)'s while its tabs
  fit** — always, for a fixed bar — as a nav bar's could. A row that overflows
  scrolls as before. Asked as each drag begins, so a window resized or a tab
  added changes it. `markerDrag = NavMarkerDrag.Off` turns it off; a modal rail
  closes once a drag has chosen.
- **A [select](https://docs.kontour.io/ui/components/select), [multi-select](https://docs.kontour.io/ui/components/multi-select)
  or [combobox](https://docs.kontour.io/ui/components/combobox) of more than thirty options composes the
  ones it shows.** A select of 300 composed and measured every row as it opened
  — about 125ms on the desktop, where ten take 20 — and now takes about 30. It
  is as wide as before, settled as it opens from its options' words and not
  changed by scrolling; one whose options `optionContent` draws opens as wide as
  a menu goes. A screen reader is told how many options there are and where each
  is. Thirty or fewer are drawn as they were.
- **A wheel turns from the keyboard and from a screen reader.** A
  [`WheelPicker`](https://docs.kontour.io/ui/components/wheel-picker), and each wheel of a
  [`TimePicker`](https://docs.kontour.io/ui/components/time-picker) and a date-time picker, is a stop
  for Tab, where Tab went past every one: Up and Down turn it a row, round the
  ends of an endless one; Page Up and Page Down a face of rows; Home and End to
  its ends; and typing to the row that begins with what was typed — "17" on an
  hour wheel. A wheel clicked takes the keys, with a ring inside its band only
  when the focus came from the keyboard. A screen reader can turn it as an
  adjustable control, where it could only hear its value. A
  [`WheelSelect`](https://docs.kontour.io/ui/components/wheel-select)'s field turns its value from the
  keys, open or closed, and Escape folds its wheel.
- **Menus are walked from the keyboard.** In a
  [dropdown menu](https://docs.kontour.io/ui/components/dropdown-menu), a context menu and the lists of
  a [select](https://docs.kontour.io/ui/components/select), [multi-select](https://docs.kontour.io/ui/components/multi-select)
  and [combobox](https://docs.kontour.io/ui/components/combobox), Up and Down move between the rows that
  can be chosen and go round at the ends; Home and End go to the first and
  last; Page Up and Page Down a list's height; and typing goes to the row whose
  words begin with what was typed — "ma" to *Madagascar*, the same letter again
  to the next. Only Tab moved between rows before, which the docs did not say.
  A long list scrolls to the row the keys go to; in a combobox, typing in the
  list goes back to the field. A menu opened with a mouse holds the focus
  without a ring, so the next key moves about it, and Escape in a submenu puts
  the focus back on its row.
- **A select opens at its value.** A select, multi-select or combobox opens
  with the option it holds in the middle of its list, from its first frame,
  where it opened at the top; opened from the keyboard, the focus is on it.
  Escape, or an option picked with Enter, gives the focus back to the field.
- **A dialog's blurred backdrop is cheaper to draw on iOS, the desktop and the
  web.** A dialog that sits open costs nothing, but every frame drawn while it
  is open — its arrival, a caret blinking in it, a spinner, a clock on the page
  behind — blurred the whole app again at full size, since Skia keeps no
  blurred layer between frames. The app is now drawn at a quarter of its size
  for the blur and scaled back up: the same picture to within a few levels in
  255, at under half the cost on a software rasteriser. Android, and
  `BackdropStyle.BlurAndScale`, blur as before.
- **Carried past its actions, a [swipe row](https://docs.kontour.io/ui/components/swipe-actions)'s full
  swipe action grows and pushes the others aside.** Between the reveal and the
  point of no return the outermost action — the one letting go there will run —
  takes all the width the finger adds, and the others shrink to nothing as it
  does, so the strip is the outermost's by the time the line is crossed. They
  used to grow evenly up to the line and then fold away at once, which hid which
  action the swipe was heading for until it got there. A side where no action
  takes a full swipe still shares the width evenly.

### Added

- **[Patterns](https://docs.kontour.io/ui/patterns): how the pieces go together, and the mistakes that
  are easy to make.** A scroller padded instead of its content, which puts the
  scrollbar a page's margin in from the screen's edge; a theme or an overlay host
  per screen; rows grouped by hand, made pressable with `Modifier.clickable`, or
  wrapped in a card; a swipe row's shape in a group; pull to refresh and its
  list's state; literal colours and sizes; icons with no name; dialogs composed
  rather than shown; and what makes an app feel slow — the build being judged,
  and a moving value read in composition — and a coroutine kept in a gesture's
  pointer block, which crashes on iOS alone. Each with an example. The `Scaffold` page's
  own example applied the padding it said it handed over, and is a list's
  `contentPadding` now.
- **The documentation is public.** `docs.kontour.io/ui` and its Markdown for
  agents need no sign-in and no headers, and search engines may index them. The
  [Agents](https://docs.kontour.io/ui/agents) guide and its `CLAUDE.md` snippet drop the service token.
- **[Drag and drop](https://docs.kontour.io/ui/drag-and-drop) has a demo to press.** Two lanes whose
  cards reorder within one and carry across to the other, and a bin that takes a
  card from either: on the guide's own page, and on the gallery's Collections
  page. Knobs turn the drag handles off, so a card is held anywhere on it, and
  cap the second lane at two, so a third is seen turned away. The guide drew
  nothing before, and the gallery showed drag and drop only inside the board app.
- **[`SplitListItem`](https://docs.kontour.io/ui/components/split-list-item): two rows of a list side
  by side, as one row.** Each half is a `ListItem` of its own — its own press,
  selection, focus and screen-reader stop — joined as a group's rows are, with
  the hairline between them and the facing corners cut square, and it takes its
  outside corners from `position` like any row. `ListItemSplit` shares the
  width: `Halves`, `TwoToOne` and `OneToTwo`, `AutoSquare` and `SquareAuto` for a
  tile as wide as the row is tall beside the rest, or `ratio(start, end)`. Both
  halves are as tall as the taller, and a square grows with its row. Each half
  takes its own `containerColour` and `contentColour`, a row's by default. In a
  `ListGroup`, `split(ListItemSplit.Halves) { start { … }; end { … } }` adds one
  with its corners worked out like any other row's.
- **A [select](https://docs.kontour.io/ui/components/select)'s options can be drawn rather than named.**
  `optionContent`, the trailing lambda of `Select`,
  [`MultiSelect`](https://docs.kontour.io/ui/components/multi-select) and
  [`Combobox`](https://docs.kontour.io/ui/components/combobox), draws each option in the menu, and a
  select's value in its closed field, with `+"…"` and `+icon` and anything else:
  a face beside a name, a swatch beside a line. `valueContent` draws the closed
  field alone, for one that shows less than a row does; a `MultiSelect`'s is
  given the ticked set. Either is in the field's colour, and grey when it is
  disabled. `optionLabel` is still what a screen reader says for an option, and
  what a combobox matches typing against, whatever the slot draws.
- **`ListSection(textInset = …)`** sets where the title, supporting line and
  footer start, for a section whose content the automatic reading gets wrong;
  `0.dp` is flush whatever is inside. **`ListItemDefaults.ContentInset`** is how
  far in a row's content starts.

### Fixed

- **Scrolling and animating are cheaper on iOS throughout.** A squircle that is
  exactly a rounded rectangle — a circle: an avatar, a status dot, a radio ring
  — is handed to Skia as one, and every surface clips, and casts its shadow,
  with a rounded rectangle of its corners, where each was a path Skia masks; the
  ground and the edge are still drawn as the squircle. A pointer's hover shape,
  inert on iOS, is no longer a node on every control there. An opening
  `ExpandingListItem` or `DisclosureListItem` no longer composes its rows again
  on every frame; a swipe action's button no longer composes again for every
  width it passes through; a chat bubble makes its outline once per size rather
  than three times; a large title is drawn offscreen only while its second line
  is being cut away; and a sheet works out how collapsed it is without making a
  list on every frame.
- **[Pull to refresh](https://docs.kontour.io/ui/components/pull-to-refresh) comes down with the
  finger.** The content chased the pull on a spring, restarted on every move,
  so it trailed a steady pull by 27px and caught up only when the finger
  stopped — and setting the spring's target recomposed the container on every
  pointer event. It follows the finger exactly now, and springs only on the way
  home.
- **Lighter in places that are drawn every frame.** A
  [wheel select](https://docs.kontour.io/ui/components/wheel-select)'s drum renders offscreen only while
  it has a sliver to fade, as fading edges already did; a
  [text field](https://docs.kontour.io/ui/components/text-field) no longer resolves seven font
  resources on every composition for an answer only the web uses; a
  `Modifier.concentric` clip goes through the same rounded-rectangle stand-in
  as every other clip; and a menu under an opening submenu works out whether
  it is covered once rather than on every frame.

**Sheets and overlays**

- **Closing a [modal bottom sheet](https://docs.kontour.io/ui/components/modal-bottom-sheet) that may not
  be hidden no longer hangs the app.** A sheet with no hidden detent, or one
  refusing it through `confirmDetentChange` once open, turned down every `hide()`
  without moving, and the close went round again without yielding the main
  thread. It now leaves without a slide.
- **A list in a floating [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) is no longer
  measured again on every frame the sheet moves.** The padding the sheet hands
  its content was read from the sheet's position, so every frame of every drag,
  settle, open and close re-measured a `LazyColumn` given it as `contentPadding`,
  though it only changes across the morph to an edge sheet.
- **A button in a moving sheet answers a tap.** Every open is a moving sheet, so
  a tap as one opened, or settled, did nothing.
- **A [modal bottom sheet](https://docs.kontour.io/ui/components/modal-bottom-sheet) opened again comes
  back as it came the first time.** Reopened under reduced motion during its
  fade out, it and its scrim stayed translucent; reopened after the window had
  grown while it was closed, it slid up from the middle of the screen.
- **A request made before a sheet has been laid out arrives as asked.**
  `expand()` on a sheet whose `Expanded` is its peek left it hidden while it
  reported itself open — for a modal, a scrim over nothing — and `snapTo` before
  the first layout slid there instead of snapping.
- **A [dialog](https://docs.kontour.io/ui/components/dialog) reports a scrim tap or back to the
  `onDismissRequest` it has now**, where it reported to the one it opened with.
- **Closed [tooltips](https://docs.kontour.io/ui/components/tooltip), [popovers](https://docs.kontour.io/ui/components/popover),
  dropdown menus and coach marks no longer recompose on every frame their page
  scrolls**; an open anchored overlay no longer recomposes as its anchor moves; a
  pending [coach mark](https://docs.kontour.io/ui/components/coachmark) no longer recomposes its screen
  on every frame, which kept an app from ever going idle; and an open menu
  follows a field that changes width.
- **The app's own `ToastHostState.dismiss(id)` no longer buys the other
  [toasts](https://docs.kontour.io/ui/components/toast) time.** Only a toast the reader sends away tops
  the rest up by `ToastDefaults.ClearedGrace`.
- **A drag on an open menu's list no longer scrolls the page under it.** Where
  an `OverlayHost` sits in a page that scrolls — a card, a pane, a stage with a
  host of its own — a drag on a [combobox](https://docs.kontour.io/ui/components/combobox)'s or a
  [select](https://docs.kontour.io/ui/components/select)'s list handed the page whatever the list did
  not use: all of it, for a list that fits, and the rest of a drag past its end.
  The drag is the list's now, with its stretch or bounce at the ends, and a
  wheel's turn stops at the list too. A drag on a combobox's field still scrolls
  the page, as on any field.
- **An arrow meets its bubble along the bubble's own edge.** The
  [index scroller](https://docs.kontour.io/ui/components/index-scroller)'s bubble, one letter in a
  squircle, is very nearly round, and its arrow's base sat on the bubble's
  bounding box: its corners stood out past the side, which had already curved
  away, as a small ledge either side. A tooltip's, a popover's or a coach
  mark's arrow is now cut along its panel's outline, so on a curve it runs into
  the curve; on a straight side it is drawn exactly as before.

**Navigation and layout**

- **A list beside a detail keeps its place on one pane.** On a phone, opening an
  item in a `ListDetailPaneScaffold` and coming back put the list at its top, and
  so did a window narrowing to one pane with an item open. What the list keeps in
  `rememberSaveable` — a `rememberLazyListState`'s position, a search being typed
  — now survives its time away; what it keeps in plain `remember` still starts
  again.
- **The screen inside a [`NavigationSuiteScaffold`](https://docs.kontour.io/ui/components/navigation-suite-scaffold)
  carries on when the bar becomes a rail.** A phone turned on its side, a
  foldable opened or a window dragged past 600dp started the whole content again,
  its saved state and scroll positions with it. Its bar's padding is also right
  from the first frame, where it was a 44–48dp guess for one frame — under a
  floating bar of about 96dp on an iPhone.
- **A [`Scaffold`](https://docs.kontour.io/ui/components/scaffold)'s content no longer trails a moving
  bar by a frame on Android.** The padding written as a top bar collapsed or the
  keyboard rose was announced only after the frame, so a list not otherwise
  dirty was laid out against the previous frame's padding.
- **A pane split's seam follows a drag after the app changes
  `supportingWeight`**, where it stood still under the finger, and **one set from
  a screen reader goes where it was asked**: `setProgress` moved it as if the
  window were 1000px wide, under a published range the drag did not use.
- **`Transitions.sharedAxis` goes forward the way the line reads.** In right to
  left, a step forward along X came in from the right.
- **A large or hero [top bar](https://docs.kontour.io/ui/components/top-bar)'s push on iOS is let go of
  however the gesture ends.** Content swapped away mid-push left the push held
  and the next press misread; a bar saved mid-push came back part-way; a list
  merely at its end under an open bar was taken for one that cannot scroll; and a
  release back towards the start stopped the list dead rather than flinging it
  back. `topBarCollapse` round a box holding both the bar and its list now
  leaves the bar where it is.
- **An in-app language written the other way from the device's no longer resets
  the app.** Switching `KontourTheme(locale = …)` between English and Arabic
  disposed the whole application and built it again.

**Controls**

- **A control no longer loses its press and hover feedback after something
  changes under a finger.** The first touch after using a mouse, or a theme or
  contrast change with a pointer over a control, left it unable to show a press
  or a hover again. Each press is now matched to its own release, and a control
  taken back from a lazy list's pool starts unpressed. Moving between the mouse,
  the keyboard and the screen also no longer recomposes every control on screen.
- **A slider or range slider over a range with no width no longer throws**, on a
  tap, a key or a screen reader's `setProgress`. **A slider's keys and
  `setProgress` land on a step**, as a drag does: a stepped slider at 0.33 went to
  0.58 on Right, and seven presses up a ten-notch slider arrived at 0.70000005.
  **The end of a slider's track is the end of its range, exactly**: a drag to the
  end of `0.3f..1.9f` reported 1.8999999, and one of `-273.15f..0.7f` a value
  outside the range. Sliders also no longer subcompose on every frame of a drag.
- **A range slider's keys build on the range the app holds**, where the next key
  built on the range the last one reported and the other thumb jumped back; and a
  `minDistance` that is a whole number of steps is no longer rounded up by one.
- **A right-to-left [`Rating`](https://docs.kontour.io/ui/components/rating) scores the star tapped**: a
  tap on the first star cleared the score, and the last scored one. **Only the
  scored star says it is selected**, as one radio button of a group; every
  filled star did. Given an `interactionSource`, it rings only the focused star.
- **A switch in a disabled `SelectionRow` can no longer be dragged.**
- **The text menu respects the field.** Paste and Cut go through the field's
  input filter, so pasting `12ab` into a `NumberField` does nothing, as typing it
  would; and a masked `PasswordField` or `SecretField` no longer offers Copy or
  Cut.
- **A [combobox](https://docs.kontour.io/ui/components/combobox) works from the keyboard and a screen
  reader**: opened from the keyboard, the focus stays in its field so typing
  narrows the list, and Down moves into it; a screen reader can close it from the
  field. Closed with `SelectState.collapse()` it forgets its search, and its rows
  stay with their options as the list narrows.
- **A select's "Other" box keeps what was typed when the app is slow to echo
  it.** A late `otherText` of `a` deleted the `b` typed after it.
- **A focus ring no longer starts a collector on a control that cannot be
  focused**, and a closed `WheelSelect` no longer recomposes on every frame its
  page scrolls.
- **A wheel turned by a tap under reduced motion says it has come to rest.** The
  turn is a jump there, which the wheel never saw move, so
  `onSelectedIndexChangeFinished` — and a `TimePicker`'s or a `WheelSelect`'s
  `onValueChangeFinished` — was never called for it.

**Lists and display**

- **A [carousel](https://docs.kontour.io/ui/components/carousel) follows a page count taken from a
  parameter**, where it kept the first lambda it was given — a list that grew
  showed only its first pages, and one that shrank threw. **A
  [thumbnail strip](https://docs.kontour.io/ui/components/thumbnail-strip) follows its carousel's page
  count too**, and no longer places each thumbnail as its neighbour for a frame
  when its width changes.
- **A full [swipe](https://docs.kontour.io/ui/components/swipe-actions) whose row is tapped on its way
  home still lets the next one run.** The tick stayed drawn, and every full swipe
  after it went to the edge and ran nothing. A row composed open shows its
  actions' icons and labels at once, where they faded in.
- **A [reorderable row](https://docs.kontour.io/ui/components/reorderable-item) carried over a header
  or footer stays where it was**, where the last row over a footer reported a
  move past the end and the documented `add(to, removeAt(from))` threw.
- **A disabled reorderable row or swipe row offers a screen reader none of its
  moves or actions**, where it offered and ran them.
- **An [expanding list item](https://docs.kontour.io/ui/components/expanding-list-item)'s rows follow a
  state its builder reads** — `if (signedIn) item("Sign out")` — which this
  release's own change had frozen.
- **A row added to an open [FAB menu](https://docs.kontour.io/ui/components/fab-menu) is shown**, where
  the menu threw.
- **A drop's `fromIndex` is where the carried item is when it lands**, found by
  its key: a list that changed during the carry had `removeAt(fromIndex)` take out
  the row beside it.
- **A [list section](https://docs.kontour.io/ui/components/list-section) of a fixed height gives a
  `weight` what its header and footer leave**, where the footer was drawn below
  the section, and its intrinsic height counts a title at the rows' inset.
- **A [scrollbar](https://docs.kontour.io/ui/components/scrollbar) on a long lazy list costs the same at
  the foot as at the top**, where it summed every row above on each look, several
  times a frame.
- **A `Card` keeps its content when its padding changes between even and uneven,
  or when its `onClick` comes and goes.**
- **Everything in a `Redacted` block shimmers as one**, from one animation where
  each text and icon ran its own, and a row arriving later no longer sweeps out of
  step.
- **A surface's clip matches its squircle when a corner is too big for its box**,
  and a `SquircleShape` with a negative smoothing is drawn as one curve
  everywhere.

**Dates and the calendar**

- **A [time picker](https://docs.kontour.io/ui/components/time-picker) given a time past its last
  minute step keeps its hour.** At 9:58 by fives it opened on :00 and reported
  9:00 before anything was touched; it opens on 9:55.
- **Now on a [date and time picker](https://docs.kontour.io/ui/components/date-time-picker) that cannot
  take tomorrow stops at the end of today**, where at 23:58 by fives it gave 00:00
  today, a day before now.
- **[`RelativeTimeText`](https://docs.kontour.io/ui/components/relative-time-text) reads the time left
  off the clock.** It added up the delays it had slept, so an app back from the
  background showed a countdown that had counted none of that time, and above a
  minute it ticked every twenty seconds, so "in 2 min" stayed up with fewer than
  two left.
- **A [date picker](https://docs.kontour.io/ui/components/date-picker) keeps the month it was paged to**
  through rotation, process death and being scrolled out of a list.
- **A [date range picker](https://docs.kontour.io/ui/components/date-range-picker)'s days say where in
  the range they are**: "Range start", "In range", "Range end".
- **An [activity calendar](https://docs.kontour.io/ui/components/activity-calendar) read right to left
  keeps the keyboard's day in view**, where it scrolled to the oldest weeks.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s line or bar picked up
  from the keyboard is carried by days, as a pointer carries it**, where up and
  down moved its time unseen; in a month they now move it a week. A move or a
  resize of an all-day or several-day event is read out with its days, where it
  said "00:00 – 00:00" and never its new end.
- **An event calendar no longer composes every day and event again each
  minute**, nor writes every day's and event's place again on every frame it
  scrolls, and a wheel's turn on its month no longer hands what is left of its
  speed to the page round it.

**Platforms**

- **A swipe back let go on a 120Hz screen no longer jumps on its first frame**,
  on iOS, and **Android's back gesture finishes at the screen's own frame
  rate**: the relayed release was timed as if every screen ran at 60Hz, so on a
  90Hz or 120Hz phone the page jumped about two frames' worth as it was let go.
  The frame is measured during the gesture, and the release's first frame, its
  shortest length and the shortest swipe whose speed is read all use it.
- **A rumble in the browser no longer starts again on an update after it has
  ended**, and ended rumbles are cleared away.
- **A desktop app no longer keeps a growing list of every appearance its theme
  reported**, and a theme cross-fade no longer recomposes `KontourTheme` itself
  on every frame.

---

## 0.4.4 — 11 October 2026

An event calendar that scrolls through its months and years, zooms its month
under two fingers, and shows three days, several weeks at once or a schedule,
with icons on its events and a header that fits a phone. A filmstrip for a
carousel, a countdown on a toast, icons and folded stops on a timeline, and a
back button in a sheet header. Sheets that move only on a flick that is meant,
let a carousel inside them have its swipe, always report being put away, and
drag a floating sheet without stutter.

A date picker's days are decorated with one `DayDecoration`, `CalendarView` has
two more views, a few arguments passed by position need naming, and anything
built against 0.4.3 has to be recompiled — see **Breaking**, and
[Migrating](migrating.md#043-to-044). Several things look or behave differently
without any change: an event calendar offers six views, in a menu where its
header is narrow; its month and year scroll up and down rather than paging; its
overlapping events lie over each other; a bottom sheet moves only on a
deliberate flick, one detent unless it is thrown hard, and lets a swipe across
something inside it be that thing's; and swipe actions in a reorderable row wait
for the finger to go 24dp across.

### Breaking

- **`CalendarView` has two more views, `ThreeDays` and `Schedule`**, so a `when`
  that names every view needs a branch for each — see
  [Migrating](migrating.md#a-when-over-calendarview-has-two-more-branches).
  `EventCalendar`, `EventCalendarDefaults.Header`, `CalendarEvent`,
  `rememberEventCalendarState`, `ToastHost`, `SheetHeader`, `TimelineItem`, a
  timeline's `item` and `Strings` have new parameters, so anything built against
  0.4.3 has to be recompiled.
- **A date picker's days are decorated with one
  [`DayDecoration`](https://docs.kontour.io/ui/components/calendar-month)**, by
  `decorationFor`, in place of `markerFor`, `containerColourFor` and
  `annotationFor` and its `DayAnnotation`, on `DatePicker`, `DateRangePicker`,
  `DateTimePicker` and `CalendarMonth` — see
  [Migrating](migrating.md#a-date-pickers-days-are-decorated-with-one-daydecoration).
  It has more than one dot, an icon beside the text, and `keepColours`, which
  keeps them on a chosen day, where they took its ink. `showDecorationLine =
  false` keeps the weeks their height for a calendar that only draws dots.
- **A few arguments passed by position need naming**, where a new parameter now
  comes before them: a `TimelineItem`'s `nodeSize` and those after it, a
  timeline `item`'s `connector` and after, `ToastHost`'s `windowInsets`,
  `SheetHeader`'s `actions`, `EventCalendar`'s `formats` and after, and the
  arguments after `isDateSelectable` on the date pickers and `CalendarMonth` —
  see [Migrating](migrating.md#a-few-arguments-passed-by-position-need-naming).
  Named arguments, which every example uses, are unaffected.

### Changed

- **Kontour UI is open source, under the [Apache License
  2.0](https://www.apache.org/licenses/LICENSE-2.0).** It was all rights
  reserved. The packages are public; GitHub Packages still asks for a token with
  `read:packages` to download them, now any GitHub account's. The fonts `:ui`
  bundles and the CLDR plural rules keep their own licences, listed in `NOTICE`.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar) offers six views**:
  `EventCalendarDefaults.Views` gains three days and the schedule, so an
  existing calendar's switcher has them too, and a header too narrow for every
  view side by side offers them in a menu. Pass `views` to keep the four it had.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s year scrolls up and down
  through the years**, each year's months under its number, instead of paging
  sideways a year at a time; the year most on screen is the one the title and
  the state are about. Its months are drawn whole, so every month on screen is
  there at once — they came in one after another. A screen reader reaches each
  month as one stop, read with how many of its days are busy, and its days in
  the month it opens; before, each day was a stop.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s month scrolls up and
  down by the week**, as Apple's calendar does, instead of paging sideways a
  month at a time. Every row is the same height — six weeks to the box — so the
  weeks sit under each other from one month into the next, and a scroll or a
  fling settles with a week at the top. The month most on screen is the one the
  title, the state's `date` and the quieter days are about; the header's arrows,
  Page Up and Page Down and `state.step` scroll to that month's first week. An
  event carried near the top or the foot scrolls the weeks with it, staying
  under the finger, as the hours do, in place of the arrow at the side.
  `visibleDates` in the month also covers any weeks either side scrolled into
  view.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s overlapping events are
  laid over each other** in the day and week views when one starts below the
  other's title, as Google's calendar does: a little in from its start edge,
  ringed, and most of the day wide. Before, each took a lane of its own, and
  three in a week's narrow day were a letter wide apiece. Events that start
  together still go side by side.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s titles show more of
  themselves.** A month's line is in a slightly smaller type, and in a narrow
  day gives up its time, then its dot, before its title. A title cut short fades
  out instead of ending in "…". In the hours a title wraps over every line its
  event is tall, not two. A busy day's "+N" is a row the size of its events, in
  line with them, rather than text under them; in the week's all-day strip too.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s event that runs on past
  what a view shows is square on that side, and runs through the line there**,
  so a bar across two weeks, or a block across midnight, reads as one event in
  two pieces. It is rounded, and stops short of the line, only where it really
  ends.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s arrow at the side of the
  days is level with a mouse's pointer** while an event is carried. It was 40dp
  above it, which is for a fingertip; under a finger it still is.
- **A [bottom sheet](https://docs.kontour.io/ui/components/sheets) moves only on a flick that is
  meant.** A release goes to the detent nearest where its throw would carry the
  sheet, projected a fifth of a second, and past the next detent only at
  5000dp/s or more — so an ordinary flick down from the top stops at the middle,
  and a hard one still closes it in one. It counts as a throw only once the
  finger has run about seven and a half millimetres (48dp) one way, at 300dp/s
  or more; a throw of the sheet itself, by its handle or its surface, counted
  from 125dp/s. Any flick over the floor used to move a whole detent, projected
  half a second, so a sheet went away on a finger moved by accident and an
  ordinary flick from the top went straight past the middle.
- **A floating [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet)'s content widens with
  it as it fills to the sides**, to the whole width of the edge sheet it becomes
  at the top. It was held at its floating width, so the surface grew past it and
  an expanded sheet kept a floating margin inside its sides.
- **A [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet)'s content fades out a little
  higher above a part pinned to its foot**, 24dp rather than 16dp, so the
  buttons read as standing over what scrolls behind them.
- **A [toast](https://docs.kontour.io/ui/components/toast)'s clock stops while a mouse's pointer rests
  on it**, as it already did while a finger held the stack, so one being read is
  not taken away.

### Added

- **[`ThumbnailStrip`](https://docs.kontour.io/ui/components/thumbnail-strip)**: a carousel's pages as a
  photo app's filmstrip, the current one wide in the middle — its photo's own
  shape, with `thumbnailAspectRatio`, between a thumbnail's width and a
  panorama's, and a photo narrower than a thumbnail shown whole between black
  bars. Dragged, it scrubs through the pages with the carousel following; a
  thumbnail pressed, an arrow key or a screen reader's action goes to its page.
  It shares the carousel's `CarouselState`, and composes only the thumbnails on
  screen.
- **A [toast](https://docs.kontour.io/ui/components/toast) can show the time it has left**:
  `ToastHost(countdown = ToastCountdown.Wipe)` washes its background and draws
  it back as the time runs out, and `ToastCountdown.Bar` draws a bar along its
  foot that shortens. Both stand still while the toast's clock does.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar) shows three days**,
  `CalendarView.ThreeDays`: their hours side by side, from the day it was
  switched to, stepped and swiped three days at a time. The header's switcher
  offers it between the day and the week; `EventCalendarDefaults.Views` is the
  switcher's order. New strings: `threeDays`, `previousDays`, `nextDays`.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar) has a schedule**,
  `CalendarView.Schedule`: the days with something on, one under another with
  their events, under each month's name, scrolled through, today always among
  them and saying "Nothing planned" when it has nothing on. It is last in the
  switcher. New strings: `schedule`, `nothingPlanned`.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s three-day and week views
  can do without their hours**, `daysStyle = CalendarDaysStyle.Condensed`: each
  day's events stacked in a list down the days, a line at each day's edge.
  `CalendarDaysStyle.Hours`, the default, is as before, and the day view always
  has its hours.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s week view shows several
  weeks at once**: `state.showWeeks(count)`, 1 to 6, or
  `rememberEventCalendarState(initialWeekCount = …)`, from the week the date is
  in. Steps and swipes go by as many weeks. `state.weekCount` says how many; it
  is kept with the state.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s month zooms**: two
  fingers spread show fewer weeks, each taller, down to three to the box;
  pinched, more, up to six. The day between the fingers stays under them and the
  events grow and shrink with their weeks as the fingers move. Ctrl or Cmd with
  the wheel, or with plus and minus, steps a week, and a screen reader has Zoom
  in and Zoom out; under reduced motion it settles at once. Zoomed in, an event
  shows its time and where it is on lines of their own. The zoom is kept with
  the state. New strings: `zoomIn`, `zoomOut`.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar)'s events can have an
  icon**: `CalendarEvent(icon = …)`, before the title in a block or a bar and in
  place of the dot in a line, given up before the title where a day is narrow.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar) can show only all-day and
  multi-day events**: `showTimedEvents = false`. Its days are stacked with no
  hours, the day view's too.
- **An [event calendar](https://docs.kontour.io/ui/components/event-calendar) can leave views out**:
  `EventCalendar(views = …)`. The switcher offers only those, and a day opened
  without a day view opens the nearest view there is. **Its header can offer the
  views in a menu**: `EventCalendarDefaults.Header(state, switcher =
  CalendarSwitcher.Dropdown)`, which it does by itself where it is too narrow
  for them side by side. New string: `chooseView`.
- **An event in a busy day's list, opened from an [event
  calendar](https://docs.kontour.io/ui/components/event-calendar) month's "+N", can be carried out of
  it** onto any day of the month, by a finger or a mouse. The list follows the
  carry and closes once the event is put down.
- **A timeline can fold several stops into one row**:
  [`TimelineNodeGroup(count)`](https://docs.kontour.io/ui/components/timeline), and `nodeGroup(count)`
  in a [`TimelineList`](https://docs.kontour.io/ui/components/timeline-list) or a
  [`BranchTimeline`](https://docs.kontour.io/ui/components/branch-timeline) — "Show 10 past stops", its
  node up to three nodes bunched along the rail. It is one stop to the rail and
  to `progress`, whose halo goes round the whole stack.
- **A timeline's node can hold an icon**: `icon = …` on a
  [`TimelineItem`](https://docs.kontour.io/ui/components/timeline), and on a
  [`TimelineList`](https://docs.kontour.io/ui/components/timeline-list) stop or a
  [`BranchTimeline`](https://docs.kontour.io/ui/components/branch-timeline) commit. The node grows to
  `TimelineDefaults.IconNodeSize` to hold it, and the icon reads on it — light
  or dark on a solid node, the ring's colour inside a hollow one.
- **A [sheet header](https://docs.kontour.io/ui/components/sheet-header) can lead with a back button**:
  `SheetHeader(onBack = …)`, with `backLabel`, or `navigation` for something
  else in its place, as a [top bar](https://docs.kontour.io/ui/components/top-bar) takes them.

### Fixed

- **A floating [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) no longer stutters as
  it is dragged**, through its morph into an edge sheet most of all. Its two
  blurred shadow layers were rasterised again on every frame its size or its
  corners changed — measured on an Android phone at 25% janky frames and a 150ms
  p99, against 5% for an edge sheet. The shadow is now blurred once, for a small
  tile, and drawn at any size from that, and looks the same; the surface no
  longer recomposes for each step of its corners; and a squircle works its
  corners out once per radius rather than at every size.
- **A [modal bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) flicked or dragged away
  is always reported as dismissed**, so it opens again next time. It was
  reported only when a settle completed, and a sheet caught by a touch as it
  opened or settled could be put away without one: the caller still had it open,
  and could not open it again. A sheet the caller closes while a finger is on it
  goes when the finger lifts, where it stayed up; and a finger on a sheet thrown
  away holds the page again.
- **A [modal bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) with a part pinned to its
  top is drawn.** It opened, with the scrim over the page, and showed nothing:
  its surface was measured once, before the sheet had settled its detents, at no
  height, and never again.
- **A swipe across a carousel, a row of chips or a pager inside a [bottom
  sheet](https://docs.kontour.io/ui/components/sheets) is theirs up to about sixty degrees from
  across**, where the sheet took any swipe over thirty. The sheet's drag is its
  own now, not Compose's `anchoredDraggable`: a Compose draggable round a
  horizontal one takes every swipe over thirty degrees from it, however long its
  slop. It waits for 1.75 times the touch slop up or down, so a swipe mostly up
  or down still moves the sheet from over a carousel.
- **A [bottom sheet](https://docs.kontour.io/ui/components/sheets) nudged a notch and then taken away by
  the system — the notification shade pulled down over it, focus gone elsewhere
  — stays where it was.** The cancel was read as a release, at the speed of the
  nudge, and could close a sheet moved a millimetre. So could a finger held
  still a moment before lifting: the throw was read from the moves alone, not
  from when the finger let go.
- **[Swipe actions](https://docs.kontour.io/ui/components/swipe-actions) in a
  [reorderable](https://docs.kontour.io/ui/components/reorderable-item) row no longer stop it being held
  and carried.** A fingertip rolling a few pixels sideways as it held the row
  was taken for a swipe, and the row never lifted. Inside a reorderable row a
  swipe waits for the finger to go 24dp across, and a row once lifted is carried
  alone.
- **Something picked up with a long press and let go where it was is not also
  tapped.** A [reorderable](https://docs.kontour.io/ui/components/reorderable-item) row or a [drag
  source](https://docs.kontour.io/ui/drag-and-drop) with its own click, held until it lifted and let go
  without moving, also clicked; moved first, it did not, so it happened only
  sometimes.
- **On iOS, a swipe out of the app from the home indicator no longer scrolls
  what is under it.** iOS hands the app the start of the swipe before it takes
  it over; a finger that lands on the home indicator now moves nothing in the
  app past touch slop, and a tap there still lands. A trackpad, mouse or pencil
  is left alone.
- **A decoration on a day in the band of a [date
  range](https://docs.kontour.io/ui/components/date-range-picker) keeps its colours.** It took the
  band's ink, which read as grey.
- **Today's ring stays a circle inside a [date
  range](https://docs.kontour.io/ui/components/date-range-picker).** It was the outline of the band's
  square day, and drew a pill the width of it.
- **The discs behind a hero [top bar](https://docs.kontour.io/ui/components/top-bar)'s actions follow
  the collapse after the screen is come back to.** A screen left part-way down
  its scroll and navigated back to kept the discs as faint as they were when it
  was left, or gone, however far back up it was scrolled.

---

## 0.4.3 — 8 October 2026

An event calendar; coach mark tours that cross the app; a Now on the time
pickers, and one way for every date and time field to open its picker. A
scrollbar that can measure its list and never jumps, a sheet's pinned content as
parts — at its foot, on its top, or the head of its list that is all that is
left collapsed — days in a date picker that carry a colour and a few characters,
and a large top bar that follows the finger. On the mobile web, the keyboard on
the first tap of a text field on an iPhone, a focused field's selection and menu
that are the browser's own, and tabs, checkboxes and switches named as
themselves to a screen reader. On Compose Multiplatform 1.12.1, with Java 11
bytecode on the JVM.

A sheet's `pinned { }` is now a pinned `part`, a few arguments passed by
position need naming, and anything built against 0.4.2 has to be recompiled —
see **Breaking**, and [Migrating](migrating.md#042-to-043). Several things look
or behave differently without any change: a badged button is the size of what
it badges, a coach mark tour is not ended by a tap outside it and moves between
steps as a morph, a `KeyValueList`'s values are in one column, a swipe row
closes when anything else is pressed, a time picker is taller by its Now
button, a large top bar finishes the way the finger was going, and a
`StateSwitcher` lays a state out as a column.

### Breaking

- **A [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet)'s
  `pinned { }` is a `part` with a `pin`.** Rethought around three uses: a
  search bar locked at the bottom of a sheet like a navigation bar, a search
  bar on top of the sheet that the content scrolls under, and a search bar at
  the head of a list that becomes the only thing showing as the sheet
  collapses. `part(pin = SheetPartPin.Bottom)` is `pinned { }`,
  `SheetPartPin.Top` is `pinned(to = SheetPin.Top)`, and
  `SheetPartPin.Collapsed` is new. `SheetPin` is gone, `SheetDetent.pinned()`
  is `SheetDetent.parts()`, and `pinned(containerColour = …)` is gone:
  `fadeUnder = false` on the sheet lets the content show round the parts. What
  changed on screen is under **Changed**.
- **Recompile against Compose Multiplatform 1.12.1.** The library moved from
  1.12.0-rc01 to the stable release.
- **A few arguments passed by position no longer compile**, where a parameter
  arrived in the middle of a list, each of a different type from what was there
  so nothing silently means something else. Name the argument; the new
  parameters, and what they come after:

| Where | Takes, new | After |
|---|---|---|
| `DatePicker`, `DateRangePicker`, `DateTimePicker`, `CalendarMonth` | `containerColourFor`, `annotationFor` | `markerFor` |
| `TimePicker`, `DateTimePicker` | `now` | `minuteStep` |
| `DateField` | `supporting`, `errorMessage` | `placeholder` |
| `TimeField`, `DateTimeField` | `supporting`, `errorMessage` | `label` |
| `BottomSheet`, `ModalBottomSheet` | `fadeUnder` | `draggable` |
| `Select`, `MultiSelect` | `otherPlaceholder` | `otherLabel` |
| `Modifier.coachmark` | `tone` | `alignment` |
| `Modifier.coachmarkStep` | `tone` | `shape` |

- **Recompile rather than swap the jar.** `SwipeAction` has a new constructor;
  `Scrollbar` and `Modifier.scrollbar`, `PullToRefresh`, `TimePicker`,
  `DateTimePicker`, `DatePicker`, `DateRangePicker`, `CalendarMonth`,
  `DateField`, `TimeField`, `DateTimeField`, `Select`, `MultiSelect`,
  `BottomSheet`, `ModalBottomSheet`, `Modifier.coachmark`,
  `Modifier.coachmarkStep`, `rememberCoachmarkTour`, `SheetContentScope`,
  `Strings` and `ComponentDefaults` gained members or parameters, so a library
  built against 0.4.2 that calls one fails until it is rebuilt.

### Changed

- **A badged button lines up with the buttons beside it.** A
  [`BadgedBox`](https://docs.kontour.io/ui/components/badge) is now exactly the size of what it badges,
  with its baselines, and the badge hangs over the corner outside it. It used to
  grow by half the badge on the top and trailing side, so a badged button in a
  top bar's actions sat half a badge lower than its neighbours, with uneven gaps
  either side. A parent that clips needs room for half a badge.
- **A [time picker](https://docs.kontour.io/ui/components/time-picker) and a
  [date-and-time picker](https://docs.kontour.io/ui/components/date-time-picker) have a Now button**
  under their wheels, so the time and date-time fields' pickers do too, and are
  taller by it. It scrolls the wheels through to the time now, rounded to
  `minuteStep`; the date-and-time picker's takes today's date with it, where the
  calendar allows that day. `now = null` hides it.
- **A [coach mark tour](https://docs.kontour.io/ui/components/coachmark) is not
  dismissed by a tap on the dim, Back or Escape** unless
  `rememberCoachmarkTour(dismissible = true)`. Its way out is its own buttons.
- **A coach mark tour moves between steps as a morph by default**: the mark
  shrinks into a ball, travels to the next step and grows into its mark, where
  the lit area used to glide between them.
  `transition = CoachmarkTransition.Fade` crossfades instead. Under reduced
  motion it always fades.
- **A `KeyValueList`'s values line up in one column whatever the labels.**
  Every row shares a label column as wide as the widest label, from
  `labelWidth` up to what leaves the values their room. `labelWidth` was a floor
  each row took for itself, so a label longer than it pushed its own value out
  of line with the rest. In a row that scrolls sideways it takes its natural
  width.
- **A swipe row showing its actions closes when anything else is pressed**:
  another row, a button, the list scrolled, as a SwiftUI list's row does — from
  the moment it sets off open. The press still does what it does. It stayed
  open, its actions out, while the reader went on to something else.
- **A `FabMenu` item's label can be tapped**, and does what its button does.
  A tap on it fell through to the scrim and closed the menu with nothing
  chosen.
- **A scrollbar's thumb never jumps.** It moves only as the content moves,
  reaching the ends of its track exactly as the content reaches its own, and
  eases to a new length as a lazy list's rows come into view. A thumb that
  started too small grew in one frame at the end of the list, and one on a page
  of uneven cards stepped back and forth as it was scrolled back up.
- **A [scrollbar](https://docs.kontour.io/ui/components/scrollbar) keeps its length on a lazy list of
  uneven rows.** A lazy list's length was the average row on screen times the
  number of rows, so the thumb grew over short rows and shrank over tall ones.
  It is now from every row the list has measured, and is held still while the
  thumb is.
- **A list with an [index](https://docs.kontour.io/ui/components/index-scroller) has no scrollbar.** The
  index is its position control, so a scrollbar given the same list draws
  nothing while the index is there.
- **An undismissable [modal sheet](https://docs.kontour.io/ui/components/modal-bottom-sheet) with one
  size has no drag handle.** With `dismissible = false` and nothing to be dragged
  between, a drag only stretched it and sprang it back. A sheet with more than one
  size keeps its handle.
- **A [page indicator](https://docs.kontour.io/ui/components/page-indicator)'s drag pill is `outline`
  in the light too**, as it was already in the dark: on a hero's light fade the
  well it was drawn in could hardly be seen. In a hero the dots are given room
  for the pill, which was cut off on an iPad.
- **Collapsed to its parts, a [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet) shows
  nothing of its content round them.** The content fades into the sheet's
  colour on the way down to `SheetDetent.parts()`, whatever the parts are
  pinned to. A list scrolled behind a bottom-pinned search bar showed through
  the bar's fade with the sheet collapsed.
- **A part pinned to a sheet's bottom is a navigation bar to it**: at the foot
  of what the sheet shows through every frame of a drag, with the content
  appearing above it as the sheet grows.
- **Content fades out under a sheet's pinned parts** — under a bottom part as
  under a floating navigation bar, under a top part as under a `TopBar` —
  where a pinned part stood on a solid band of the sheet's colour.
  `fadeUnder = false` lets the content show round them, as
  `containerColour = Color.Transparent` did.
- **A part pinned to a sheet's top has no inset of its own.** It was padded by
  16dp at the sides and below; it is laid out as the content is now, so a
  `SheetHeader` there looks as it does in the content, and anything else is as
  wide as the sheet.
- **A slider waits for the finger to come back.** Dragged off the end of a
  [`Slider`](https://docs.kontour.io/ui/components/slider) or a `RangeSlider` and back, the thumb
  stays at the end until the finger or pointer is level with it again — for a
  range slider's thumb held off by `minDistance` too. It used to move as soon
  as the finger turned round, however far past the end it was, because only the
  stretch past the end was remembered and that stops growing.
- **A dot under a day no longer moves its number**, in
  [`CalendarMonth`](https://docs.kontour.io/ui/components/calendar-month) and the date and range
  pickers. A day with a `markerFor` dot had its number nudged up out of line
  with the rest of its week; the number now sits where it would with nothing
  under it.
- **On an iPhone or iPad, the first tap on a text field opens the keyboard.**
  0.4.2's fix did not, and it took a second tap. Compose focuses its input
  while the finger is still down, a frame after it lands, which WebKit does not
  count as the reader's; 0.4.2's primer then took the focus from it as the
  finger lifted, and Compose took it back a frame later, outside the touch
  again. The primer now focuses Compose's own input again as the finger lifts,
  which is the focus WebKit opens the keyboard for.
- **On a phone or a tablet, in any browser, a focused text field's selection,
  handles and menu are the browser's own**, not Compose's. Compose's input is
  laid over the field's text while it has the focus, in the same face at the
  same size, and takes the touches on it; Compose's own caret, selection,
  handles and toolbar stand aside for the field. Paste, Cut and drops from the
  browser's menu reach the field. A field whose text is drawn as something else
  — a phone number grouped as it is typed — keeps Compose's. See
  [installing](https://docs.kontour.io/ui/installing).
- **In a browser, tabs, checkboxes, switches and radio buttons are named as
  themselves**, with their checked or selected state, where they were all
  buttons in the browser's accessibility tree. Compose 1.12's web layer names
  any clickable node a button and writes no state; the library's own controls
  put theirs back. See [In the browser](https://docs.kontour.io/ui/accessibility).
- **A page sliding towards a [`NavRail`](https://docs.kontour.io/ui/components/nav-rail) goes under
  it.** It went over the rail briefly and was then cut off. The rail draws over
  what is beside it now, in a `NavigationSuiteScaffold` or anywhere else.
- **A large or hero [`TopBar`](https://docs.kontour.io/ui/components/top-bar) follows the finger**,
  where it could stop half collapsed or short of open. Pulled open at the top
  of a list, it opens over its own height, so the list comes down with the
  finger, where a bar with less height than its title's journey opened slower
  than the pull. Let go part-way, it finishes the way the finger was going
  rather than to the nearer end, and a fling that carries the list back to its
  top opens it.
- **A large or hero bar lands where a flick sends it**, on a screen only just
  long enough to scroll as much as on any other. A list that can barely scroll
  spends none of a fling, so the spring that finishes the bar was handed all of
  it, carried the bar past open or past collapsed and brought it back, with the
  content under it going there and back too. The bar now stops at its end.
- **[`StateSwitcher`](https://docs.kontour.io/ui/components/empty-state) lays each state out as a
  column**, where a state with several sections drew them on top of each
  other. A state that wants a box writes one.
- **The JVM artifacts are Java 11 bytecode.** `:ui` and `:ui-nav3` were the
  toolchain's Java 25, and with the builders inline, an app using them had to
  compile for Java 25 too.

- **The icons are Tabler 3.49.0**, from 3.48.0: `io.kontour:tabler-icons-outline`
  and `-filled`, which the library's own icons are drawn from.

### Added

- **An [`EventCalendar`](https://docs.kontour.io/ui/components/event-calendar)**: events in a day's or
  a week's hours, a month of day boxes, or a year of small months — a calendar
  of events rather than a date picker — with `rememberEventCalendarState`,
  `EventCalendarState` and `EventCalendarDefaults`. `CalendarEvent` is
  wall-clock and half-open. The app keeps the events; the calendar reports
  presses on an event, a day and an empty time, and a day pressed anywhere in a
  month is `onDateClick` where there is one and its day view where there is
  not. The header steps, goes to today and switches the view; a swipe pages as
  the date picker's months do; going back to today pulses today's date. The
  year opens at the month it is on and fills its months in a frame apart.
- **An event calendar's hours**: each event as tall as its time — an hour is
  64dp by default, `ComponentDefaults.eventCalendarHourHeight`, so a
  quarter-hour is 16dp with its title on one line — and overlapping events
  sharing the day in lanes, running on across free ones. The hours are
  labelled `9 am`, on one line.
- **An event calendar's edits.** Events are drawn out, carried and stretched —
  by finger, mouse, keyboard or a screen reader's actions — in steps of `snap`,
  and reported through `onCreateRequest`, `onEventMove` and `onEventResize`;
  deleted through `onEventDelete`. A carry keeps to its day; an edge keeps to
  its own day, and a bar's ends move a day at a time. What is carried is shown
  as a lifted copy on its step that leans toward the pointer and hops to the
  next step, day or week as the pointer crosses into it. Held at either side
  of the days, the date range picker's arrow fills, with its rumble, and the
  carry pages on to the next week or month and goes on following the pointer.
- **Holding an event in an event calendar.** A finger held still opens a menu,
  and moving on instead drags; a right-click opens the same menus. From the
  moment it is held, an event in the hours is widened to its whole day over a
  fifth of a second, its title laid out once, and the other events fade back.
  On a touchscreen, **Adjust time** gives its edges handles, taken from 20dp
  inside the event or 16dp outside it; on an event under 40dp tall the way the
  finger sets off picks the edge. The press that takes the handles away does
  nothing else.
- **An event calendar's menus are the app's to build**: `eventMenu` and
  `emptyMenu`, as any menu is, with the calendar's own actions as calls in them
  — `adjustTime()`, `delete()` and `newEvent()` — each drawn only where it
  applies. By default **New event** on empty time, **Adjust time** and
  **Delete** on an event. Null turns a menu off.
- **An event calendar from the keyboard.** The grid is one stop with a cursor
  the arrows move — a day in a month, a slot of time in a day or a week —
  paging past the period's ends; Enter opens the day or the time, and Tab goes
  on to the events of the cursor's day. Space picks an event up and the arrows
  move it.
- **Coach mark tours across the app, a step that points at nothing, a way
  between steps, and any colour** — [coach marks](https://docs.kontour.io/ui/components/coachmark).
  `rememberCoachmarkTour` takes a `navigate`, told each step as the tour reaches
  it, to take the reader to the screen it is on; the dim stays up while the
  screen changes, and a step whose control never turns up is passed over.
  `CoachmarkStep(tour, id, title, message)` is a step with no control, a card in
  the middle of the screen, for a welcome. `transition` is
  `CoachmarkTransition.Morph` — the mark shrinks into a ball that keeps its
  corner, travels to the next step clearing a little of the dim round itself,
  and grows into its mark — or `Fade`, the next mark fading in as the last
  fades out, under the one dim. `dismissible = true` lets a tap outside, Back
  or Escape end it; `showSkip = true` adds a Skip to every bubble but the last,
  and `tour.skip()` does the same. `tone` on `Modifier.coachmarkStep`,
  `CoachmarkStep` and `Modifier.coachmark` draws a mark in any `Tone`.
- **[`FieldPicker`](https://docs.kontour.io/ui/components/date-field)**: where a date, time or
  date-and-time field opens its picker — a sheet on a phone, a dialog on
  anything wider — so all three open the same way.
  `FieldPicker(visible, onDismissRequest, title) { picker }`.
- **`now` on a [`TimePicker`](https://docs.kontour.io/ui/components/time-picker) and a
  `DateTimePicker`**, for the Now button: `TimePickerDefaults.currentTime` and
  `DateTimePickerDefaults.currentDateTime` read the system clock, and are the
  defaults.
- **`rememberScrollbarListState()`**: a lazy list state whose list measures
  its rows ahead of showing them, up to 200, so a
  [scrollbar](https://docs.kontour.io/ui/components/scrollbar) on it is the list's true length from the
  first few frames and reaches the end of its track exactly with the list. On a
  plain `rememberLazyListState()` the bar still estimates the rows it has not
  seen.
- **A [scrollbar](https://docs.kontour.io/ui/components/scrollbar) keeps clear of bars over its
  scroller**: `contentPadding` on `Modifier.scrollbar` and `Scrollbar`, usually
  the padding the list's own content keeps clear of, so the track stops short
  of a top bar or a floating tab or nav bar.
- **A [hero bar](https://docs.kontour.io/ui/components/top-bar) that
  follows its list.** `rememberTopBarCollapseState(list)` — or `(scrollState)`,
  each with an `initialOpenHeight` — makes a collapse read from the list's own
  scroll, for a bar drawn over the list, which pads its top by the state's new
  `openHeight`. The list is the only thing that scrolls, so the two never share
  a drag: a hero laid out above its list could spend the start of a drag on
  the system's stretch instead of collapsing. A collapse left part-way also
  stays where the list is.
- **`PullToRefresh(indicatorPadding = …)`** puts the indicator below a bar
  drawn over the list, in the gap a pull opens, for a hero that follows its
  list. Transit's departures are wired this way.
- **A day's own colour and a few characters under its number**, in a
  [`DatePicker`](https://docs.kontour.io/ui/components/date-picker),
  `DateRangePicker`, `DateTimePicker` and `CalendarMonth`.
  `containerColourFor` fills a day, under the selection and the range;
  `annotationFor` gives a `DayAnnotation`, its text, colour and what a screen
  reader says after the date. Given annotations, every week is a line taller,
  and every day's number sits at one height.
- **`SheetPartPin.Collapsed`**: a sheet's part at the head of its list that is
  all that is left as the sheet collapses to its parts, carried to the top as
  the rest fades. **`fadeUnder`** on `BottomSheet` and `ModalBottomSheet`.
- **`otherPlaceholder` on a [`Select`](https://docs.kontour.io/ui/components/select) and a
  `MultiSelect`**, for the hint in the "Other" box. `otherLabel` already named
  the option in the app's own words; the example now shows it.
- **`supporting` and `errorMessage` on a [`DateField`](https://docs.kontour.io/ui/components/date-field)**,
  `DateTimeField` and `TimeField`, as a text field has.
- **A [swipe action](https://docs.kontour.io/ui/components/swipe-actions) can turn its own tick
  off, or on**: `fullSwipeConfirmation` and `tapConfirmation` on a
  `SwipeAction`, which win over the row's, where only a whole row could. Null,
  the default, leaves it to the row.

---

## 0.4.2 — 4 October 2026

Feedback from building an app on 0.4.1. A loading state and a way to move
between states, a scrollbar that shows under touch and goes on any scroller, a
row of buttons for a form dialog, date fields, money in the theme's formats,
builders that read the theme where they are written, and a "More" for a bar with
more destinations than room. Fixes for overlays left up when their caller went,
a select's options and a search field as a screen reader meets them, a table
column fitted to more than its first rows, swipe back over a moving list,
`LoadMore` in a plain column, helpers in a navigation group and a POSIX browser
locale. The docs gain recipes for images from the network and for a question
that needs more than an answer.

A lambda literal compiles everywhere as it did, but a builder held in a variable
and a few arguments passed by position need a change, and anything built
against 0.4.1 has to be recompiled — see **Breaking**, and
[Migrating](migrating.md#041-to-042) for the code before and after. Four things
look different without any change: an app with no `WindowSizeClassProvider` now
gets a rail and two panes on a wide window rather than a phone's layout, a
floating `NavBar` sits lower over a home indicator, with the page fading out
under it (`fadeUnder = false` keeps the page as it was), a date picker given
no icons has arrows either side of its month, and a bottom sheet's top corners
on a round phone stop at 40dp.

### Breaking

- **[`ListGroup`](https://docs.kontour.io/ui/components/list-item), [`KeyValueList`](https://docs.kontour.io/ui/components/key-value-list),
  [`Stat`](https://docs.kontour.io/ui/components/stat) and the readouts of [`Gauge`](https://docs.kontour.io/ui/components/gauge),
  [`Meter`](https://docs.kontour.io/ui/components/meter) and [`Knob`](https://docs.kontour.io/ui/components/knob) take
  composable builders**, so `Theme.formats`, `Theme.strings` and a string
  resource are read where a row or a figure is written —
  `item("Departs", supporting = Theme.formats.time(departure))`,
  `value(Theme.formats.currency(total, "AUD"))` — rather than hoisted above it.
  All six are `inline`, as `Column` is, so the builder runs in the caller's
  composition and a state it reads recomposes what draws it. **A lambda literal
  compiles as before; a builder held in a variable of the old, non-composable
  type, or a plain function passed for one, no longer does** — mark it
  `@Composable`. `listGroup` in a `LazyColumn` is unchanged.
- **A selection control's `interactionSource`, or a button's or a text field's
  `variant`, passed by position no longer compiles.** `Checkbox`,
  `TriStateCheckbox`, `Switch`, `RadioButton`, `Button`, `TextButton` and
  `SplitButton` take a `contentDescription` after `enabled`; `TextField` and
  `TextArea` take `code` before `variant`; `NavBar` takes `fadeUnder` before
  `windowInsets`, and `NavigationSuiteScaffold` `barFadeUnder` after
  `railExpandedWidth`. Each is a different type from what was in its place, so a
  call that passed those arguments by position fails to compile rather than
  meaning something else. Name the argument.
- **Recompile rather than swap the jar.** The six builders above are `inline`
  now, and `Dialog`, `NavBar`, `NavigationSuiteScaffold`, the selection
  controls, the buttons, the text fields, `ComponentDefaults`, `LocaleFormats`
  and `Strings` gained members,
  so a library built against 0.4.1 fails when it calls one until it is rebuilt.

### Changed

- **A [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet)'s top corners stop at 40dp** on
  a round display. They followed the display's corners all the way — an iPhone's
  55pt, a newer Pixel's 51dp — at any height, and at half height that curve sat
  close to the header's text. A
  display rounder than the theme's 34dp still rounds them, to 40dp at most; at
  full height the display's own corner covers them either way. A theme whose
  sheet corner is rounder than 40dp keeps it.
- **A [`PageIndicator`](https://docs.kontour.io/ui/components/page-indicator)'s
  scrub pill fades in as it grows** and is its colour from half its thickness
  on, and fades as it shrinks back. The line through the dots it starts as was
  drawn at full colour, a hard thin bar for a frame or two. The fade rides the
  same spring as the size.
- **Under touch, a [scrollbar](https://docs.kontour.io/ui/components/scrollbar) shows while the content
  moves**, thinner, and fades 600ms after it stops, where it used to draw
  nothing at all. While it is drawn a finger on its thumb takes hold of it and
  drags the content, as a mouse does. Only the thumb: the
  rest of the strip at a list's edge is the list's, which it was not under an
  `alwaysVisible` bar. With a keyboard it is drawn at rest, as with a mouse and
  as the docs always said.
- **Without a `WindowSizeClassProvider`, the [window size class](https://docs.kontour.io/ui/components/window-size-class)
  is the window's**, read by `KontourTheme`, where it used to be a phone. Apps
  that leave the provider out — the root setup has none — now get a rail and two
  panes on a tablet or a desktop window rather than the bottom bar. A provider
  still measures a region, and wins inside it; a class provided outright is
  kept.
- **A floating [`NavBar`](https://docs.kontour.io/ui/components/nav-bar)
  sits just clear of iOS's home indicator and Android's gesture handle**, about
  28dp up from the window's foot, rather than above the whole strip the system
  keeps for them: 14dp lower on an iPhone, 4dp lower over a gesture handle.
  Android's three buttons, and a docked bar, keep the whole inset, as does a
  `windowInsets` taller than the handle's, which is kept as given. There is no
  switch for this: it is where the bar belongs. The scaffold's padding comes
  down with it.
- **The page fades out under a floating bar**, which stands off it on a shadow
  a little deeper than the theme's `high`. Over the rows of a list, which are
  `surface` as the bar is, it was a shadow apart from them. `fadeUnder = false`
  (`barFadeUnder` on `NavigationSuiteScaffold`) leaves the page as it is and
  gives the capsule a rim, a hairline of its own ink, instead. The fade is the
  colour the bar sits on, `LocalContainerColour`.
- **An [`AlertDialog`](https://docs.kontour.io/ui/components/alert-dialog)'s buttons stay on screen
  under a long message**, which scrolls, rather than scrolling away below it.
  A dialog's content fades at the edge it scrolls under while there is more
  past it.
- **A [`DatePicker`](https://docs.kontour.io/ui/components/date-picker),
  `DateRangePicker` and `DateTimePicker` have their paging arrows by default**:
  the library's chevrons, back and on in the reading direction. Given no icons
  they had no buttons either side of the month, and paged only by a swipe,
  which in a dialog left no visible way to change month. `previousIcon = null`
  and `nextIcon = null` leave them out.
- **A [toast](https://docs.kontour.io/ui/components/toast) stands 8dp off its edge**, the window's top
  or foot inside its insets, and 8dp above a navigation bar, where it stood 16dp
  off the window and 28dp above the bar.

### Added

- **Several pictures behind a `Hero` [`TopBar`](https://docs.kontour.io/ui/components/top-bar)**, from
  the library's own carousel and page indicator. Give `image` a
  `HeroImages(state) { page -> … }` and the picture is a
  [`Carousel`](https://docs.kontour.io/ui/components/carousel), one page at a time, swiped anywhere
  that is not a button, with its [`PageIndicator`](https://docs.kontour.io/ui/components/page-indicator)
  at the bottom end of the bar, over the fade, on the last line of the title
  block, which stops short of it.
  The dots go up with the title as the bar collapses and are gone a third of
  the way in. Decorative like a single hero picture, so hidden from screen
  readers, dots and all; outside a hero bar it is a carousel announced as
  `Theme.strings.images`, with its dots at the foot.
- **"Other" on a [`Select`](https://docs.kontour.io/ui/components/select) and a
  [`MultiSelect`](https://docs.kontour.io/ui/components/multi-select)**, for an answer none of the
  options give. Pass
  `onOtherTextChange` and the menu ends with "Other"; picked, a filled text
  field opens inside the outline, under the value, inset for concentric
  corners, and takes the keyboard. `otherText` holds what is
  typed, and picking an option instead clears it, so the answer is
  `otherText ?: value`. The words are `Theme.strings.selectOther` and
  `selectOtherHint`, or `otherLabel`. Nothing changes for a select not given it.
- **[Drag and drop](https://docs.kontour.io/ui/drag-and-drop) across the app**, so a card moves
  between a board's columns, which `ReorderableItem` could not do.
  `Modifier.dragSource` carries a typed payload, `Modifier.dropTarget` with
  `rememberDropTargetState` takes it, and `rememberDropListState`,
  `Modifier.dropList` and `dragItems` make a lazy list both. Each drop is one
  `onDrop`, with the index it lands at and where it came from, and nothing in
  your lists moves before then. The list opens a gap where the card would land,
  and scrolls as the card nears either end; anything else that scrolls takes
  `Modifier.dragAutoScroll`. The nearest `OverlayHost` draws the carried card
  above everything, so it can leave a sheet. Every move also works without a
  pointer: *Move to Done*, *Move up* and *Move down* for a screen reader, Space,
  Enter and the arrows for a keyboard, and each step is said aloud through
  `Theme.strings`.

- **[`FileField`](https://docs.kontour.io/ui/components/file-field)**, and **`rememberFilePicker`**
  under it, which opens each platform's own picker: Android's document picker, iOS's,
  a desktop file dialog and a browser's file input. Each file is a chip with its
  name and size, in one row that scrolls sideways so the field keeps its height;
  a single file clears with the button where the attach glyph was. `FileTypes` says what to
  offer (`image/png`, a whole family, `.pdf`), and what comes back is checked
  against it again. What is picked arrives as `PickedFile`s, read on demand.
  `LocalFileChooser` swaps the picker for a test's or an app's own. Files
  dragged in from outside the app can be dropped on the field too. Before, it
  took a button and a text area. On Android, `:ui` now depends on
  `androidx.activity:activity-compose` for the picker's result registry.

- **Drops from outside the app**: files from the desktop, the Files app or
  another window, and text. A drop target or a drop list takes an
  `ExternalDrops` — `ExternalDrops.files(types)` for files of some types — and
  hears each drop once, as `PickedFile`s read on demand and, on a list, the
  position it was let go at where the platform says (a desktop and Android; a
  browser and iOS do not). A list shows a line where it would land. On Android
  the drop's read permission is asked for through the activity, and lasts as
  long as the activity does.

- **[`DropZone`](https://docs.kontour.io/ui/components/drop-zone)**, a drop target that shows where a
  drag stands with it — a dashed place at rest, the accent while something it
  would take is carried, the accent's ground over it, the danger colour's when
  it would turn the thing away — laid out as an `EmptyState`, with room for a
  picker beside the drop. `rememberDropTargetState(label, external)` makes a
  target that takes only drags from outside the app, for an upload area.

- **[`Button`](https://docs.kontour.io/ui/components/button), [`TextButton`](https://docs.kontour.io/ui/components/text-button)
  and [`SplitButton`](https://docs.kontour.io/ui/components/split-button) take a `contentDescription`**,
  read in place of the label where the label alone does not say enough — "Save"
  on screen, "Save this trip to Perth" read aloud. It took a `semantics`
  modifier of your own. An [`ExtendedFloatingActionButton`](https://docs.kontour.io/ui/components/fab)'s
  description is now its name open as well as collapsed, as its documentation
  said; open, the label was.

- **[`SecretField`](https://docs.kontour.io/ui/components/specialised-fields)**
  for an API key, a token or a recovery code: masked, revealed and showing the
  character just typed as `PasswordField` does, and not a password to the
  platform — no autofill hint, an ASCII keyboard, the mono face — so nothing
  offers to save a key as the reader's login. On iOS the keyboard may learn from
  it, as it does from any field that is not secure entry; the page says what
  each platform still does. Its toggle reads `Theme.strings.show` and `hide`.

- **[`TextArea`](https://docs.kontour.io/ui/components/text-area) and
  [`TextField`](https://docs.kontour.io/ui/components/text-field) take `code = true`** for a snippet, a
  config file or an identifier: the text and placeholder in the theme's mono
  face, at the field's own size, and a keyboard asked for no autocorrect and no
  capitalisation. The fields take no text style, so there was no asking for one.

- **`Theme.formats.currency(amount, code)`** writes an amount of money as the
  reader writes it — `€3.20`, `3,20 €`, `￥320` — with the currency's own places,
  from the platform's CLDR. See [`LocaleFormats`](https://docs.kontour.io/ui/components/locale-formats).

- **[`LoadingState`](https://docs.kontour.io/ui/components/empty-state)**,
  the third of the states beside `EmptyState` and `ErrorState`, drawn as they
  are with a spinner where their icon is.
- **[`StateSwitcher`](https://docs.kontour.io/ui/components/empty-state)**
  puts loading, empty, failed and the content in one place and moves between
  them when its `target` changes: the state leaving fades through the one
  arriving, and the space they take changes size smoothly. Under reduced motion
  it cross-fades and takes the new size at once.

- **`contentDescription` on [`Checkbox`](https://docs.kontour.io/ui/components/checkbox),
  [`TriStateCheckbox`](https://docs.kontour.io/ui/components/tri-state-checkbox),
  [`Switch`](https://docs.kontour.io/ui/components/switch) and [`RadioButton`](https://docs.kontour.io/ui/components/radio-button)**,
  for one that stands alone with no row to name it — a select-all box over a
  table. It came out as an unnamed control. In a `SelectionRow` the row's label
  is still the name; leave it `null` there.

- **[`DateField`](https://docs.kontour.io/ui/components/date-field) and `DateTimeField`**, the tappable
  field a form shows for a `DatePicker` and a `DateTimePicker`, as `TimeField`
  is for a `TimePicker`. A `DateField` with no date yet shows its placeholder.

- **[`SegmentedControl`](https://docs.kontour.io/ui/components/segmented-control) takes values**:
  `value`, `options`, `onValueChange` and `optionLabel`, as `Select` and
  `RadioGroup` do, so nothing maps an index back to an option. The overload
  taking strings and an index stays.

- **[`Modifier.scrollbar(state)`](https://docs.kontour.io/ui/components/scrollbar)** puts a scrollbar
  on the scroller itself — a `Column` before its `verticalScroll`, a
  `LazyColumn`, a grid, a `LazyRow` with `Orientation.Horizontal` — with nothing
  to wrap it in and nothing to align. `Scrollbar` is the same bar as a component
  of its own.

- **[`Dialog`](https://docs.kontour.io/ui/components/dialog) takes `actions`**, the row of buttons an
  `AlertDialog` draws: `actions = { cancel(); confirm("Save", enabled = valid) { … } }`.
  The row sits under the content rather than in it, so a form taller than the
  window scrolls and its Save stays on screen. The builder is composable, so a
  label can come from `Theme.strings` or a string resource where it is written.
  It is also how to ask a question that needs more than an answer — type the
  account's email to delete it, give a reason — with a field above a confirm
  that waits for it; [the alert dialog's page](https://docs.kontour.io/ui/components/alert-dialog)
  has the recipe. A destructive `confirm` warns once as the dialog arrives, as
  a destructive `AlertDialog` does, and anything else written in the row — a
  button of your own — is drawn too, leading it. An `AlertDialog` keeps its
  fixed shape.

- **A [`NavBar`](https://docs.kontour.io/ui/components/nav-bar)'s marker can be
  dragged to a group.** Let go over one and its menu opens, and the group keeps
  the marker while it is open; closed without a pick, the marker goes back to
  where it was. A drag across a group to the destination beyond opens nothing.

- **[`more { }`](https://docs.kontour.io/ui/components/nav-bar)** on any
  `NavScope`: the destinations a bar has no room for, behind a circle of three
  dots at its end, named `Theme.strings.more`, that opens a menu of them. A
  group with no icon, name or key to choose. A rail has room, and draws them in
  line, so one block reads right in a `NavigationSuiteScaffold`.

### Fixed

- **[`SegmentedControl`](https://docs.kontour.io/ui/components/segmented-control)'s
  labels keep apart at phone width.** A segment keeps
  `SegmentedControlDefaults.LabelPadding`, 4dp, either side of its label, and the
  control stacks its options rather than let two labels closer than 8dp. A label
  could fill its share to the last dp, and "Standard" met "Keyboard" with nothing
  between them. A control that fitted with a few dp to spare now stacks: the
  gallery's settings at 130% text, for one.
- **`PasswordField(newPassword = true)` tells autofill it is a new password.**
  Its hint was on the field's frame, which no autofill service reads; the input
  said `Password`, from the password keyboard, so a password manager offered a
  saved password where it should have offered to make one. The specialised
  fields' hints are now on the input itself.
- **On an iPhone or iPad, the keyboard opens on the tap that focuses a text
  field in the browser.** WebKit opens it only for an input focused during the
  tap, and Compose focuses its own a frame later — later still for a combobox,
  the nav bar's search and a knob's typed value, which focus from an effect.
  `KontourTheme` installs a primer that holds the keyboard open for them. See
  [installing](https://docs.kontour.io/ui/installing); untested on a device here.
- **An [`Avatar`](https://docs.kontour.io/ui/components/avatar) or a [`Badge`](https://docs.kontour.io/ui/components/badge)
  inside a row no longer names it.** A clickable `Card`, a `ListItem`, a
  `SelectionRow` and a button each merge into one node, and a description in it
  is read instead of the row's text — so a chat row was announced as its person,
  or as "3 unread", and nothing else. Inside one, an avatar says no name and a
  badge says itself as text, read with the rest of the row; an `AvatarGroup` is
  "3 people" rather than "3 people, Ada, Grace, Katherine". An avatar given a
  `contentDescription` still says it.
- **An edge [bottom sheet](https://docs.kontour.io/ui/components/bottom-sheet)
  collapsed to a part pinned to its top clears the safe area.** The pinned
  detent counted the safe area only under a part pinned to the bottom, so with
  the part at the top the sheet came to rest with its foot behind the home
  indicator. Not new in this release — the
  arithmetic is 0.3.0's.
- **A [coachmark tour](https://docs.kontour.io/ui/components/coachmark) dims the page
  once, from one step to the next.** Each step had a dim of its own, and the
  next arrived while the last was leaving, so the page went twice as dark
  between steps and came back. The dim stays, and the hole and the bubble
  travel to the next control.
- **A menu's dividers can be seen on the menu.** They were `outlineSubtle`, the
  faintest rule, chosen for a list on `surface`; on a menu's raised panel that
  was 1.15:1 in light and, in dark, 1.06:1 and darker than the panel. A
  [`MenuDivider`](https://docs.kontour.io/ui/components/dropdown-menu), and every menu's `divider()`, is
  the menu's text colour at 12% now — 1.28:1 and 1.39:1, what a list's divider
  stands off a list — and the tier's `outline` at high contrast, as before.
- **A [`Table`](https://docs.kontour.io/ui/components/table)'s fitted column is measured against rows
  spread through the data** — the first twenty, the last ten and twenty between —
  rather than the first fifty alone, and again, widening only, when `items` is a
  new list. A wider date past the first rows was cut off as it scrolled into
  view, and data loaded later never refitted the column.
- **A [`SearchField`](https://docs.kontour.io/ui/components/search-field) is named by its placeholder**,
  and "Search" without one, as are the fields in `NavSearch` and the command
  palette. It had no name at all — a screen reader announced an edit box — and
  nothing from outside could give it one.
- **A [`Select`](https://docs.kontour.io/ui/components/select)'s and a
  [`Combobox`](https://docs.kontour.io/ui/components/combobox)'s options are each a radio button, chosen
  or not, in one group.** Only the chosen one was; the rest announced as
  buttons, so nothing said they were choices. A
  [`MultiSelect`](https://docs.kontour.io/ui/components/multi-select)'s checkboxes now say whether they
  are ticked. A menu of actions is unchanged.
- **A `Dialog`, `AlertDialog` or `CommandPalette` that leaves composition while
  it is up goes with it**, as a popover, a menu and a sheet already did. It
  stayed on screen when its caller went — a screen navigated away from, an `if`
  round it turning false — with nothing left to close it. A dialog whose `key`
  changed while it was up was shown twice. The toast stack's host is the same.
- **A scrollbar on a grid, a staggered grid or a pager is drawn.** It read only
  `ScrollState`s and lazy lists, and drew nothing for anything else; it reads
  the position every scroller in foundation reports now.
- **A browser reporting a POSIX locale no longer blanks the page.** Headless
  Chromium's `navigator.language` is `en-US@posix`, and Compose's `Locale(tag)`
  on the web is `new Intl.Locale(tag)`, which throws on it, through the first
  composition. The browser's languages are cleaned — the `@` modifier and the
  charset dropped, `_` made `-` — and the first `Intl` accepts is used, with
  `en-AU`, the library's own default, when none is. Compose's own
  `Locale.current` reads the same list through the same constructor if anything
  inside Compose asks for it; that half is Compose's.
- **[`LoadMore`](https://docs.kontour.io/ui/components/load-more) asks for the next page when it is on
  screen, not when it is composed.** At the foot of a plain scrolling `Column`,
  which composes everything at once, it chained through every page to the end
  before anyone scrolled. It now waits until some of it is in the window; a
  lazy list's prefetch no longer asks early either.
- **A destination written through a helper draws where the helper is called.**
  A helper written in a navigation block — `fun stop(id: String) = item(…)` —
  closes over that block's scope, and called inside a `group { }` it drew as
  the outer scope's: over a shut group in a rail, unindented in an open one,
  as a circle of its own in a bar, and opening the bar's menu claimed its key
  twice and threw. Every destination call now draws through the scope composing
  the place it is called from. `NavScope` already carried a DSL marker; that
  refuses an implicit outer receiver, but cannot see a captured one.
- **On iOS, swiping back works over a list that is still moving.** A list moving
  from a throw takes the press that lands on it, to stop, and the swipe back
  read that as a control taking the press and left it alone — from the very
  edge as well, and for seconds after a throw, which keeps moving long after it
  stops looking like it. A press that catches a list moving up or down no longer
  counts: a sideways swipe goes back, and one up or down is still the list's.

---

## 0.4.1 — 4 October 2026

A `Hero` bar a mouse wheel could not open again, a segmented control's thumb
that jiggled on a click, and a page indicator you can drag along. Nothing
breaks: an app on 0.4.0 moves to 0.4.1 by changing the version. To get the
wheel fix, put `Modifier.topBarCollapse(state)` where
`Modifier.nestedScroll(state.nestedScrollConnection)` was.

### Added

- **`Modifier.topBarCollapse(state)`** wires a
  [collapsing top bar](https://docs.kontour.io/ui/components/top-bar) to the
  content's scroll. It takes the place of
  `Modifier.nestedScroll(state.nestedScrollConnection)`, and answers a mouse
  wheel as well, below. The connection is still there for wiring the scroll
  yourself.
- **A [`PageIndicator`](https://docs.kontour.io/ui/components/page-indicator)
  can be dragged along.** With `onPageClick`, a press that moves along the dots
  goes to each page it passes, with a `Snap` for each. A pill in the theme's
  `pill` shape grows out of the dots while it is held, and back into them on
  release: `surfaceSunken` in the light, `outline` in the dark. Across or down,
  as the strip runs. A drag used to be a tap wherever it ended.

### Fixed

- **A `Hero` bar scrolled away with a mouse wheel opens all the way when it is
  scrolled back.** It stopped part-way: a list at its top declines a wheel's
  notch before it becomes a scroll, so the bar opened by what was left of the
  notch that brought the list home, and no further. A `Large` bar's collapse is
  short enough for that remainder to cover, and a `Hero` bar's is not. With
  `topBarCollapse` on the content, a notch the list declines finishes the bar the
  way the wheel turned, open or collapsed. Put it where
  `Modifier.nestedScroll(state.nestedScrollConnection)` was to get this.
- **A clicked segment's thumb goes straight across.** A press leans the thumb
  toward the segment, and on release the lean sprang back while the slide began
  from rest, so the thumb stepped back before it went: a jiggle on every mouse
  click, and on a held tap. The slide now starts from where the lean left it.
  The same goes for a `NavBar`, `NavRail` or `TabBar` marker.

---

## 0.4.0 — 3 October 2026

Pages that cover the nav bar on one back stack, a back button that knows its
page, two new components, a top bar over a picture and a tag inside a chip, a
sheet that reaches the top
of the window and clears the keyboard once, and one break: `markerDraggable`.
[Migrating](migrating.md#03-to-04) has everything an upgrade from 0.3 has to
change, as code.

### Breaking

**`NavBar(markerDraggable)` is now `markerDrag: NavBarMarkerDrag`**, and on
`NavigationSuiteScaffold` `barMarkerDraggable` is `barMarkerDrag`.
`markerDraggable = false` is `NavBarMarkerDrag.Off`, and the default is
`NavBarMarkerDrag.SelectOnRelease`, as it was. The new
`NavBarMarkerDrag.SelectWhileDragging` chooses each destination as the marker
reaches it. See [Migrating](migrating.md#markerdraggable-is-now-markerdrag).

### Changed

- **A [`WheelSelect`](https://docs.kontour.io/ui/components/wheel-select) keeps its value
  on the field near the top or foot of the window.** It opens about the field
  where there is room above and below, as before. Where there is not, it opens
  away from the edge: the rest of the wheel runs to the side with room, as a
  `Select`'s menu picks its side, and half of the next row fades out on the
  other. Before, it was pushed along to fit, and its value was no longer on the
  field.
- **`Modifier.parallax` is subtler, and stops when the page does.** A spring
  chased its offset and was started over on almost every frame of a scroll, so
  the content moved rigidly with the page and then glided on by itself for half
  a second after it stopped, by up to 30dp near the window's edges. The offset
  now follows the page directly, eases off towards 16dp, and the default
  `ScrollEffectDefaults.ParallaxStrength` is `0.05`, down from `0.08`.
- **Icons come from Kontour Labs' own build of Tabler**,
  `io.kontour:tabler-icons-outline` and `-filled`, in place of composables'
  `icons-tabler-*-cmp`: every icon of Tabler 3.48.0, where composables' stopped
  at an older release. The library's few system icons are drawn from it, so it
  comes with the library, from the same GitHub Packages repository. The API is
  the same under `io.kontour.icons.tabler`; a few glyphs Tabler has redrawn
  since, the star among them, are a pixel or two different.
- **A coach-mark tour's last step says Done**, beside Back, and the way on is
  filled in the bubble's ink so it reads as a button. It said "Got it", and
  next to Back as two ghost buttons on the accent the pair read as words. A
  tour of one step still says "Got it". `Strings.done` is new.
- **A swipe row's actions are at most 64dp tall**, a two-line row's height,
  however tall the row. On a taller row they sit centred, and a full swipe's
  takeover grows across the strip and not down it. Before, they were as tall
  as the row. `SwipeActions(maxActionHeight = Dp.Infinity)` keeps the old
  height.
- **`StepProgress(gap = 0.dp)` is one continuous bar**, with no seams and a fill
  that stops round at the end of its step. Before, its segments met at their
  round ends and the bar pinched at every step.
- **A disabled control is quieter than an enabled one, everywhere on it.** A
  switch's thumb, a slider's and a range slider's thumbs and a knob's face are
  the page's colour, where the switch's was near-black in light and white in
  dark. A slider's thumb is ringed in the disabled grey. A disabled knob is
  drawn in that grey rather than faded to 38%, which kept a coloured scale
  coloured. A disabled rating's empty marks are fainter than its filled ones. A
  stepper's value, and a field's placeholder, are in the disabled grey. See
  [Accessibility](https://docs.kontour.io/ui/accessibility).
  `SliderDefaults.colours(thumbDisabled)` now defaults to `surface`.
- **A checkbox, radio button or switch in a disabled `SelectionRow` or
  `ListItem` draws itself disabled.** Before, it looked as if it could still be
  changed unless it was given `enabled = false` as well.

- **A `NavBar` with labels is the height of one without.** A labelled
  destination's icon is 20dp, two points above its label, and the two are
  centred in the touch target: a floating bar is 64dp with labels or without,
  where it was 82 with them. Its label and badge stay inside the marker round
  the current destination. A label is ellipsised where the marker's rounded
  bottom runs out, and a badge is moved in off the marker's edge. A bar with
  `NavBarDefaults.glyphMarker()` keeps its 40dp circle and the label under it.
- **A sheet at full height reaches the top of the window**, under the status
  bar, with its top corners the display's own, and its drag handle and header
  padded below the bar. So does one at `Expanded` whose content is taller than
  the window. Both used to stop 12dp short, and a tall `Expanded` sheet a status
  bar short. A floating sheet without `edgeMorph` keeps its margin.
- **A sheet's header keeps clear of a display's rounder corners.** On an iPhone,
  whose corners are about 55pt, or a newer Pixel's 51dp, against the sheet's
  34dp, the header, the drag handle's band and a part pinned to the top move in
  by what the rounder corner cuts into its diagonal: 6dp at 55. The title's
  corner had come within 5dp of the curve. A sheet with the theme's own corners
  is unchanged.
- **A modal opening takes the focus off whatever had it, in another overlay
  too.** A text field in a sheet lets go, and its keyboard goes, when a dialog
  opens over the sheet. Before, only the page lost its focus. A menu or a
  combobox's list leaves the field it opened from focused, as before.
- **Date pickers are a phone's size wherever they are, and shorter.** A day
  cell stops at 44dp, so a calendar stops at 308dp (it was 511dp, with digits
  half as large again); a week is at most 40dp tall where it was as tall as a
  day is wide; and the header and the weekday initials sit closer. At a
  phone's width a `DatePicker` is 307dp tall rather than 379dp. A chosen
  day is a circle as tall as its week, and the arrow a range's dragged end
  shows on a month's first or last day is sized to the day, beside its number
  rather than against it.
- **A command palette puts the closest commands first.** With something typed,
  the label that is the query comes first, then one that starts with it, then a
  word in a label, then a keyword, then the query inside a word; within each,
  the one it covers more of. It kept the caller's order, so the highlight, and
  Enter, could sit on a command that only had the query in the middle of a word.
  With nothing typed the order is the caller's, as before. The ranking is
  `commandSimilarity`; a `similarity` parameter beside `matches` takes another.

### Added

- **A selection marker reaches for the item being pressed.** In a `NavBar`, a
  `NavRail`, a `TabBar` and a `SegmentedControl`, a press on another item leans
  the marker a little toward it, stretching from the edge it is leaving, before
  the finger lifts and the marker goes there. A press that slides off lets it
  settle back. A dragged nav-bar marker now stretches as it leans toward the
  finger, as a segmented control's thumb does. None of it under reduced motion.
  See [`NavBar`](https://docs.kontour.io/ui/components/nav-bar).
- [`CircularStepProgress`](https://docs.kontour.io/ui/components/progress): `StepProgress` round a
  ring, one arc a step from twelve o'clock, through the same animation.
  `gap = 0.dp` makes it one continuous ring.

- **`pageBack()`**, for a back button: going back from the page it is read in,
  or null when back would not leave it. `TopBar(onBack = pageBack())`. A button
  shown while `backStack.size > 1` appeared on the root page during a back
  gesture, because the stack holds the page leaving until the gesture ends. Set
  by `:ui-nav3`'s pages and panes and a one-pane `ListDetailPaneScaffold`'s
  detail; `LocalPageBack` and `rememberPageBack` for a host of your own. See
  [Navigation 3](https://docs.kontour.io/ui/navigation3).

- **Pages over the nav bar, with one back stack:** `:ui-nav3`'s
  `rememberNavigationSuiteSceneStrategy` puts a `NavigationSuiteScaffold`, or
  any frame, round the pages of a `NavDisplay`, so the bar stays put as they
  move, and an entry marked `coversNavigation()` slides in over the bar and the
  page under it. `navigationSuitePadding()` is the bar's height, for a page
  inside the scaffold that is not written in its `content`. See
  [Navigation 3](https://docs.kontour.io/ui/navigation3).

- **A tag at the end of a chip:** `FilterChip { +"Buses"; tag { +"3" } }`. A
  count or a "New" inside the chip's pill, read with the chip as one, "Buses,
  3"; the chip's end comes in so the tag sits concentric with it. `Chip`,
  `FilterChip` and `InputChip` take their content as a `ChipScope`, which is a
  `RowContentScope` with `tag` added, so every existing chip compiles as it
  was. See [`Chip`](https://docs.kontour.io/ui/components/chip).

- [`TopBarStyle.Hero`](https://docs.kontour.io/ui/components/top-bar):
  `TopBar(style = TopBarStyle.Hero, image = { … })` is a `Large` bar over a
  picture that runs under the status bar, collapsing into a `Small` bar as
  `Large` does. The picture runs under the title and fades into the bar's
  colour there, the title standing over the fade in the bar's ink, with a solid
  band at high contrast; the back button and actions sit on discs of the bar's
  colour until the picture has gone.
  `expandedHeight` sets how tall it opens: `TopBarDefaults.HeroHeight`, 360dp,
  from `ComponentDefaults.topBarHeroHeight`, unless you say. On `Large` it is
  the least the bar opens to.

- [`TopBar(fadeUnder)`](https://docs.kontour.io/ui/components/top-bar):
  content passing under a bar fades out beneath it rather than stopping square
  at its foot, the bar's ground thinning out over its last 12dp and gone 4dp
  past it. Any style, off
  by default, and none at high contrast. The bar has to be over the content, as
  a `Scaffold` puts it.

- [`Avatar(border)`](https://docs.kontour.io/ui/components/avatar): a ring round the avatar,
  any `BorderStroke` — a colour, the accent, a gradient — over the picture's
  edge and under its decorations.

- [`DateTimePicker`](https://docs.kontour.io/ui/components/date-time-picker): a `DatePicker` and a
  `TimePicker` as one `LocalDateTime`, side by side from 560dp and one at a
  time under a segmented control narrower. A day tapped keeps the time and a
  wheel turned keeps the day; `onValueChangeFinished` comes once a day is
  tapped or a wheel has come to rest.

- [`TextFieldVariant.Plain`](https://docs.kontour.io/ui/components/select): a field with no ground and
  no edge at rest, for a select at the end of a row or in a sentence — every
  select takes it, `Select`, `MultiSelect`, `Combobox` and `WheelSelect`, and
  stays outlined by default. Focus brings back the tint and the accent edge, an
  error its edge, and at high contrast the edge stays.

- **Wheels say when they have stopped.** `WheelPicker(onSelectedIndexChangeFinished)`,
  `WheelSelect(onValueChangeFinished)` and `TimePicker(onValueChangeFinished)`
  are called once a wheel comes to rest after the reader turned it, as a slider's
  and a rating's already were once the finger lifted. `onValueChange` still
  follows every row passed; a save, a request or a toast belongs in the new one.
  Not called when the caller sets the value.

- [`listSection`](https://docs.kontour.io/ui/components/list-section): a
  titled group of rows inside a `LazyColumn`, as `ListSection` is outside one.
  It draws the heading, each row's `position`, the hairline between rows, the
  footer and the space before the next section, which a lazy list's single
  `verticalArrangement` could not, and its rows slide when the list changes
  (fading in place under reduced motion). A section per `indexedBy` group is
  where an `IndexScroller`'s letters land.

- [`IndexScroller`](https://docs.kontour.io/ui/components/index-scroller): an A–Z rail beside a long
  list. Press a letter or run a finger down them and the list jumps to its
  section, with a tick a letter and the letter shown large beside the finger.
  Every letter stays on the rail, the empty ones dimmed and going to the next
  section; a short rail folds runs of letters into dots and still reaches each.
  `IndexAlphabet` files a word under its label in Latin, Cyrillic, Greek,
  Hebrew, Arabic, kana rows and Hangul initials, by the reader's locale, and
  `indexedBy` groups a list and says where each section starts. Four new
  `Strings`: `sectionIndex`, `otherSection`, `nextSection`, `previousSection`.

### Fixed

- **A card carried by `sharedBounds` keeps its shadow while it travels.** Its
  contents cross-faded in a layer as big as the card, and a layer at part
  opacity is drawn offscreen at its own size, so the shadow outside the card was
  cut off for the whole of a `PageTransition` and came back the frame it ended.
  The cross-fade now fades each thing as it is drawn, with no layer to be cut
  by.
- **A sheet over a text field is lifted clear of the keyboard once.** A bottom
  sheet, a side sheet, a dialog and a toast count only the part of each inset
  that reaches their container. In an app whose root had already made room for
  the keyboard, with `imePadding()` or a padded scaffold, a sheet was lifted by
  the whole keyboard again and stood a keyboard's height above it. On Android, a
  debuggable app whose window pans for the keyboard, which lifts a sheet twice in
  a way the library cannot see, now gets one line in its log saying so.
- **A drag that starts on another segment or destination ticks as the marker
  jumps to it.** Press a segmented control's third segment, or a nav bar's
  third destination, while the first is chosen, and drag on: the thumb or
  marker goes to the third with a tick, then on. That first jump was silent,
  because the detent was armed on the item under the finger rather than the one
  the marker was on. A segmented control's thumb also ran one pointer move ahead
  of the finger for the whole of a drag, so a first move that stopped just short
  of a boundary crossed it.
- **A rating's stars sit together on a touch screen.** Each 24dp star reserved
  a 48dp target of its own, so on a phone there was 28dp between one star and
  the next, more gap than star. The row takes every press itself, so it is the
  target now: at least a target tall, with the stars `RatingDefaults.Gap` apart,
  as a read-only rating's always were.
- **The month-change arrow in a range drag is easier to catch.** Dragging a
  range's end past the month's first or last day starts the month turning only
  once the finger has passed the little arrow there, and that meant the arrow's
  own row: a finger a little below the last week, or coming at it from just
  above, went past without starting it. It now catches half a row outside the
  grid and a third of a row toward the next week in. The blank beside the day,
  where a finger arriving from the week above lands, still does not.
- **A range dragged over days it may not have stops at the last it may.**
  Paged into a month that `isDateSelectable` closes part of, a range kept the
  last month's end and the whole new month was painted as in it, until the
  finger found a day it could have. Over a day it may not have, a dragged range
  now reaches as far toward the finger as it can, in any month, and paints
  nothing past that.
- **A sheet dragged to the top by its content climbs with the finger.** Pulled
  up from a lower detent by a scroll in its content, under a status bar, a sheet
  that reaches the top leapt the last status bar's height in one frame. Its
  content waits below the bar while its edge goes on to the top, and the peek
  detent, measured against the edge, changed with every pixel of that climb;
  each change rebuilt the anchors, and with nothing holding the drag a rebuild
  snaps to the nearest one. The peek is now measured in the content's own
  frame.
- **A bottom toast stands above the navigation bar.** A toast raised on a page
  with a `NavBar` came up over the bar, on top of the destinations. The bar now
  tells the overlay host where it is, and a bottom `ToastHost` stands a little
  above it, or above the window's insets, whichever is higher. A page that covers
  the bar brings the toasts back down with it; a bar partway down a page is left
  alone.
- **A quick back swipe on Android no longer stalls as it is let go.** The
  release read the finger's speed from the last 40ms of the platform's events,
  and a quick swipe can leave fewer than two there: measured as nothing, the
  page stopped on the lift and then picked up. It now takes the swipe's speed
  over its whole length where that is quicker, and never leaves slower than
  half its pace. A two-pane detail let go at the end, as the relay hands it
  over, pops at once rather than waiting out a fixed 200ms.
- **A toast has an edge over anything of its own colour.** The toast in front
  takes the rim the ones waiting behind it already had, a hairline of its own
  content colour: over a FAB, near-black on near-black, the two used to run
  together, and a black shadow shows on nothing that dark.
- **A list comes to rest once after a back gesture.** Back from a page over a
  `listPane()` entry, carried all the way by the gesture as a swipe's release
  does, finished, then the list jumped back three quarters of the way and came
  in again. An app that reads its own back stack builds its entries afresh on
  every pop, and the list's role was equal only to itself, so the scene the pop
  settled on was not the one the gesture had brought in. Every `listPane()` is
  now equal to every other.
- **A text area's placeholder starts at the top, where its text does.** It was
  centred in the area, a line or more below where the first character goes, and
  cut to one line however long it was. It now sits at the top start (the top
  right, right to left) and wraps over the lines the empty area has. In a
  single-line field the caret of an empty field sat a pixel below the
  placeholder and jumped up a pixel at the first character; it now starts on
  the placeholder's line.
- **An open search keeps clear of every edge.** `NavSearch` and
  `NavExpandingSlot` stood their panel on the keyboard and cleared only the
  bottom and the sides, so results tall enough to reach the top of the window
  ran under the status bar; hung from the top, long results ran under the
  keyboard. The panel now clears the window's insets and the keyboard on every
  side, wherever it stands, and both take a `windowInsets` for a caller that
  clears an edge itself.
- **A command palette keeps clear of the window's sides.** It took its width
  cap and nothing else, so on a phone it ran from one edge of the glass to the
  other. It now keeps `Theme.spacing.md` from either side, as a `Dialog` and a
  bar's expanding panel already kept a margin of their own.
- **A command palette's results fade at an end there are more of them.** They
  were cut off square at the panel's foot, and a row cut off at the edge reads
  as the last one. They now take `fadingEdges`, which stands down at high
  contrast as it does everywhere.

---

## 0.3.0 — 30 September 2026

Sheets that pin a part and keep one inset, a nav bar you can drag across, three
new components, and one break: `SettingRow`. [Migrating](migrating.md#02-to-03)
has everything an upgrade from 0.2 has to change, as code.

### Breaking

**`SettingRow` is removed. Use `SelectionRow(onClick = …)`**, which takes the
same content: `+"Theme"`, `leading {}`, and the current value in
`trailing {}`. Like `SettingRow`, it is a silent `Role.Button`, and
`onClick = null` shows a value that cannot be changed there. One default
differs:

- `SettingRow` defaulted to `position = GroupPosition.Only`, which drew the
  sunken card.
- `SelectionRow`'s `position` defaults to `null`, which draws a bare row.
- To keep the card, pass `position = GroupPosition.Only`.

A `SettingRow` that held a switch should be
`SelectionRow(selected, onSelectedChange, role = Role.Switch)`.
`ListGroupScope.setting(…)` in a `ListSection` is unchanged.
See [`SelectionRow`](https://docs.kontour.io/ui/components/selection-row).

### Changed

- **A swipe row's actions keep a lone row's shape in a group.** Before, they
  took the row's `shape`. In a group, a middle row's actions came out nearly
  square, and a first row's were rounded only on top. `SwipeActions` and
  `SwipeToDismiss` now draw their actions in `actionShape`, which defaults to
  `ListItemDefaults.Shape`. If your rows have their own corners, pass the same
  shape as `actionShape`.
- **A `NavBar`'s destinations share it in equal cells, and its marker is round
  the whole current destination**, glyph and label, in the bar's own shape: a
  capsule in a floating bar. Before, each destination was a circle and the marker
  a circle behind its glyph. For that look, pass
  `itemWidth = NavBarItemWidth.Natural` and
  `marker = NavBarDefaults.glyphMarker()` (on `NavigationSuiteScaffold`,
  `barItemWidth` and `barMarker`).
- **A `NavBar`'s marker can be dragged** from destination to destination, with
  a snap at each. The destination under the finger when it lifts has its
  `onClick` run once, and a tap is still a tap. `markerDraggable = false` turns
  it off, and on `NavigationSuiteScaffold` it's `barMarkerDraggable = false`.
- **A tap on a `NavBar`'s surface between destinations stays on the bar.**
  Before, it reached the page beneath.
- **A floating `NavBar`'s ends match the gaps between its destinations.**
  Before, the ends had about a third more room. A bar given its own
  `arrangement` keeps the old padding.
- **`NavigationSuiteScaffold`'s `action` sits beside a floating bar**, not
  inside it. A docked bar keeps it at the end.
- **A `Large` `TopBar` collapses by carrying its title into the bar, and the bar
  shrinks.** Before, the title faded between two sizes at a fixed height.
  Its subtitle travels with it, and the collapsed bar is a `Small` bar with
  the subtitle under its title, where before the subtitle faded out.
  Because the bar now shrinks, a list under it moves too, so driving
  `collapseProgress` from the list's scroll now moves the rows twice as far as
  the finger. Pass `collapseState = rememberTopBarCollapseState()` instead, and
  give the list its `nestedScrollConnection`. The bar then takes the scroll it
  gives up, and the list takes the rest.
- **On Android, a back gesture finishes at the speed the finger let go at**, in
  pages, panes and overlays alike. Before, it finished at a fixed pace, so a
  flick slowed down when it was released. A back button press goes through at
  once.
- **On iOS, swiping back takes no more effort than in a native app.** Letting go
  is decided by where the page would come to rest if it coasted on, by UIKit's
  own deceleration, so a swipe at an ordinary pace a third of the way across
  goes back. Before, it had to pass half the width or go faster than 1000dp a
  second. A swipe more sideways than up or down counts from anywhere on the
  page, not only one twice as sideways, and the page stays under the finger
  rather than a touch slop behind it.
- **A trackpad or a mouse can make a full swipe on a `SwipeActions` row.**
  Carried past the point of no return by a sideways scroll or a two-finger pan,
  the row runs its outermost action when the gesture ends there, as it does
  under a finger. Before, a scroll could open the actions but never run one.
- **A bottom sheet's header has no forehead.** The drag handle's 24dp band is
  the content's top padding, and a `SheetHeader` under it adds nothing more: it
  measures to what it draws, so its close button's empty top reaches into the
  band, and its title is 16dp higher than it was. It has
  `BottomSheetDefaults.ContentPadding`, 16dp, beside it and below it, and so do
  pinned parts. Before, a collapsed header had 44dp above its title and 16dp
  beside it.
- **A bottom sheet is at most 480dp wide on a wide window**, a side sheet's
  width, where it was 640dp: half of a modest desktop. Set
  `ComponentDefaults.sheetMaxWidth` to keep the old width.
- **A `RangeSlider` takes a finger on each thumb**, and both thumbs can be
  dragged at the same time. Before, a second finger did nothing.

### Added

- [`WheelSelect`](https://docs.kontour.io/ui/components/wheel-select): a field that opens into a wheel
  when tapped, and turns the wheel when dragged up or down while closed.
- [`DisclosureListItem`](https://docs.kontour.io/ui/components/disclosure-list-item): a row that opens
  onto more of itself, inside the same card.
- [`Modifier.pressable`](https://docs.kontour.io/ui/components/modifier-pressable): makes a component of
  your own pressable the way the library's are. It brings the press, hover,
  focus ring, cursor and 48dp target, and takes a long press, felt once, and a
  double click.
- `pinned { }` in a sheet's content: a part pinned to the bottom of what the
  sheet shows, or with `SheetPin.Top` under its handle, drawn over the content,
  which scrolls behind it. On the sheet's colour, or with
  `containerColour = Color.Transparent` the content goes under it and shows
  round it. `SheetDetent.pinned()` is the size that shows the pinned parts and
  nothing else: a sheet that collapses to its search field. See
  [`BottomSheet`](https://docs.kontour.io/ui/components/bottom-sheet).
- `SelectionRow(onClick)`, and `position` on both `SelectionRow` overloads, so
  a group can mix toggles, rows that open a choice, and plain rows.
- [`NavBar`](https://docs.kontour.io/ui/components/nav-bar): `shape`; `itemWidth`
  (`NavBarItemWidth.Natural` or `Equal`); `marker`
  (`NavBarDefaults.glyphMarker()` or `destinationMarker()`); `markerDraggable`;
  and `action`.
- `BottomSheetDefaults.ContentPadding`, the one inset a sheet keeps round its
  content.
- `NavigationSuiteScaffold` passes those on as `barShape`, `barItemWidth`,
  `barMarker` and `barMarkerDraggable`.
- `PageIndicator(orientation = Orientation.Vertical)`.
- `TopBarCollapseState`, `rememberTopBarCollapseState()` and
  `TopBar(collapseState)`.
- `SwipeActions(actionShape)` and `SwipeToDismiss(actionShape)`.
- `SystemIcons.ChevronUpDown`.

### Fixed

- **A `Pagination` with `allowJump` spread out.** Each tappable ellipsis
  reserved a whole touch target, 44dp on iOS and the web and 48 on Android, so
  the row grew and a phone showed fewer pages. A gap is now 24dp wide whether it
  can be tapped or not, so turning `allowJump` on moves nothing. A plain gap is
  a few dp wider than it was.
- **A long press lost after switching input.** A component's long press
  stopped working after the input changed between mouse, keyboard and touch,
  for example after the first tap on a laptop with a touchscreen.
  `Modifier.pointerCursor` removed its node from the modifier chain when the
  input changed. It now keeps it there.
- **A tap on a bar or a panel reached what was underneath.** A tap on a
  `TopBar` between its title and its actions pressed the row scrolled under it,
  and the same went for any blank part of a `Surface`: a card over a map, a
  toolbar over a canvas, a tooltip, coach mark or popover with no scrim over the
  page. `NavBar` had been fixed for this on its own. Every surface now keeps
  the taps that land on it from what is beneath it, as Material's does. The
  bars — `TopBar`, `NavBar`, `NavRail`, `TabBar` and `Toolbar` — also keep a
  press on nothing from a clickable container round them, so a toolbar inside
  a drawing canvas no longer draws. A drag from a bar still scrolls the page.
- **The page jumped when one overlay opened over another.** With a modal sheet
  open, a dialog brought the pushed-back page forward to full size in one frame,
  and pushed it back once the dialog had gone. A sheet over a sheet did the same,
  and the page lightened and darkened again round any second dimmed overlay. The
  host took the backdrop and the dim from the topmost dimmed overlay alone. Every
  open overlay now keeps doing what it asked to, so the page stays where it was.
  The overlay underneath dims, and blurs under a dialog, with the one above it.
  See [several overlays at once](https://docs.kontour.io/ui/overlays).

---

## 0.2.2 — 29 September 2026

The first release installed from a tag that still exists. The library code is
the same as 0.2.1. Only the release's CI and its install instructions changed.

**0.2.0 and 0.2.1** were tagged on 28 and 29 September. Their release runs failed
while building the documentation site, and their tags were later removed. 0.2.2
contains everything in both, so install 0.2.2 rather than either of them.

### Changed, since 0.2.0

- **A swiped toast shrinks away where it was let go.** Before, it slid off the
  way a toast that times out does, and its fade clipped it at its resting edge,
  so most of it vanished at once. The cards behind now ease back into place
  instead of snapping there as it goes.
- **A `NavBar` search, or any weighted `slot`,** stops at a maximum width
  rather than stretching across a wide window.
- **In a browser, a sideways scroll moves a `SwipeActions` row** a pixel at a
  time. It read each pixel as a wheel notch, so one trackpad event threw the row
  past every action it had.
- **`Modifier.revealOnScroll`:** a card's shadow fades in with the card.
  Before, the fade cut the shadow off, and it came back in one frame as the fade
  ended.

### Added, since 0.2.0

- New `richText` verbs: `underline`, `style(typography.titleLarge, …)` for a
  role from the type scale, `highlight`, `colour` and `gradient`. See
  [Text](https://docs.kontour.io/ui/components/text).

---

## 0.2.0 — 28 September 2026

The first release anyone used, and where these pages begin.

0.1.0 was published by hand on 16 August 2026 and never tagged. Nobody built on
it, so what moved between the two is not listed here. The migrating guide has
the full list of renames, reorders and changed types. It stood until 0.2.2 and
is kept in the repository's history:
[Migrating, 0.1.0 to 0.2.0](https://github.com/kontour-labs/ui/blob/7717dec541b87a794769a49af4c0e14d9bff2c88/ui-docs/content/migrating.md).

What 0.2.0 is, in outline:

- **Three modules at one version:** `:ui`, the components, tokens and theme;
  `:ui-nav3`, the pane scaffolds and page motion for Navigation 3; and
  `:haptics`, one haptics player for Android, iOS, the web and macOS.
- **Components,** across actions, selection, text editing, date and time,
  display, collections, overlays, sheets, navigation and adaptive layout. See the
  [map](https://docs.kontour.io/ui/components).
- **Back handled for you:** Android's predictive back and iOS's swipe back, in
  pages, panes, sheets and dialogs. A modal that may not be dismissed keeps back
  to itself. See [Overlays](https://docs.kontour.io/ui/overlays) and [Navigation 3](https://docs.kontour.io/ui/navigation3).
- **High contrast and reduced motion,** answered by every component. Each
  component's page has an Accessibility section that says how. See
  [Accessibility](https://docs.kontour.io/ui/accessibility).
- **Localisation,** with no bundled translations: a locale, with number, date
  and plural formats; `Strings` built for word order and plurals; pseudo-locales
  for testing; and right-to-left layout throughout. See
  [Localisation](https://docs.kontour.io/ui/localisation).
- **Haptics** by intent rather than by vibration, with a policy for what buzzes
  and what doesn't. See [Haptics](https://docs.kontour.io/ui/haptics) and [Theming](https://docs.kontour.io/ui/theming).
- **Text:** `richText` and inline Markdown, and `SelectableText` for a region
  whose text can be copied.
- **The Kontour Labs violet** as the default accent.
