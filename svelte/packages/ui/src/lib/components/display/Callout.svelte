<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Tone } from '../../theme/tone.ts';

	export interface CalloutProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What it says, under the title if it has one. */
		children: Snippet;
		/** What it means. */
		tone?: Tone;
		/** The mark before the words: the tone's own where it is left out, and none for `null`. */
		icon?: IconSource | null;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import Words from '../../foundation/Words.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { toneIcon } from '../../theme/tone.ts';
	import '../../theme/tone.css';

	const theme = useTheme();

	let { children, tone = 'accent', icon = toneIcon(theme.icons, tone), class: className, ...rest }: CalloutProps = $props();
</script>

<!--
@component
A note beside the words it is about. It is part of the page, and nothing
announces it: for something that has just happened there is `Banner`.

```svelte
<Callout tone="warning">Journey planning is unavailable while the timetable reloads.</Callout>
```
-->
<div {...rest} class={['callout', className]} data-k-tone={tone}>
	{#if icon}<Icon {icon} />{/if}
	<div class="words k-type-body-small"><Words>{@render children()}</Words></div>
</div>

<style>
	.callout {
		--k-icon-size: var(--k-sizing-icon-medium);
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		width: 100%;
		padding: calc(var(--k-spacing-sm) - var(--k-sizing-border-width));
		border: var(--k-sizing-border-width) solid var(--k-tone-border);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background-color: var(--k-tone-container);
		color: var(--k-tone-on-container);
		--k-ground: var(--k-tone-container);
	}
	.words {
		flex: 1;
		min-width: 0;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
</style>
