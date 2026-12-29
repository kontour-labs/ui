<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';

	export interface BadgeProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** How many. A dot where it is left out, which says only that there is something new. */
		count?: number;
		/** The most it shows. More than this is "9+". */
		max?: number;
		/** Its ground. The theme's danger colour where it is left out. */
		containerColour?: Colour;
		/** The colour of what is written in it. */
		contentColour?: Colour;
		/** What a screen reader hears: "3 new" where it is left out. Say what of: "3 unread messages". */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import { bidiIsolated } from '../../locale/text.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles } from '../../theme/css.ts';

	const theme = useTheme();

	let {
		count,
		max = 9,
		containerColour,
		contentColour,
		'aria-label': label,
		class: className,
		style,
		...rest
	}: BadgeProps = $props();

	const over = $derived(count !== undefined && count > max);
	const shown = $derived(
		count === undefined
			? undefined
			: over
				? bidiIsolated(theme.strings.cappedCount(theme.formats.quantity(max)))
				: theme.formats.integer(count),
	);
	const said = $derived(
		label ??
			(count === undefined
				? theme.strings.new
				: over
					? theme.strings.moreThan(theme.formats.quantity(max))
					: theme.strings.newCount(theme.formats.quantity(count))),
	);
</script>

<!--
@component
How many are waiting, or a dot for something new. `BadgedBox` puts it on the
corner of something.

```svelte
<BadgedBox>
	{#snippet badge()}<Badge count={unread} aria-label="{unread} unread messages" />{/snippet}
	<Icon icon={IconBell} />
</BadgedBox>
```
-->
<span
	{...rest}
	class={['badge', shown !== undefined && 'k-type-label-small', className]}
	data-dot={shown === undefined ? '' : undefined}
	style={styles({ '--_container': colourValue(containerColour), '--_content': colourValue(contentColour) }, style)}
>
	{#if shown !== undefined}<span class="shown" aria-hidden="true">{shown}</span>{/if}
	<!-- Words rather than a label, so that they are read in a button or a row that is named by what is in it. -->
	<span class="said">{said}</span>
</span>

<style>
	.badge {
		--_container: var(--k-colour-danger-solid);
		--_content: var(--k-colour-danger-on-solid);
		--_edge: calc(var(--k-high-contrast) * 100%);
		position: relative;
		display: inline-flex;
		flex: none;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		min-width: 18px;
		min-height: 18px;
		padding-inline: calc(5px - var(--k-sizing-border-width));
		/* At high contrast it is cut out of what it sits on by a line of the page's own colour. */
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-background) var(--_edge), var(--_container));
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--_container);
		color: var(--_content);
		white-space: nowrap;
	}
	.badge[data-dot] {
		min-width: 8px;
		min-height: 8px;
		padding: 0;
		border-radius: var(--k-shape-pill);
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
