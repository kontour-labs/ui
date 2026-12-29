# Adding a component

**A component goes into both libraries, Compose and Svelte, or into neither.**
[`parity.md`](parity.md) has the rule and how to do it. This page is the Compose
half, and its words and naming rules are both libraries'.

Read this once before your first component. After that the checklist at the
bottom is enough.

---

## Where it goes

```
compose/ui/src/commonMain/kotlin/io/kontour/ui/
  components/
    action/       buttons, FABs, links
    selection/    checkboxes, switches, sliders, chips
    datetime/     pickers, the date pickers' calendars, fields
    calendar/     the event calendar: its views, its edits, its layout
    text/         text fields
    display/      cards, badges, avatars, progress, banners
    list/         list items, sections, swipe actions, reordering
    table/        tables
  nav/            bars, rails, drawers, tabs
  overlay/        dialogs, menus, tooltips, toasts
  sheet/          bottom and side sheets
```

One file per component, named after it. A component and its `Defaults` object
live together; a family that shares internals (all the chip variants, say) may
share a file.

---

## The shape of a component

```kotlin
/**
 * One sentence saying what it is.
 *
 * A paragraph on when to reach for this rather than its neighbours — that is
 * the part a reader actually needs, and the part they cannot get from the
 * signature.
 *
 * ```
 * Button(onClick = ::submit, variant = ButtonVariant.Primary) {
 *     +"Save"
 * }
 * ```
 *
 * @param enabled When false, the component is non-interactive and drawn in
 *   [ColourScheme.contentDisabled]. It stays in the accessibility tree.
 */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Medium,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowContentScope.() -> Unit,
)
```

Parameter order is Material's, because it is a good convention and everyone
already knows it:

1. required behaviour (`onClick`, `value`/`onValueChange`, `checked`)
2. `modifier` — **the first optional parameter, always**
3. `enabled` — **directly after `modifier`, always**
4. content (`label`, `supporting`, `leadingIcon`)
5. appearance (`variant`, `size`, `colours`, `shape`)
6. `windowInsets`, where the component sits at the window's edge
7. `interactionSource` — after every non-slot parameter
8. slots — trailing lambda last

Rules 2, 3 and 7 are checked by `compose/gradlew -p compose :ui:checkApiConventions`, which
`check` depends on. They were established in one sweep and would otherwise drift
apart again one component at a time, which is exactly how they got out of order
the first time.

It reads **every public declaration** — top-level or indented, one line or many,
functions and the properties of a primary constructor. That is worth stating
because it used to read only top-level multi-line functions, which is 153 of the
module's 391 declarations. The 130 indented ones it could not see are every
method on every builder scope, so the gate reported no problems for as long as
the drift stayed inside a shorthand.

Twenty-three rules, and each one is there because it caught something real:

| | |
|---|---|
| Banned parameter names | the table below |
| `modifier` first among the optionals, `enabled` straight after | |
| Everything between `modifier` and the trailing slots is defaulted | a required parameter further down means naming every default before it to reach it |
| `interactionSource` after every non-slot | a shorthand's trailing action counts as its slot |
| `on<X>Change` has an `<x>` or an `is<X>` beside it | a callback named for a change is half of a pair; a notification borrowing the shape promises state that is not there. A range held as `start` and `end` pairs with `onRangeChange` |
| `expanded` never pairs with `onDismissRequest` | an overlay the caller owns is `visible` |
| No English literal in a default | it belongs in `Theme.strings` |
| No English literal as a `contentDescription` or `stateDescription` in a body | the words a component announces on its own are the ones nobody can pass in |
| No `internal` type in a public default | a default you can read and cannot write |
| No private or internal helper in a public default | the same, one call further in — publish it on the Defaults object |
| Every `*Scope` carries `@LayoutScopeMarker` and `@Stable` | without the marker an inner block reaches the outer scope's members |
| No fully-qualified `androidx.*` or `io.kontour.*` in a signature | it is what the API reference prints |
| No `…Millis: Long` or `Int` | time is a `Duration` |
| A Boolean that switches a part is `show<Part>` | `legend = false` reads as passing the legend |
| No two KDoc blocks in a row | the first documents nothing, and a component's own page goes blank |
| A starting value is `initial<What>` | a bare `initial` says it is a starting value and not of what, and a bare `<what>` reads as though it could be passed again |
| `value` comes before `options` | what is picked, then what it is picked from: `RadioGroup` had them the other way round |
| A component's `contentPadding` is `PaddingValues` | a `Dp` can't differ from side to side, and `Card`'s could |
| A number in a function's default has a name | `max: Int = 9` is one an app can't read or build on. It goes on the Defaults object; 0, 1 and a number in `theme/` are let be |
| No `shows<Part>` | a second spelling of `show<Part>` |
| Every state holder, `remember*`, `*Defaults` and `*Colours` has a KDoc | 51 of them reached the reference as a bare name |
| A lambda parameter never takes its function's parameter's name | renaming `selected` to `value` left `value == value` behind, and every radio option drew selected |
| Tabler is imported only by `SystemIcons.kt` and `Kbd.kt` | a glyph named in a component is one the app cannot replace; it belongs in `Theme.icons` |

