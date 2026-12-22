<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Colour, Length } from '../theme/css.ts';

	export interface IconProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** Any Tabler icon for Svelte, or any component that draws an `<svg>`. */
		icon: IconSource;
		/** The colour. The surrounding text's where it is left out. */
		tint?: Colour;
		/** The square it is drawn in. The control's own icon size, or the theme's `iconMedium`. */
		size?: Length;
		/**
		 * What it means, where it says something the words beside it don't. Left
		 * out, the icon is decoration and a screen reader passes over it.
		 */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import { isIconData } from '../icons/icon-data.ts';
	import { colourValue, lengthValue, styles } from '../theme/css.ts';
	import { isRedacted } from './redaction.ts';

	let { icon, tint, size, class: className, style, 'aria-label': label, ...rest }: IconProps = $props();

	const redacted = isRedacted();
	const Glyph = $derived(isIconData(icon) ? undefined : icon);
</script>

<!--
@component
A glyph.

```svelte
<script>
	import { IconTrain } from '@tabler/icons-svelte-runes';
</script>

<Icon icon={IconTrain} />
<Icon icon={IconTrain} tint="accent.solid" size={32} aria-label="Train" />
```
-->
<span
	role={label && !redacted() ? 'img' : undefined}
	aria-hidden={label && !redacted() ? undefined : 'true'}
	data-k-redacts={redacted() ? '' : undefined}
	{...rest}
	aria-label={label}
	class={['icon', className]}
	style={styles({ color: colourValue(tint), '--_icon-size': lengthValue(size) }, style)}
>
	{#if isIconData(icon)}
		<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
			{#each icon.paths as path (path.d)}
				<path d={path.d} fill={path.filled ? 'currentColor' : 'none'} stroke={path.filled ? 'none' : 'currentColor'} />
			{/each}
		</svg>
	{:else if Glyph}
		<Glyph />
	{/if}
</span>

<style>
	:where(.icon) {
		display: inline-flex;
		flex: none;
		align-items: center;
		justify-content: center;
		width: var(--_icon-size, var(--k-icon-size, var(--k-sizing-icon-medium)));
		height: var(--_icon-size, var(--k-icon-size, var(--k-sizing-icon-medium)));
		vertical-align: middle;
	}

	/* An icon of any proportions is fitted to the square, never stretched. */
	:where(.icon) > :global(svg) {
		display: block;
		width: 100%;
		height: 100%;
	}
</style>
