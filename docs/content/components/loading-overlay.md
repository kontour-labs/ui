# `LoadingOverlay`

Blocks the whole screen while something must not be interrupted.

<!--sample:LoadingOverlayBasics-->
```kotlin
var planning by remember { mutableStateOf(false) }

Box(Modifier.fillMaxSize()) {
    Screen()
    LoadingOverlay(visible = planning, label = "Planning your trip")
}
```

<!--sample:LoadingOverlayBasics-->
```svelte
<script lang="ts">
	import { Button, LoadingOverlay } from '@kontour-labs/ui';

	let planning = $state(false);

	async function plan() {
		planning = true;
		await findTrip();
		planning = false;
	}
</script>

<Button onclick={plan}>Plan a trip</Button>

<LoadingOverlay visible={planning} label="Planning your trip" />
```

**Use it rarely.** For something that usually takes 200ms, blocking everything replaces
a brief wait with a flash of grey, which is worse. Prefer a [`Skeleton`](skeleton.md)
where the result will fill a known shape, an inline [`Spinner`](spinner.md) where one
region is loading, and a [`Button`](button.md)'s own `loading` state where the user
pressed a button.

`label` is required and is read aloud, because a blocked screen with no explanation
looks the same as a frozen one.

---

## Accessibility

While it is up, nothing behind it can be reached by any input, including a screen
reader's. Without a `label`, a screen reader user would find a screen that has stopped
responding.

A [`Skeleton`](skeleton.md) or an inline [`Spinner`](spinner.md) leaves the rest of the
page navigable while one part of it loads.

At high contrast the panel and its label take the enhanced scheme's colours. The panel
also takes an edge, as a [`Dialog`](dialog.md) does, because otherwise only its shadow
separates it from the dimmed page.

Under reduced motion the spinner keeps turning, because one that stopped would look
hung, but its arc stops breathing. The page behind still dims, as a short fade. The
panel appears in place at every setting.
