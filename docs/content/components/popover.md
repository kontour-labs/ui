# `Popover`

Arbitrary content attached to a control. It points at the thing it is about and
leaves the rest of the screen alone.

<!--sample:PopoverBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

// The anchor is whatever the popover is declared beside, so both live in
// one `Box` — the popover positions itself against its sibling.
Box {
    IconButton(
        icon = Tabler.Outline.InfoCircle,
        contentDescription = "About this route",
        onClick = { open = !open },
    )
    Popover(visible = open, onDismissRequest = { open = false }, title = { +"Route 950" }) {
        Text(
            "Runs every 15 minutes until 11pm, then every 30 minutes overnight.",
            style = Theme.typography.bodySmall,
            colour = Theme.colours.contentMuted,
        )
    }
}
```

<!--sample:PopoverBasics-->
```svelte
<script lang="ts">
	import { IconButton, Popover, Text } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- It points at the element it is written in, so both live in one `<span>`. -->
<span>
	<IconButton icon={IconInfoCircle} aria-label="About this route" aria-expanded={open} onclick={() => (open = !open)} />
	<Popover bind:visible={open} title="Route 950">
		<Text textStyle="bodySmall" colour="contentMuted">
			Runs every 15 minutes until 11pm, then every 30 minutes overnight.
		</Text>
	</Popover>
</span>
```

**`title` is a heading at the top of the panel**, in the small title style and
announced as one. The content under it is any column.

**A popover is not a small dialog.** If the content is a decision that must be made
before anything else can happen, use a [`Dialog`](dialog.md). If it is a list of
actions, use a [`DropdownMenu`](dropdown-menu.md), which handles keyboard traversal and
the roles a menu owes a screen reader.

**`side` is honoured where the popover fits, and `alignment` is a preference.** The
popover opens on the side you asked for when all of it fits there. When it does not, and
all of it fits on the other side, it opens there instead. When it fits whole on neither,
it opens on your side and scrolls whatever does not fit, unless your side has no usable
room at all. `alignment` gives way: a popover aligned to the start of a button in the
far corner slides until it is on screen. [Anchoring](../overlays.md#anchoring) describes
both for every anchored overlay.

Fitting whole comes before `side`, because a part scrolled out of sight is easily
missed. For example, a trigger 130dp from the bottom edge of a phone leaves about 90dp
under it. A two-line popover is about 88dp before its margin, gap and arrow, so it opens
upward.

`showArrow` draws the tie back to the anchor. Turn it off when the popover is wide
enough that the arrow points at nothing in particular.

---

## Accessibility

Escape closes it.

<!--compose-->
Escape is handled with `onPreviewKeyEvent`, so it fires before the content sees the key.

A popover is not announced when it opens. It is content attached to a control, not an
alert, and the reader reaches it through traversal like anything else in the overlay
stack.
<!--/compose-->

<!--svelte-->
In Svelte a popover is a `role="dialog"` named by its `title`, and one without a title
needs an `aria-label`. It takes the focus as it opens, keeps Tab inside it, and gives
the focus back to what opened it.
<!--/svelte-->

For something urgent enough to interrupt, use a [`Toast`](toast.md), which has a live
region, or a [`Dialog`](dialog.md).

The scrim is transparent by default. It blocks input without dimming, and still carries
the labelled dismiss action, so someone who cannot tap away has an equivalent.

At [high contrast](../accessibility.md#what-high-actually-changes) a popover with an
arrow gains the border it otherwise leaves off, and the arrow is outlined with it. Every
border is `outlineSubtle`, which at this tier is the near-ink `outline`, and is drawn
thicker.

Under [reduced motion](../tokens.md#motion) it fades in where it will rest instead of
growing out of its anchor, on a short tween and not a spring.