`enabled` sits directly after `modifier` with no exceptions. An earlier draft let
it follow an optional `onClick` instead — which reads better on the three
components where it applies, and misfired on the first component with two
callbacks. A rule with an exception is a rule nobody can apply without looking it
up.

### The words

One name per idea, across the whole library. A second name for the same thing is
how an API stops feeling like one library, and it is the thing a reader notices
first.

| Word | Means | Not |
|---|---|---|
| `label` | The short name of a control — a button, chip, tab, field, menu item, row | `text`, `headline`, `title` |
| `title` | The heading of a *region* — a dialog, a sheet, a section, a top bar | `label` |
| `message` | The prose under a title | `body`, `description` |
| `supporting` | Secondary text under a label | `supportingText`, `subtitle` |
| `placeholder` | What a field shows while empty | `hint` |
| `text` | A body of text in a text-rendering primitive — `Text`, `Tooltip` | anything with a shorter name |
| `leading` / `trailing` | A composable slot at one end | |
| `leadingIcon` / `trailingIcon` | An `ImageVector` at one end — the same slot, without the ceremony | |
| `content` | The component's own content, in its trailing slot | `body`, `children` |
| `action` / `actions` | A slot holding *other controls* — see below | |
| `onDismissRequest` | *You* own `visible`; the component is asking to be hidden | `onDismiss` |
| `onDismiss` | The *host* owns visibility; it has already gone and is telling you | |
| `onClose` / `onDismissSupporting` | A close *control* was pressed. What it closes is something else — `SheetHeader`'s button closes the sheet, not the header — and `null` means "no button", not "not dismissible" | |
| `enabled` | This component's own state | `isEnabled` |
| `windowInsets` | What this component keeps its content clear of | `contentWindowInsets` |
| `containerColour` / `contentColour` | A surface's fill, and what is drawn on it | `colour` on a surface, `background`, `backgroundColour` |
| `colour` | The one ink of a mark — `Text`, a divider, a spinner | |
| `show<Part>` | A switch that draws a part or leaves it out | the bare part, `has<Part>` |
| `initial<X>` | A remembered state's starting value | `initially<X>`, a bare `initial` |
| `on<Item>Click` | A press on one of several items — a page dot, a day | `on<Item>Select`, `onDateClick` |
| `contentDescription` | What a screen reader says for something drawn | `description` |
| `value` / `onValueChange` | What a control holds, one thing or a set of them | `values` / `onValuesChange` |
| `selectedIndex` / `value` | Which one is picked, by position or by value | `selected` for either |
| `Tone` | What a status surface is saying — `Banner`, `Tag`, a toast | a tone enum per component |

A predicate is named for what it decides, never `isEnabled` — `DatePicker` takes
`isDateSelectable`, because `enabled` already means "is the whole picker usable".

The banned column is enforced by `checkApiConventions` too.

### Shapes that recur

**A state holder** is a `@Stable` class with an `internal` constructor, made by
`rememberXState(initialX = …)`. What it exposes is read-only — `private set` on
anything a caller could otherwise assign behind the component's back — and it
changes through verbs: `expand()`, `snapTo()`, `animateTo()`. Where a move can
be instant or animated, both exist and the animated one says so:
`CarouselState.scrollToPage` and `animateScrollToPage`, as `LazyListState` has.
A state the caller must hold is the first parameter (`BottomSheet(state)`); one
they may hold defaults to its `rememberXState()`.

