<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { PseudoLocale } from './pseudo.ts';

	export interface PseudoLocalisedProps {
		/** What is shown in the made-up language. */
		children: Snippet;
		/** Which made-up language: accented, right to left, or with tall letters. */
		mode: PseudoLocale;
	}
</script>

<script lang="ts">
	import { useTheme } from '../theme/context.svelte.ts';
	import KontourTheme from '../theme/KontourTheme.svelte';
	import { pseudoLocalisedFormats, pseudoLocalisedStrings } from './pseudo.ts';

	const theme = useTheme();

	let { children, mode }: PseudoLocalisedProps = $props();

	const strings = $derived(pseudoLocalisedStrings(theme.strings, mode));
	const formats = $derived(pseudoLocalisedFormats(theme.formats, mode));
</script>

<!--
@component
What is inside it in a language that doesn't exist, to find what a real one
would break before there is a translation: the library's words, the numbers and
dates, and the direction for `bidi`. An app's own words go through
`pseudoLocalise`.

```svelte
<PseudoLocalised mode="accented">
	<App />
</PseudoLocalised>
```
-->
<KontourTheme {strings} {formats}>
	<div dir={mode === 'bidi' ? 'rtl' : undefined}>{@render children()}</div>
</KontourTheme>

<style>
	/* It carries the direction and takes no part in the layout. */
	div {
		display: contents;
	}
</style>
