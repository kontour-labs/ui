# @kontour-labs/ui

Components, a theme and design tokens for Svelte. The components are HTML elements that render on the server.

```sh
npm install @kontour-labs/ui @kontour-labs/ui-kit
```

You need Svelte 5.57.1 or newer.

```svelte
<script lang="ts">
	import '@kontour-labs/ui/fonts.css';
	import { Button, KontourTheme, OverlayHost } from '@kontour-labs/ui';
</script>

<KontourTheme>
	<!-- Dialogs, sheets, menus and toasts are drawn here. -->
	<OverlayHost>
		<Button onclick={() => plan()}>Plan a trip</Button>
	</OverlayHost>
</KontourTheme>
```

In an app, the theme goes in the root layout. [Installing](https://docs.kontour.io/ui/installing?library=svelte)
has the whole file, and [the documentation](https://docs.kontour.io/ui/?library=svelte) has a live demo of every
component.

There's a Compose Multiplatform library with the same components,
[`io.kontour:ui`](https://github.com/kontour-labs/ui).

## Licence

Apache License 2.0. The package includes the Outfit and JetBrains Mono fonts, under the SIL Open Font License 1.1,
and icons from Tabler, under the MIT License. The texts are in `licenses`, and `NOTICE` lists them.
