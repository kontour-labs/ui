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

**Components take icons from the caller.** A button's leading icon, a menu
item's icon, an empty state's illustration — all given to it, so the choice of
icon library stays an application decision. The exception is the theme's `icons`: the
handful of glyphs a component draws on its own behalf, because they are structure
rather than content. A submenu with no chevron gives no sign it opens anything.
They are Tabler's unless the app says otherwise, and every one of them is the
app's to replace:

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

A component that draws one also takes it itself, for the one place that
wants something else.

<!--compose-->
`Select(chevron = …)`, `ToastHost(dismissIcon = …)`,
`Table(sortAscendingIcon = …)`.
<!--/compose-->

<!--svelte-->
In Svelte, `<Select chevron={…}>` and `<ToastHost dismissIcon={…}>`.
<!--/svelte-->

`Icon` corrects for a non-square viewport, so an icon set whose glyphs are not
drawn on a uniform grid still renders undistorted — see
[the foundation page](foundation.md#icons) for why the library's own set is
Tabler.

<!--compose-->
`IconMetricsDiagnostic` asserts that Tabler's glyphs are uniform.

`contentDescription` is nullable and the default in the `+` vocabulary is
decorative: `+icon` inside a slot draws an icon with no name, because the slot
around it is already labelled. Use `icon(image, contentDescription)` when the
glyph is the only label there is.
<!--/compose-->

<!--svelte-->
In Svelte an icon in a control takes that control's own icon size, and one among the
words of a [`Text`](text.md) is the size of the words. `size` is for anything else.
<!--/svelte-->

---

## Accessibility

<!--compose-->
`contentDescription` is **required rather than nullable-by-default**, and the
choice between a string and `null` is the whole of what this component asks.

Pass `null` when the icon sits beside a label that already says the same thing —
otherwise a screen reader announces it twice. Pass a description when the icon
carries the meaning on its own, which for an icon-only button means the
description is the button's name.
<!--/compose-->

<!--svelte-->
In Svelte an icon is decoration unless it has an `aria-label`, and a screen reader
passes over it. Leave the label out beside words that already say the same thing, or
it is announced twice. Give one when the icon carries the meaning on its own. An
icon-only button is an [`IconButton`](icon-button.md), and the label goes on
that.
<!--/svelte-->

`tint` defaults to the content colour round it, so an icon inside a `Surface` is legible
against whatever that surface painted without anyone choosing a colour. Overriding
it with a literal is how an icon ends up invisible in the high-contrast scheme.

Nothing about an icon moves, so reduced motion changes nothing about it.
