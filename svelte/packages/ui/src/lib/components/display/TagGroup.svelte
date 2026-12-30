<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length, Shape } from '../../theme/css.ts';
	import type { TagFlow, TagJoin } from './tag-group.ts';

	export interface TagGroupProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** The parts: a `<TagGroupItem>` each. */
		children: Snippet;
		/** Turns off every part that can be pressed. */
		disabled?: boolean;
		/** How one tag meets the next: straight, on a slant, or to a point. */
		join?: TagJoin;
		/** Room between the parts, which then stand together as a group rather than as one tag. 2px is enough. */
		spacing?: Length;
		/** The corners of the whole. */
		shape?: Shape;
		/** Which way the arrows of a `flow` point. Nothing to the other joins. */
		flow?: TagFlow;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { cornerValue, lengthValue, radiusValue, styles } from '../../theme/css.ts';
	import { provideTagGroup } from './tag-group.ts';

	let {
		children,
		disabled = false,
		join = 'straight',
		spacing = 0,
		shape = 'control',
		flow = 'forward',
		role,
		class: className,
		style,
		...rest
	}: TagGroupProps = $props();

	let last: string | undefined;
	provideTagGroup({
		get disabled() {
			return disabled;
		},
		get join() {
			return join;
		},
		get flow() {
			return flow;
		},
		follow(ground) {
			const before = last;
			last = ground;
			return before;
		},
	});

	const flush = $derived(spacing === 0 || /^0(?:[a-z]+)?$/.test(String(spacing)));

	/** Two parts of one colour have a line between them, whichever has changed or come and gone. */
	const seams: Attachment<HTMLElement> = (group) => {
		const look = () => {
			let before: string | null = null;
			for (const part of group.children) {
				const ground = part.getAttribute('data-ground');
				part.toggleAttribute('data-seam', ground !== null && ground === before);
				before = ground;
			}
		};
		look();
		const watching = new MutationObserver(look);
		watching.observe(group, { childList: true, subtree: true, attributeFilter: ['data-ground'] });
		return () => watching.disconnect();
	};
</script>

<!--
@component
Tags joined into one: a line and where it goes, a version and its state.

```svelte
<TagGroup join="diagonal">
	<TagGroupItem containerColour="#1b5e20">T1</TagGroupItem>
	<TagGroupItem>Fremantle</TagGroupItem>
</TagGroup>
```
-->
<span
	{...rest}
	role={role ?? (rest['aria-label'] ? 'group' : undefined)}
	class={['group', className]}
	style={styles(
		{
			'--_spacing': spacing === 0 ? '0px' : lengthValue(spacing),
			'--_bleed': flush ? '1px' : '0px',
			'--_inner': flush ? '0px' : '2px',
			'--_radius': shape === 0 ? '0px' : radiusValue(shape),
			'--_corner': cornerValue(shape),
		},
		style,
	)}
	{@attach seams}
>
	{@render children()}
</span>

<style>
	/*
	 * A grid, because that is how CSS shares out room that is short: each part has
	 * its own width or an even share of what there is, whichever is less, and the
	 * narrow ones give what they don't need to the wide ones.
	 */
	.group {
		/* What is round it may have its own, which is none of this one's. */
		--_radius: initial;
		--_corner: initial;
		--_spacing: initial;
		display: inline-grid;
		grid-auto-columns: minmax(0, max-content);
		grid-auto-flow: column;
		align-content: center;
		box-sizing: border-box;
		min-width: 0;
		max-width: 100%;
		vertical-align: middle;
	}
	/* The whole is one target and keeps its own room, or a finger's room would open the seams. */
	.group:has(> :global(:is(a, button))) {
		--k-target-room: 0;
		min-height: var(--k-sizing-min-touch-target);
	}
</style>
