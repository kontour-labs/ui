# `SplitButton`

<!--sample:SplitButtonBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

SplitButton(
    onClick = { save() },
    expanded = open,
    onExpandedChange = { open = it },
    menuContentDescription = "Other save options",
    menu = {
        item("Save and close", onClick = { saveAndClose() })
        item("Save a copy", onClick = { saveCopy() })
    },
) {
    +"Save"
}
```

<!--sample:SplitButtonBasics-->
```svelte
<script lang="ts">
	import { MenuItem, SplitButton } from '@kontour-labs/ui';
</script>

<SplitButton onclick={save} menuLabel="Other save options">
	Save
	{#snippet menu()}
		<MenuItem label="Save and close" onclick={saveAndClose} />
		<MenuItem label="Save a copy" onclick={saveCopy} />
	{/snippet}
</SplitButton>
```

The left half runs the **default** action immediately, and the right half opens the
rest in a menu. So the common case costs one tap and never shows a list, unlike a
`Button` that opens a menu.

The two halves sit flush with a hairline between them, and only the outside corners
round, as in a [`ButtonGroup`](button-group.md): they are separate targets that read
as one control. As in a `ButtonGroup`, the pair owns the touch target between them. If
each half reserved its own, the reserved room would land in the seam and turn a 1dp
join into a 9dp gap.

<!--svelte-->
In Svelte an item closes the menu by itself when it is pressed. Bind `expanded`
where something else opens or closes it. `href` makes the main half a link.
<!--/svelte-->

**Use a plain `Button` and a `DropdownMenu`** when there is no default. A split button
whose main half also opens the menu is only a wide chevron. Use a
[`ButtonGroup`](button-group.md) when the alternatives are equal, such as three ways
of doing a thing with none of them the usual one. A split button says that one of them
is.

The menu's half must be given a name of its own. The chevron has no text, and a screen
reader that says "Save, Save" for the two halves has described neither.

---

## Accessibility

<!--compose-->
The two halves are two separate buttons inside one `isTraversalGroup`, so they are
reached in order and announced separately. The main half takes its name from its
content, or from `contentDescription` where you pass one. The menu half takes
`menuContentDescription`, and it needs one because it is an icon.
<!--/compose-->

<!--svelte-->
In Svelte the two halves are two separate buttons in one `role="group"`, so they are
reached in order and announced separately. The main half takes its name from its
content, or from an `aria-label` where you give one. The menu half takes `menuLabel`,
and it needs one because it is an icon.
<!--/svelte-->

The group reserves the theme's `minTouchTarget` in height, so the menu half is a
full-size target however narrow it looks.

An action that is only in the menu can't be reached by anyone who does not open menus.
Keep the main action in the main half.

At high contrast each half follows the `Button` variant it is given. A `Primary` pair
takes the enhanced scheme's colours and nothing more. A `Tertiary` or ghost pair, or a
disabled one, gains an edge round each half. The focus rings are drawn thicker.

Under reduced motion both halves keep the tonal wash of a press and lose the shrink.
The chevron still turns when the menu opens, over a short tween with no overshoot, and
the menu fades in and does not grow out of the button.
