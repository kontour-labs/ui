# @kontour-labs/ui

Kontour UI for Svelte: a design system of real HTML elements, drawn on the server,
with its own gestures, springs and accessibility. No runtime UI dependency.

```sh
npm install @kontour-labs/ui @kontour-labs/ui-kit
```

```svelte
<script lang="ts">
	import '@kontour-labs/ui/fonts.css';
	import { Button, KontourTheme, OverlayHost } from '@kontour-labs/ui';
</script>

<KontourTheme>
	<OverlayHost>
		<Button onclick={() => plan()}>Plan a trip</Button>
	</OverlayHost>
</KontourTheme>
```

It needs Svelte 5.57.1 or newer. [Installing](https://docs.kontour.io/ui/installing)
has the root layout in full, and [docs.kontour.io/ui](https://docs.kontour.io/ui) has
every component running, with its properties.

The same design system is a Compose Multiplatform library, `io.kontour:ui`, with the
same components under the same names.

Apache License 2.0. The fonts in it, Outfit and JetBrains Mono, are under the SIL Open
Font License: see `licenses/`.
