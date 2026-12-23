# Foundation

The primitives every other component is built from.

| | |
|---|---|
| [`Text`](text.md) | Takes its style and colour from the theme. Plain, or with emphasis, links and icons among the words |
| [`SelectableText`](selectable-text.md) | A region whose text the reader can select and copy. Compose only: on a page words can be selected already |
| [`Icon`](icon.md) | Tinted to the surrounding content colour, and sized from the theme |
| [`Surface`](surface.md) | Background, shape, border and shadow. It also sets the content colour of what is on it |
| [`HorizontalDivider` / `VerticalDivider`](divider.md) | Decorative rules |
| [`Scrim`](scrim.md) | Dims and blocks input behind a modal |
| [`SelectionIndicatorBox`](selection-indicator.md) | The pill behind a selected destination, which travels from one to the next |
| [`Modifier.clearFocusOnTap`](modifier-clear-focus-on-tap.md) | Puts the keyboard away when a press lands on nothing |

`Surface` sets the content colour, so `Text` and `Icon` usually need no colour of
their own: they take it from the surface they are on. That is why a component can be
dropped on a dark card without telling every child.

<!--compose-->
The content colour is `LocalContentColour`.
<!--/compose-->

<!--svelte-->
In Svelte it is CSS's own `color`, which everything inside inherits.
<!--/svelte-->

`DragHandle` is a primitive too, but it means one specific thing, so it is filed with
the sheets and explained under [the detent
model](sheets.md#draghandle-is-drawn-not-draggable).

---

## Icons

**Components take icons from the caller.** You give a component any icon that goes in
it, such as a button's leading icon, a menu item's icon or an empty state's
illustration. So the choice of icon library is the app's.

<!--compose-->
Each is an `ImageVector` or `Painter` parameter.
<!--/compose-->

<!--svelte-->
In Svelte each is an `IconSource`: any component that draws an `<svg>`, or a glyph's
paths.
<!--/svelte-->

The exception is the theme's `icons`, a `SystemIcons`: the few glyphs a component
draws for itself, because they are structure and not content. A submenu with no
chevron gives no sign it opens anything, and a menu item with no tick cannot show
which option is current. If the caller had to supply those, every component would look
broken until somebody did.

They are Tabler's by default and the app's to change.

<!--compose-->
`KontourTheme(icons = SystemIcons(close = …))` replaces the glyphs it is given and
keeps Tabler's for the rest. `ProvideTokens(icons = Theme.icons.copy(…))` does the
same for part of an app, and a component that draws one takes it as a parameter too.
Before 0.5.0 `SystemIcons` was an object, and its glyphs could not be replaced.

It is not a data class, on purpose. A constructor argument is an override, `null`
unless given, and each glyph falls back to Tabler only when it is read. So a glyph no
component of the app draws is never reached, and R8 and the JS, Wasm and Native
compilers strip it. A data class would hold all of them in its default instance.
<!--/compose-->

<!--svelte-->
In Svelte `<KontourTheme icons={{ close: IconSquareX }}>` replaces the glyphs it is
given and keeps the rest, for the app or, on a nested theme, for part of it. A
component that draws one takes it as a prop too. `useTheme().icons` has the ones in
force, for a component of your own.
<!--/svelte-->

A few marks are drawn by the component and not taken from `icons`, because they move:
a checkbox's tick draws itself in, a switch's tick turns into its dash, and a password
field's slash crosses its eye.

### Why Tabler

The library and its catalog use **Tabler**.

<!--compose-->
It comes as Kontour Labs builds it, `io.kontour:tabler-icons-outline` and
`-filled`: every icon of the release, generated from Tabler's own.
<!--/compose-->

<!--svelte-->
In Svelte it is Tabler's own package, `@tabler/icons-svelte-runes`. It is the app's
to install, or not: the glyphs the library draws itself come with the library.
<!--/svelte-->

Tabler draws every glyph on a uniform 24×24 grid. FontAwesome uses a 512-tall grid of
varying width but declares every glyph as square, so its icons distort and take up
visibly different widths within the same slot.

<!--compose-->
`IconMetricsDiagnostic` asserts that Tabler's glyphs are uniform, so a future version
cannot change that unnoticed.
<!--/compose-->

`Icon` still corrects for a non-square viewport, so an icon set that has one is drawn
undistorted. With Tabler the correction does nothing.

---

## Mechanisms

These are not components, but everything above depends on them.

<!--compose-->
Each has its own page:

| | |
|---|---|
| `Modifier.minimumTouchTarget` | [Touch targets](../accessibility.md#touch-targets) |
| `Modifier.focusRing` | [Focus](../accessibility.md#focus) |
| `Modifier.pointerCursor` | [The mouse cursor](../accessibility.md#the-mouse-cursor) |
| `LocalInputModality` | [Input modality](../accessibility.md#input-modality) |
| `kontourIndication` | [Interaction](../../building/contributing.md#interaction) |
| `Feedback` / `FeedbackIntent` | [Interaction](../../building/contributing.md#interaction) |
| `SelectionIndicatorBox` | [How selection is shown](nav-scope.md#how-selection-is-shown) |
| `OverlayHost` | [Overlays](../overlays.md) |
<!--/compose-->

<!--svelte-->
In Svelte most of it is the browser's or the stylesheet's: `:focus-visible`,
`cursor`, and room for a finger round every control. What is left to use yourself:

| | |
|---|---|
| `pressable()` | [`Modifier.pressable`](modifier-pressable.md) |
| `useFeedback()` | [Theming](../theming.md) |
| `SelectionIndicatorBox` | [How selection is shown](nav-scope.md#how-selection-is-shown) |
| `OverlayHost` | [Overlays](../overlays.md) |
<!--/svelte-->