**`Variant` or `Style`.** A `Variant` is another treatment of the same thing —
`ButtonVariant`, `CardVariant`, `TextFieldVariant` change colour, weight and
edge. A `Style` is another arrangement — `TopBarStyle`, `CarouselStyle`,
`TimelineListStyle` change what goes where. If switching it moves things, it is
a style.

**Time is a `Duration`**, for a parameter and for a Defaults member alike:
`debounce = 250.milliseconds`, `ToastDefaults.DisplayDuration`.

**Colours come in a class** once a component has more than two of them —
`SliderColours`, `RatingColours`, `DialColours` — made by
`XDefaults.colours(…)` with every field defaulted from the theme. Where a
component has variants, the factory takes the variant first and any field to
replace, `Color.Unspecified` meaning the variant's own.

### Which row scope a slot gets

Two row-shaped slot types, and the line between them is not about the layout:

- **`RowContentScope`** when the slot **is the control's own label** — `Button`,
  `Chip`, `Tag`, `ButtonGroupScope.action`, `Tab`, `NavExpandingSlot`, and a
  select's `optionContent` and `valueContent`, which are an option's label drawn.
  The caller writes `+"Save"` and `+icon`, and the component decides the style
  and the icon size.
- **plain `RowScope`** when the slot holds **other controls** — `TopBar.actions`,
  `TabBar.actions`, `SheetHeader.actions`, `BottomSheet.actions`,
  `SectionHeader.action`, `ListSection.action`, `Toolbar.content`. There is no
  one text style to provide, because what goes in is buttons.

Seventeen slots on the first side, six of them the selects' option slots, nine
on the second, and no exceptions. `Toolbar`
looks like the odd one out — it is the only *container* whose whole content is a
raw `RowScope` — but it holds icon buttons and dividers exactly as
`TopBar.actions` does, and giving it the `+` vocabulary would put it out of step
with the slot it most resembles.

### If it gets a shorthand

