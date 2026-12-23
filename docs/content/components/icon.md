# `Icon`

A glyph, tinted to the surrounding content colour and sized from the theme.

<!--compose-->
It takes an `ImageVector` or a `Painter`.
<!--/compose-->

<!--svelte-->
In Svelte it takes any component that draws an `<svg>`, such as one of Tabler's from
`@tabler/icons-svelte-runes`.
<!--/svelte-->

<!--sample:IconBasics-->
```kotlin
// A decorative icon beside a label that already says the same thing takes
// `null`, so a screen reader announces the label once rather than twice.
Icon(Tabler.Outline.Star, contentDescription = null)

// One that carries the meaning on its own describes itself.
Icon(Tabler.Outline.Star, contentDescription = "Favourite", size = Theme.sizing.iconLarge)
```

<!--sample:IconBasics-->
```svelte
<script lang="ts">
	import { Icon } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- Beside a label that already says the same thing, so a screen reader passes over it. -->
<Icon icon={IconStar} />

<!-- One that carries the meaning on its own describes itself. -->
<Icon icon={IconStar} aria-label="Favourite" size="var(--k-sizing-icon-large)" />
```

**Components take icons from the caller.** You give a component its icons, such as a
button's leading icon, a menu item's icon or an empty state's illustration, so the
choice of icon library is the app's. The exception is the theme's `icons`: the few
glyphs a component draws for itself, because they are structure and not content. A
submenu with no chevron gives no sign it opens anything. They are Tabler's unless the
app says otherwise, and the app can replace every one of them:

```kotlin
KontourTheme(
    icons = SystemIcons(
        close = FontAwesome.Solid.Times,
        chevronDown = FontAwesome.Solid.ChevronDown,
    ),
) { App() }
```

<!--sample:IconsOfYourOwn-->
```svelte
<script lang="ts">
	import type { Snippet } from 'svelte';
	import { KontourTheme } from '@kontour-labs/ui';
	import { IconCaretDown, IconSquareX } from '@tabler/icons-svelte-runes';

	let { children }: { children: Snippet } = $props();
</script>

<KontourTheme icons={{ close: IconSquareX, chevronDown: IconCaretDown }}>
	{@render children()}
</KontourTheme>
```

A component that draws one also takes it as a parameter, for the one place that wants
something else.

<!--compose-->
`Select(chevron = …)`, `ToastHost(dismissIcon = …)`,
`Table(sortAscendingIcon = …)`.
<!--/compose-->

<!--svelte-->
In Svelte, `<Select chevron={…}>` and `<ToastHost dismissIcon={…}>`.
<!--/svelte-->

`Icon` corrects for a non-square viewport, so an icon set whose glyphs are not drawn
on a uniform grid is still undistorted. [The foundation page](foundation.md#icons)
says why the library's own set is Tabler.

<!--compose-->
`IconMetricsDiagnostic` asserts that Tabler's glyphs are uniform.

`contentDescription` is nullable. In the `+` vocabulary an icon is decorative by
default: `+icon` inside a slot draws an icon with no name, because the slot around it
is already labelled. Use `icon(image, contentDescription)` when the glyph is the only
label there is.
<!--/compose-->

<!--svelte-->
In Svelte an icon in a control takes that control's own icon size, and one among the
words of a [`Text`](text.md) is the size of the words. `size` is for anything else.
<!--/svelte-->

---

## Accessibility

<!--compose-->
`contentDescription` is **required, though it can be `null`**, so you choose between a
string and `null` every time.

Pass `null` when the icon sits beside a label that already says the same thing, or a
screen reader announces it twice. Pass a description when the icon carries the meaning
on its own. For an icon-only button, the description is the button's name.
<!--/compose-->

<!--svelte-->
In Svelte an icon is decoration unless it has an `aria-label`, and a screen reader
passes over it. Leave the label out beside words that already say the same thing, or
it is announced twice. Give one when the icon carries the meaning on its own. An
icon-only button is an [`IconButton`](icon-button.md), and the label goes on that.
<!--/svelte-->

`tint` defaults to the content colour round it, so an icon inside a `Surface` is
legible against whatever that surface painted. If you override it with a literal
colour, the icon can end up invisible in the high-contrast scheme.

Nothing about an icon moves, so reduced motion changes nothing about it.
