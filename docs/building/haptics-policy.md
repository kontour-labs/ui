# What the library buzzes for

The haptics policy, for both libraries. `docs/checks/check-components.py` holds the
Compose library to the first table: a component in it has to play something, and one
that plays something has to be in it. What it means for an app is on
[docs.kontour.io](https://docs.kontour.io/ui/compose/haptics).

There are two tiers. **An outcome reports something the user could not otherwise
tell**, and plays at every level above `Off`. **A tap acknowledges a press** on
a control whose job is to answer one. It says nothing the eye is not also
getting, so it is the tier a level can drop. Everything not on a row below is
silent whatever the level:

| Fires | Where | Why |
|---|---|---|
| A **detent crossed under a finger** | `Slider`, `RangeSlider`, `Knob`, `WheelPicker`, `Rating` dragged, `ColourPicker`'s palette, a `DateRangePicker`'s range drawn day by day, `ActivityCalendar` scrubbed, a `Scrubber` dragged or thrown from one of its parts into the next, a `Chart` scrubbed from place to place, a `SectorChart` stepped round its parts, `IndexScroller` run down | `Tick`, the lightest selection tick. The finger is between two values and the eye is on something else. All of them go through `DetentTicker`, which has the once-per-crossing guard and the rate limit. A rating's marks are here and not with the presses, because a click per star, twice with halves, felt heavy against every other drag. |
| A **resting place passed under a finger** | `SegmentedControl` dragged, a `NavBar`'s, a `NavRail`'s or a `TabBar`'s marker dragged, `TabBar` swiped, `BottomSheet`, `Carousel` and its page indicator or `ThumbnailStrip` scrubbed, `ReorderableItem`, `Modifier.dragSource` and `dragItems` carried to a new place, a `DocumentTabs` tab dragged along its strip, an `EventCalendar` swiped to a day, week, month or year, and an event carried, stretched or drawn out on it a step at a time | `Snap`, a notch firmer than a detent, for a few large steps: a segment, a tab, a detent the sheet will settle on, a page, a row's new slot. Android's own pair is `SEGMENT_FREQUENT_TICK` and `SEGMENT_TICK`, and this is the second. iOS has one selection tick, and plays both the same. It is not rate-limited, because a row the hand did not feel move is one the eye has to go looking for. A released flick is still the hand's gesture, so the page or detent it lands on is reported too. One reached in code is not. |
| A **threshold passed** | `PullToRefresh`, `SwipeActions`, `Switch` dragged, `Toast` swiped, `BottomSheet` dragged towards hidden, a `DocumentTabs` tab pulled off its strip, and onto another | What letting go will do has just changed, and nothing on screen said so first. It is `DragThreshold` on the way in, and the softer `DragThresholdBack` on the way back out. Every line has a little slack on the way back, so a finger resting on it is one report and not one a frame. |
| A **control without steps dragged** | `Slider`, `RangeSlider`, `Knob`, `ColourPicker`'s square and its hue and opacity tracks | `Scrub`, a texture: faint grains a fortieth of the travel apart, closer and firmer the faster the value moves, and nothing while it is still. Each grain has a strength of its own, so the hand feels the speed. They share the rate floor, at 50ms and not a detent's 80, because a texture is meant to run together at speed. A stepped control has its detents instead. |
| A **slider run into its end** | `Slider`, `RangeSlider`, `Knob`, `Scrubber`, `ColourPicker`'s square and tracks, `PaneScaffold`'s divider | `Limit`, a dull knock and not a click, once per wall a drag runs into. Holding against the stop is one report, and backing off and pushing again is another. A finger held against the stop trembles, so the wall re-arms only once the drag has come 4% of the travel clear of it. It uses the finger's position and not the drawn squash, so it reports under reduced motion too. |
| A **range's thumbs meeting** | `RangeSlider` | `Bump`, a soft knock lighter than a wall, once as the dragged thumb reaches the other. Shoving it on is the same meeting, and parting and meeting again is another. A drag that starts with the two together has to part them first. |
| An **action arriving under a finger** | `SwipeActions` | `Tick`, soft, as each action reaches its full size while the row is dragged. The actions come out one after the other. It plays only as they grow, and re-arms with a little slack, so a finger resting on the moment is one tick. |
| A **hold under way** | `AnimatedCounter` warning of a fall | `Hold`, which is *sustained*: a faint continuous rumble that builds for as long as holding on will do something, so the wait doesn't feel stuck. It stops before the outcome, which is its own threshold. A counter's warning takes it only half way up its ramp, for as long as its digits shake. Dropped under `Reduced`, with the other haptics that report progress. |
| A **long press becoming a gesture** | `Menu`, `Tooltip`, `ReorderableItem`, `Modifier.dragSource` and `dragItems` held, a `DocumentTabs` tab held, `ActivityCalendar` scrubbed, a `DateRangePicker`'s day held or an end of its range held (a tap on one is silent), an `EventCalendar`'s event or empty time held, a `Chart` held to mark a range, `Modifier.pressable` long-pressed | The press has been held long enough to mean something, and nothing has visibly happened yet. A dragged row's landing is a soft `GestureEnd`, only after a move: one put straight back plays nothing. A carried card let go over a target that will not take it is a `Reject` on its way home. `Modifier.pressable` gives a component of your own the same report, with the platform's own long-press buzz turned off so it is felt once. |
| A **destructive question arriving** | `AlertDialog(destructive = true)`, and a `Dialog` whose `actions` hold a `confirm(destructive = true)` | `Warn`, the platform's own warning. The only one that fires *before* the thing it is about. Once per question, from either. Optional: see `hapticWarning`. |
| A **full swipe done** | `SwipeActions` | `Confirm`, as the drawn tick completes, on a swipe the hand let go of. With the tick off, it plays as the action runs. A tapped action is the same, as its tick completes. |
| A **menu's items arriving** | `FabMenu` | `GestureEnd`, once for each item on the frame it lands, softer each time. The items are 50ms apart, so each is felt on its own. Under reduced motion, where nothing flies, there is one. Nothing on the way back. |
| A **toggle flipped by a press** | `Checkbox`, `Switch` tapped, `IconToggleButton`, a password field's reveal, `Chip`, `SelectionRow`, `Table` selected, `MultiSelect`, a chart's legend entry hiding its series | `ToggleOn` or `ToggleOff` by the value it is changing to: a crisp tick on, a low one off, Android 14's pair for this. It shares the tap's rate limit. A row answers for the control in it, which stays silent inside the row. |
| A **control answering a press** | `RadioButton`, `SegmentedControl`, `Stepper`, `Rating`, `ColourSwatchPicker`, `ColourPicker`'s palette, `CalendarMonth`, `ActivityCalendar`, `Accordion`, `ExpandingListItem`, `DisclosureListItem`, a `NavScope` group's disclosure, `AnimatedCounter` landing a fall it warned of | `Tap`, a light impact, a step above the texture of a detent going past. Anything that picks a value answers only a change: a radio, a segment, a swatch, a day or a score pressed on the choice already made says nothing. A counter is not a control, and taps only where it was asked to warn. Every one of them goes through one helper, with one shared rate limit. |

Nothing else does. A `Button` press, a tab, a menu item, a page control, a
navigation destination and a stepped slider that is *tapped* and not dragged are
all silent at every `HapticsLevel`, because they perform no intent at all.

**Nor does a pointer passing over anything.** A Mac plays these on its trackpad,
under the finger that is moving the pointer, so a chart would tick for each
place the pointer crossed. A hover (a pointer moving, arriving or leaving with
no button or finger down) plays nothing, whatever it changes on screen.

The theme keeps that rule. It watches each pointer event at its root, and every
helper above (`DetentTicker`, `rememberTapFeedback`, `rememberToggleFeedback`,
`rememberHoldFeedback`) asks it before playing. So a component of your own that
ticks from a hover is quiet on one too. A click, a drag with the button held, a
scroll and a trackpad's pan are not hovers: a slider dragged on a Mac's trackpad
ticks there as it does under a finger on a phone.

**A slider has an end stop**, because the thumb is under the finger doing the
pushing, and the value the finger is after is somewhere else on the screen. It
is on the sliders only. The carousel's first and last page and the wheel's ends
stay silent: a hand turning a wheel is already told about every row it crosses,
so a report for the last one adds nothing.

**A button is left out on purpose.** It may appear twenty times on a screen, and
its press is already answered by a state change, a navigation or a dialog. The
tap row above is for controls that change a *value* under your finger and show
it in a mark small enough to miss.

The switch is on two rows. Tapping it is a decision you made, and reports as a
tap. Dragging it past its midpoint is a threshold you cannot see coming, and
reports as the heavier threshold.

## Why it used to do much more

The library previously fired on **57** call sites. Every `clickable` and every
`toggleable` in it buzzed, so a form with a dozen fields was a dozen vibrations.
A stepped slider fired on the press *and* on the release for a gesture that
crossed nothing. A swipe row fired four different intents across one swipe: a
tick per action width uncovered, the commit threshold, a confirmation when the
action ran, and a settle when the row came back. A `WheelPicker` fired the
moment it was composed, before anything touched it, so opening a `TimePicker`
was three buzzes.

**Ten sites are left, for more than thirty components.** Many controls still
answer a press, and on and off feel different, but they share the calls.

Two shared helpers do that. `DetentTicker` is one call site for every snapping
component in the library, such as the sheet's detents, the carousel's pages, the
toast's threshold and the switch's midpoint, so a component joining it adds
none. `rememberTapFeedback` is one more, for every control that answers a press.
Between them the twenty-eight components on the table above share two `perform`
calls, so they share the rate floor too.

The other sites are shared in the same way. The switch and `SwipeActions`' point
of no return go through the ticker, because a threshold is a detent with two
sides, and so do `PullToRefresh` and a reorder's crossings. A hold is a site of
its own, because a *sustained* haptic is a call site too, and so are the toggle
helper and a slider's texture. There is one helper for every long press, and one
call for a swipe's confirmation by either of its routes.

The two-tier rule above removed the original forty-seven. The build holds it
with a count: it fails if the number goes up without the table going with it.
Components are held to it by intent and not by haptic. One that performs no
intent is silent under every level *and* under a replacement dispatcher.

## Every site, before and after

This is what the count is made of. Read it when the answer to "should this
buzz?" is not obvious: each row has the reason for what was removed or added.

| Component | Fired | Now | Why |
|---|---|---|---|
| `Slider` | `Tick` on press, `Tick` per step dragged, `GestureEnd` on release | `Tick` per step **dragged**, or `Scrub` without steps; `Limit` on running into either end | A tap sets a value without travelling, so it crosses no detent. The release crosses nothing either. The end stop is a dull knock and not a click, because a wall is not a choice. Without steps the drag was silent from end to end, and now has a texture. |
| `RangeSlider` | The same three | `Tick` per step dragged, or `Scrub` without steps; `Limit` at either end of the track; `Bump` as one thumb meets the other | The slider's rule, with two handles. Running into the other thumb is the lightest knock there is, once per meeting. |
| `Scrubber` | Nothing: new in 0.5.14 | `Tick` for each boundary between its parts dragged across; `Limit` on running into either end | A timeline's parts are its detents, the places a reader dragging through it while watching the screen above wants to feel. There is nothing between them, because a texture over a band hours long would have no meaning. A press that lands on the playhead's new place crosses nothing, as a slider's does. A throw ticks at the boundaries it carries across and knocks at an end it runs into, as a finger would. |
| `Knob` | — | `Tick` per step turned **or spun past**, or `Scrub` without steps; `Limit` on running into either end | Built to the slider's rule from the start. A spin after a flick is still the user's gesture, so its steps tick and its texture fades as it slows. Keys and assistive actions set a value without travelling and are silent. |
| `WheelPicker` | `Tick` on composition, `Tick` per row, `Tick` through a caller's spring | `Tick` per row | `snapshotFlow` emits its current value first, so every wheel buzzed on arrival: three for a `TimePicker`, before the screen had finished appearing. A `Reject` at the first or last value was tried and removed. A drum is turned without being looked at, but it had already reported every row on the way. |
| `SegmentedControl` | `Selection` on tap, `GestureEnd` on release | `Snap` per segment **crossed**, `Tap` on a change | A thumb sliding past a segment passes a resting place. Those are a few large steps, so it is a `Snap` and not a detent's `Tick`. A press reports that the control took it. The `GestureEnd` went because the eye is on the thumb as it arrives. |
| `TabBar` | `Selection` on tap ×2 | `Snap` per tab crossed by a **swipe**, or by the dragged marker | The same distinction. Tapping a tab is watched, and swiping past one is not. |
| `NavBar`, `NavRail` | — | `Snap` per destination the dragged marker **crosses** | The segmented control's rule for the same gesture. Nothing on a tap, and nothing on the lift: choosing a destination changes the page, which the eye is on. |
| `ReorderableItem` | `LongPress`, `GestureEnd` on drop | `LongPress` (touch only), `Snap` per position change, a soft `GestureEnd` on a drop that moved | The position changes are the news, once per gap crossed, through the ticker with an index that only goes up. The drop is a soft landing after them, and nothing for a row picked up and put straight back. The long press does not fire on the mouse-and-handle path, where there is no threshold to announce. A row moved by a key, or by a screen reader's action, is silent: no finger is carrying it. |
| `PullToRefresh` | `DragThreshold` | `DragThreshold`, and `DragThresholdBack` backing off | One says letting go will do something, and the softer one says it no longer will. Letting go past it is neither: the indicator going home is the refresh starting. |
| `SwipeActions` | `Tick` per action width, `DragThreshold`, `Confirm` on run, `GestureEnd` on settle | A soft `Tick` as each action reaches full size, `DragThreshold` at the point of no return, `DragThresholdBack` backing off it, `Confirm` as the drawn tick completes (or as the action runs, with the tick off) | The line past which letting go runs the action is reported through `DetentTicker` as a two-sided threshold. The confirmation is the one thing the eye and the hand should both get. It is only for a release, so a row moved in code is silent. The tick is not per `actionWidth` crossed. It plays as each action arrives at its full size, one after the other, only growing, and only under a finger or a trackpad. |
| `Switch` | `Selection` on tap, and on the crossing, and on release | `ToggleOn` / `ToggleOff` on a tap, `DragThreshold` / `DragThresholdBack` on the **crossing** of a drag | Two gestures, two different reports. The drag commits as the thumb goes over the midpoint, so what letting go will do changes under the finger and nothing on screen has said so. The tap reports because a silent switch seemed dead next to a checkbox that answers. On and off feel different, both ways. |
| `BottomSheet` | — | `Snap` per detent **dragged** across or flicked onto, `DragThreshold` / `DragThresholdBack` towards and away from hidden | `targetDetent` changes the instant a drag passes the threshold, but it also changes when code calls `animateTo`, and a sheet should not buzz when it is opened in code. `SheetState.draggedByHand` tells the two apart, from the drag's own interaction source. The settle a release starts is still the hand's, and reports where it lands. Hidden is a dismissal and not a resting place, so it is a threshold, as a toast's is. |
| `Carousel` | — | `Snap` per page crossed **under a finger**, and the page a flick lands on | A carousel's pages are resting places: the card snaps to one and rests there, and the eye is on the card and not on a counter. A page reached any other way is not reported: the accessibility actions, the indicator's dots and an autoplay all call `scrollToPage`. A `PageIndicator` dragged along reports the pages it passes itself, and the carousel following it stays quiet. A short flick onto the next card counts, although the finger lifts before the page changes. |
| `ThumbnailStrip` | — | `Snap` per page crossed as the strip is dragged | The strip is a carousel's pages dragged by their thumbnails, so it feels as the carousel does: a page passed under the finger, once each. A thumbnail pressed, a key or a screen reader's action goes there quietly, as a dot pressed does. |
| `Toast` | — | `DragThreshold` as the swipe passes its dismiss point, `DragThresholdBack` coming back | One report at the one moment in the gesture that has a consequence, and the softer one undoing it. The threshold is *derived from the release's own condition*, so one expression decides the buzz and the dismissal. |
| `AlertDialog` | — | `Warn`, for a destructive alert | The only haptic that fires for something that has **not** happened yet. Opt-out, and it does nothing on a non-destructive alert however it is set. |
| `Dialog` | — | `Warn`, for a destructive `confirm` in its `actions` | The same warning, from the same place in the code, for the same question asked with a form: type the account's email to delete it. Once as the dialog arrives, opt-out with the confirm's `hapticWarning`, and never twice from an `AlertDialog`, whose own warning stands in for its confirm's. |
| `Menu`, `Tooltip` | `LongPress` | `LongPress` | The press has been held long enough to mean something and nothing visible has happened yet. |
| `Menu` item | `Selection` | — | A menu item is a button. |
| `Rating` | `Selection` per star, `GestureEnd`, one more on tap | `Tap` for a press that changes the score, `Tick` per mark **dragged** across | A drag is how the value gets *chosen*: every mark the finger passes is a value taken, and the mark is small enough to miss. A `Tap` per mark is a click, twice a star with halves, and a fast drag across five stars felt heavy against every other drag. A mark crossed has a detent's weight. The press that sets the score is a press. |
| `Stepper` | `Tick` ×2 | `Tap` on each button | Not `Tick`, because nothing snaps. A `Tap` acknowledges the press and drops at `Reduced`. Its counter, which rolls with the value, says nothing of its own: a counter taps only where it was asked to warn. |
| `Checkbox`, `RadioButton`, `Chip`, `ColourSwatchPicker` | `Selection`, part of 11 sites | `ToggleOn` / `ToggleOff` for a checkbox and a filter chip, `Tap` for a radio (on a change) and a swatch | The controls the press tier is *for*: a value that changes in a mark a few millimetres across. A toggle reports which way it went. A radio pressed on the choice already made says nothing, because nothing happened. |
| `SelectionRow`, `Select` | `Selection`, the rest of those 11 | `SelectionRow`: what its control would; `Select`: — | A row answers for the control in it, which is given a null callback and stays silent. So a checkbox in a settings row reports as the same checkbox alone does. A select is a field, and answers with a layout change big enough to see. |
| `IconButton`, `FloatingActionButton` | `Selection` ×2, `Confirm` ×3 | — | A button press is the least surprising thing a screen does. |
| `Accordion`, `CalendarMonth` | `Selection`, part of 5 sites | `Tap` | Disclosure and a date cell. A cell in a month grid is the smallest target the library has, and a panel opening beneath the fold is a press whose answer is off screen. |
| `ListItem`, `TimePicker` | `Selection`, the rest of those 5 | — | A row navigates. A `TimePicker` is three `WheelPicker`s that report their own detents and their own ends, and a fourth report would be the same news twice. |
| `Breadcrumbs`, `NavRail`, `NavExpansion`, `NavDestination`, `Pagination` | `Selection`, 6 sites | — | Navigation. The screen changing is the feedback. |
| `ExpandingListItem` | `Selection` | `Tap` | Same case as the accordion, in a list. |
| `DisclosureListItem` | — | `Tap` | The same disclosure, opening inside its own row. |
| `Modifier.pressable` | — | `LongPress` on a long press, nothing on a press | What the library's own long presses report, for a component it does not ship. A press is silent, as a button's is. |
| `ColourPicker` | — | `Tap` for a palette cell pressed, `Tick` per cell dragged across; `Scrub` across the square and along a track, `Limit` at their edges | The palette's cells are detents, since the colour visibly steps, and a press on one answers as a swatch's does. The square and the tracks are continuous sliders, with a slider's texture and ends a finger can lean on. The square's texture follows the distance the cursor travels, and each of its four walls knocks once. |
| `AnimatedCounter` | — | A faint `Hold` rumble while a warning runs and a `Tap` as the number lands, where `warnBefore` asks for one and `hapticWarning` is left on | Once each per warning, for as long as the digits shake and as they settle. A drop landing mid-wiggle is part of the warning already running. It plays in one direction only, and only on a counter that warns, where a falling number is a seat count or a time remaining the reader may be about to act on. A tap on every fall would buzz every second on a seconds countdown, and answer a stepper's minus twice. It plays whether or not motion is reduced, because a reader who asked for less movement sees the drop least. |
| `PaneScaffold` | `DragThreshold`, `GestureEnd` | `Limit` as the divider meets a pane's minimum | The divider has a touch target, and a Mac's trackpad feels it. A divider run into its stop is a slider run into its end. It has no texture, because resizing a pane is not choosing a value. |

Three of those decisions are the most likely to be questioned:

- **A drag across values is a detent, and a press is a press.** A `Rating`'s
  marks tick under a drag, like every other drag across values, because a `Tap`
  each felt like a click per star. The press that sets a score still taps.
  `Reduced` drops both, so no level splits them. `SwipeActions` ticks as each
  action arrives at its full size, which is something on screen. `actionWidth`
  is only arithmetic.
- **A tap onto a detent has not crossed one.** Pressing a stepped slider sets a
  value without travelling, so the tick is gated on the drag. The step index is
  still recorded, or the first pixel of a drag would tick for the step the thumb
  is already on.
- **A drop is softer than the reorders it follows.** `ReorderableItem` reports
  each position change with a `Snap` and the drop with a soft `GestureEnd`. The
  news already happened, once per gap the row crossed.