Some components also carry a scope of small builder functions — see
[Text and icons](https://docs.kontour.io/ui/compose/text-and-icons). Three rules, and they are what stops a shorthand turning
into a second, worse copy of the component:

1. **The scope extends the receiver the content lambda already had.** `MenuScope`
   is a `ColumnScope`, so every existing body still compiles and the component is
   always in reach. A shorthand that shadowed the component would be a wall
   rather than a convenience.
2. **No `modifier` parameter, and the action lambda goes last.** A row that needs
   a modifier has outgrown the shorthand. The trailing lambda is the one place a
   builder is ordered differently from a component, and it is deliberate: a
   builder is read as a list of things, not as a call.
3. **It has to delete a mistake, not just characters.** `item` closes the menu;
   `ListGroup` counts the rows; `group` carries the indent. A shorthand that only
   saves typing is a second API to keep in sync for no return.

**Defaults live in a `<Component>Defaults` object**, never inline in the
signature, so a caller can reference and override one value:

```kotlin
object ButtonDefaults {
    @Composable
    fun colours(variant: ButtonVariant): ButtonColours = …
}
```

---

## The rules

These are asserted by the shared contract suite
(`compose/ui-catalog/src/commonTest/…/contract/`) over every component in
`componentRegistry`. A component that skips one fails CI.

They are not hypothetical. The suite failed on its first run and found six real
bugs that had survived every screenshot review — see [Registering a
component](#registering-a-component) below.

**1. `modifier: Modifier = Modifier`, first optional parameter.** Applied to the
outermost layout node, before anything the component adds itself, so a caller's
`padding` sits outside the component's own.

**2. Accept an `interactionSource`, honour `enabled`.** Nullable, defaulting to
`null` — create one internally when not supplied, so callers who do not care do
not allocate. A disabled component takes no input, draws in disabled colours,
and stays in the accessibility tree marked disabled.

Note the second half of rule 2, which is the one that gets dropped. It is
tempting to write `if (enabled) Modifier.clickable(…) else Modifier` — the
callback cannot fire, so the component *looks* correct. But a node with no
`clickable` has no role and no disabled flag: a screen reader announces the
control as plain text, and the user has no way to tell it is unavailable rather
than broken. Keep the modifier and pass `enabled = false` to it; foundation does
the blocking and the reporting together.

**3. Correct semantics.** A `Role`, and a `stateDescription` wherever state is
not implied by the role. `contentDescription` is a *required* parameter on
anything icon-only. Withhold the *action* too, not just the flag — a disabled
control that still exposes `setProgress` or `onClick` to semantics can be
operated by assistive tech while looking inert.

**4. A visible label names the control.** Compose has no `labelledBy`: a label
drawn above a field is an unrelated node however close it is on screen. Set it
as the control's `contentDescription`, or place it inside a node that merges
into the control. `FieldScaffold` does this for every form control — the label
is drawn with `clearAndSetSemantics {}` and the control carries the name — so a
new field that goes through the scaffold gets it for free, and one that does not
must do it itself.

**5. `Modifier.minimumTouchTarget()` on anything interactive.** Before any
`size` modifier, so it wraps the visual size rather than being overridden by it.
Key it on *being a control*, not on being enabled, or the component changes
height when it greys out and the layout around it jumps.

**6. Tokens only.** No `Color(0xFF…)`, no `12.dp` radius, no `220` duration.
`Theme.colours`, `Theme.shapes`, `Theme.motion`. If the value you need does not
exist, add a token — do not inline it "just this once".

---

## Interaction

Use the shared mechanisms rather than rolling your own:

```kotlin
val interactions = interactionSource ?: remember { MutableInteractionSource() }

Box(
    Modifier
        .minimumTouchTarget()
        .focusRing(interactions, shape)      // before clip
        .clip(shape)
        .background(colours.container, shape)
        .clickable(
            interactionSource = interactions,
            indication = kontourIndication(shape),
            enabled = enabled,
            onClick = onClick,
        )
)
```

`kontourIndication` handles press, hover and drag, and already knows about
reduced motion and whether the pointer can hover. Pass `pressScale = 1f` for
anything large — a list row or a sheet should not flinch when touched; a button
should.

For haptics, ask for an *intent*, not a constant — through the helper for its
kind, which carries the rate limit and the guard a stream needs:

```kotlin
val tap = rememberTapFeedback()          // a press that changes something
val toggled = rememberToggleFeedback()   // on, or off
val ticker = rememberDetentTicker()      // a detent crossed: ticker.at(index)
val hold = rememberHoldFeedback()        // a press held to a threshold
```

Inside the library there are three more, for the continuous kinds: a drag
texture for a control without steps, an end-stop latch that knocks once per
wall entered, and the long-press report. The policy for which kind of gesture
gets which — and why a drag across a rating ticks rather than taps — is in
[`haptics-policy.md`](haptics-policy.md).

A one-shot that is none of those is `feedback.perform(intent)` on
`LocalFeedback.current`, and the build counts those calls.

None of the helpers plays for a hover — a pointer moving with no button or
finger down — because the theme tells them when the event in hand is one
(`HoverWatch`). Call them from a hover handler as from a drag, and pass
nothing: a Mac plays haptics on the trackpad under the finger moving the
pointer, and a chart that ticked for each place a resting pointer chose was
reported as a rumble. A `perform` of your own is not covered, so keep it to a
press, a drag or an outcome.

---

## Tests

Every component needs:

- **Registration in `componentRegistry`**, which covers the rules above. It
  lives in `:ui-catalog`'s `commonTest`, not `:ui`'s, because the same list also
  drives the per-component renders and a test source set is not visible to a
  downstream module.
- **Behaviour tests** in `:ui`'s `commonTest`, for anything the contract suite
  cannot know: that a slider clamps, that a text field's output transformation
  masks correctly, that a sheet settles on the detent it was sent to.
- **A catalog entry** covering every state — default, hovered, pressed, focused,
  disabled, loading, error, long content, empty content.

Run them with:

```sh
compose/gradlew -p compose :ui:jvmTest :ui-catalog:jvmTest -Pkontour.tests.full=true
```

Without `-Pkontour.tests.full=true` the catalog leaves out its 26 slowest
classes, which is the quick run for while you work; before a pull request, run
it with. What each gate asks, and what each has caught, is in
[`testing.md`](testing.md).

### Registering a component

One entry in `componentRegistry`, and all six rules apply to it:

```kotlin
add(
    ComponentSpec("Chip", Role.Button) { modifier, enabled, onClick ->
        Chip(onClick = onClick, modifier = modifier, enabled = enabled) { +"Bus" }
    }
)
```

The defaults assume the common case: the tagged node is the control, a tap
operates it, and it owns its own touch target. Five parameters relax that where
a component genuinely differs:

| | |
|---|---|
| `expectsMinimumTarget = false` | The component sits *inside* something that owns the target — a control in a `SelectionRow`, a sheet's handle — or sizes itself from content, like a text field |
| `activatedByClick = false` | A tap does not operate it: a slider is dragged, a field is typed into. Skips the callback half of rule 2, keeps the rest |
| `control = ControlLocator.Clickable` | The tagged node is a container and the control is inside it. An `Accordion` is a header plus a panel, and merging the panel into the header would swallow the whole disclosed body into its announcement. `ClickableLabelled("Route")` picks one of several, a group's first button or a calendar's day, to stand for the rest; `SelectedOption` the chosen one of a set; `Described("Hue")` a control that is dragged rather than pressed |
| `reportsDisabled = false` | There is no control of its own to say it is disabled: it has no `enabled` (a toast, a breadcrumb trail), or its `enabled` switches off a gesture over the caller's content (a pull, a swipe, a carry). Skips rule 2, keeps the rest |
| `accessibleName = "Origin"` | Rendered here with a visible label, so rule 4 applies |

`underContract = false` is for a specimen that is only drawn — a key cap, a
progress bar, a callout — and not for a control that is awkward to check. Up to
November 2026 the registry used it for both, and 73 of its specimens were out,
among them a rating, a table, the date pickers, the menus and a toast.

Reach for these only when the component really is that shape. Every one of them
narrows what is checked, and the six bugs the suite found on its first run were
all in components that looked fine:

- `ListItem` and `SettingRow` (since merged into `SelectionRow`) dropped their
  `clickable` entirely when disabled,
  so a disabled row announced as plain text with no role and no disabled state.
- `IconToggleButton` put its toggle semantics on a `Box` wrapping an
  `IconButton`, producing a node tree that read as a switch containing a button
  — and announced `Role.Switch` for what is a tick, not a setting.
- A disabled `Slider` still exposed `setProgress`, so assistive tech could move
  a control that looked inert.
- No text field or select carried its label as an accessible name.

None of these are visible in a screenshot. That is the argument for a registry
over per-component tests: nobody writes a test for the component they think is
fine.

Screenshot goldens are generated from the catalog entry, so adding the entry is
what gets you visual regression coverage. Review the generated PNG before
committing it — a golden nobody looked at pins whatever bug was present when it
was recorded.

---

## Documentation

- **KDoc on every public declaration**, with a usage snippet on the component
  itself. Say when to use it rather than restating the signature.
- **A page in [`kontour-labs/docs`](https://github.com/kontour-labs/docs)**, with an example that its build
  compiles. [`WRITING.md`](https://github.com/kontour-labs/docs/blob/main/WRITING.md) there says how one is written.
- If the component introduces a concept — a new state holder, a new overlay
  layer — it gets a section explaining the concept, not just the API.
- **The API dump.** `compose/gradlew -p compose :ui:updateKotlinAbi` (and `:ui-nav3`, `:haptics`)
  rewrites the dump under the module's `api/` directory, and CI's
  `checkKotlinAbi` fails on any difference from it. Adding to the API is a new
  line in the dump; changing or removing something is a break, and gets a
  line under **Breaking** in the
  [changelog](../content/changelog.md)'s Unreleased section, and
  the code before and after in [`migrating.md`](../content/migrating.md)'s
  section for the next release. A change that compiles but looks or behaves
  differently gets one under **Changed**, and an addition one under
  **Added**.

---

## Checklist

```
[ ] in both libraries, or an exception parity.md allows
[ ] modifier: Modifier = Modifier, first optional parameter
[ ] interactionSource accepted; enabled honoured
[ ] semantics: Role, stateDescription, contentDescription where icon-only
[ ] Modifier.minimumTouchTarget() on the interactive area
[ ] tokens only — no literal colours, radii or durations
[ ] kontourIndication for press/hover; focusRing before clip
[ ] defaults in a <Component>Defaults object, none of them calling private code
[ ] registered in the contract suite
[ ] behaviour tests for what the contract suite cannot know
[ ] catalog entry covering every state
[ ] screenshot golden reviewed, not just accepted
[ ] a RenderState, where the resting picture is not the telling one
[ ] KDoc with a usage snippet and a "when to use this" paragraph
[ ] a line in docs/content/changelog.md
[ ] a page in kontour-labs/docs, with a compiled example
[ ] updateKotlinAbi run, and the dump diff read
[ ] checked at 200% font scale and in RTL
```
