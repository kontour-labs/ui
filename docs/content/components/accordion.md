# `Accordion`

Shows and hides a section of content. The state is hoisted, so the caller decides
what is open. An app can, for example, open the section containing whatever the user
searched for.

<!--sample:AccordionBasics-->
```kotlin
Accordion(
    expanded = expanded,
    onExpandedChange = onExpandedChange,
    header = { +"Accessibility" },
) {
    Text("Step-free access at all platforms.")
}
```

<!--sample:AccordionBasics-->
```svelte
<script lang="ts">
	import { Accordion, Text } from '@kontour-labs/ui';

	let expanded = $state(false);
</script>

<Accordion label="Accessibility" bind:expanded>
	<Text>Step-free access at all platforms.</Text>
</Accordion>
```

---

## Accessibility

<!--compose-->
The header is `Role.Button` with a `stateDescription` of `expandedLabel` /
`collapsedLabel`, so a screen reader hears whether the section is open before
deciding whether to move into it. The chevron is decorative and cleared.

Collapsed content is **not composed**, so it is not in the accessibility tree at
all. So a collapsed accordion must never hold the only route to something, and the
header text has to say what is inside, not "Details".
<!--/compose-->

<!--svelte-->
In Svelte it is the browser's own `<details>` and `<summary>`, so the browser says
whether it is open, and it opens before the page's JavaScript has loaded. Finding
a word in the page finds it in a closed section too, and opens it.

Collapsed content is not read out. So a collapsed accordion must never hold the only
route to something, and `label` has to say what is inside, not "Details".
<!--/svelte-->

Use it for content, not for a form. The user cannot fill in a required field they
cannot see.

At high contrast the header takes the enhanced scheme's colours and a thicker
focus ring. It draws no border or divider of its own, so nothing else about it
changes.

Under reduced motion the body takes its room at once and fades in, and fades out
before the room closes, so what is below it is not pushed gradually. The chevron
turns without its overshoot. The header never shrinks on a press, at any setting.
