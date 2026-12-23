# `Kbd`

A keyboard shortcut rendered as a key. A menu item's `shortcut` uses it, and you can
use it directly.

<!--sample:KbdBasics-->
```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
    // The icon rather than the "⌘" character. A character lands wherever
    // its font draws it inside the em — measurably a point high, for this
    // one — and an icon lands in the middle of the cap.
    Kbd { +KbdIcons.Command }
    Kbd { +"K" }
    Text("opens the command palette", style = Theme.typography.bodySmall)
}
```

<!--sample:KbdBasics-->
```svelte
<script lang="ts">
	import { Icon, Kbd, KbdIcons, Text } from '@kontour-labs/ui';
</script>

<!-- The icon rather than the "⌘" character, which lands wherever its font
	draws it. An icon lands in the middle of the cap. -->
<Kbd><Icon icon={KbdIcons.Command} /></Kbd>
<Kbd>K</Kbd>
<Text textStyle="bodySmall">opens the command palette</Text>
```

**The modifier keys are available as icons**, which sit in the middle of the cap. A
character lands wherever its font draws it inside the em. Measured against its own
20dp cap, ⌘ sits a point high and ⇧ half a point low, so two caps side by side
differ by a point and a half.

`KbdIcons` covers nine: ⌘, ⇧, ⏎, ⌫, ⇥, ⇪, ⇞, ⇟ and ␣. **⎋ and ⌦ stay characters**
because there is no drawn counterpart for either. **⌥ and ⌃ stay characters**
because the bundled mono subset carries them, so they already render in the
library's own type.

Pick one style and keep to it inside a single shortcut. A stroke icon is lighter
than the type beside it, so mixing the two in one row shows. The demo above flips
between them.

<!--compose-->
It has no role, no disabled state and no touch target, so it is in the registry as a
render-only specimen: see
[`building/testing.md`](../../building/testing.md#one-list-two-consumers).
<!--/compose-->

---

**Its corner is the theme's `mark`**, as a checkbox's is, so a square theme's key caps are square.

## Accessibility

<!--compose-->
`Kbd` clears its own semantics, so a screen reader does not spell out "command K" in
the middle of a sentence.

That means a shortcut shown with it is **not announced**. Where the shortcut is the
only way to reach something, say so in the surrounding prose. Where it is attached
to a menu item, use `item(shortcut = …)`, which the item says after its label.
<!--/compose-->

<!--svelte-->
In Svelte `Kbd` is hidden from a screen reader, so it does not spell out "command K"
in the middle of a sentence. That means a shortcut shown with it is **not
announced**. A `MenuItem`'s own `shortcut` is, as its description. Elsewhere put `aria-keyshortcuts="Meta+K"` on the control
the shortcut works. Where it is the only way to reach something, say so in the prose
around it.
<!--/svelte-->

At high contrast its border is the near-ink `outline`, drawn at the tier's thicker
`borderWidth`. Nothing else about it changes.

Nothing in it moves, so reduced motion changes nothing.
