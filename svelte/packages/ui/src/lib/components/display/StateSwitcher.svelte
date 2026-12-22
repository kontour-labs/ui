<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	type Edge = 'Start' | 'Center' | 'End';

	export interface StateSwitcherProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Which state it is in. Another value is another state, and the content changes over. */
		target: T;
		/** Where the two states are held together while they change over and one is taller or wider. */
		contentAlignment?: `${'top' | 'bottom'}${Edge}` | `center${Edge}` | 'center';
		/** What each state shows. */
		children: Snippet<[T]>;
	}
</script>

<script lang="ts" generics="T">
	import { ease, springTransition } from '../../theme/motion.ts';
	import { useMotion } from '../../theme/theme-motion.ts';

	let { target, contentAlignment = 'topCenter', children, class: className, ...rest }: StateSwitcherProps<T> = $props();

	const motion = useMotion();
	const places = { Start: 'start', Center: 'center', End: 'end' };
	const [, block = 'center', inline = 'Center'] = $derived(/^(top|bottom|center)(Start|Center|End)?$/.exec(contentAlignment) ?? []);

	let root: HTMLElement;
	let size: [width: number, height: number];
	let growing: Animation | undefined;

	/** The one that goes is out of the way at once, at the size it had, so that the room is the new one's. */
	$effect.pre(() => {
		void target;
		if (!root) return;
		size = [root.offsetWidth, root.offsetHeight];
		for (const it of root.children as HTMLCollectionOf<HTMLElement>) {
			it.style.width = `${it.offsetWidth}px`;
			it.dataset.leaving = '';
		}
	});

	$effect(() => {
		void target;
		const from = size;
		if (!from || motion.reduceMotion) return;
		growing?.cancel();
		const [width, height] = [root.offsetWidth, root.offsetHeight];
		if (width === from[0] && height === from[1]) return;
		const spring = motion.spring('default');
		if (!('stiffness' in spring)) return;
		const [, duration, easing] = /^(\d+)ms (.*)$/.exec(springTransition(spring))!;
		growing = root.animate(
			[
				{ width: `${from[0]}px`, height: `${from[1]}px` },
				{ width: `${width}px`, height: `${height}px` },
			],
			{ duration: Number(duration), easing },
		);
	});

	/** Fades, and with it grows a little into place or shrinks a little away. Only fades under reduced motion. */
	const through = (_: Element, leaving: boolean) => {
		const { duration, easing } = motion.tween(leaving ? 'fast' : 'default');
		const still = motion.reduceMotion;
		return {
			duration,
			easing: (at: number) => ease(easing, at),
			css: (shown: number) => `opacity: ${Math.min(1, Math.max(0, shown))};${still ? '' : ` scale: ${0.94 + 0.06 * shown};`}`,
		};
	};
</script>

<!--
@component
Changes a region over between its states, loading, empty, failed and full, with
the room it takes easing from one to the next.

```svelte
<StateSwitcher target={status}>
	{#snippet children(state)}
		{#if state === 'loading'}<LoadingState title="Loading" />
		{:else if state === 'empty'}<EmptyState title="No favourites yet" />
		{:else}<Favourites />{/if}
	{/snippet}
</StateSwitcher>
```

For a target that is an object, a new object is a new state. Give it a name or an id.
-->
<div
	{...rest}
	bind:this={root}
	class={['switcher', className]}
	style:--_block={block === 'top' ? 'start' : block === 'bottom' ? 'end' : 'center'}
	style:--_inline={places[inline as Edge]}
>
	{#key target}
		<div class="part" in:through={false} out:through={true}>{@render children(target)}</div>
	{/key}
</div>

<style>
	.switcher {
		position: relative;
		display: grid;
		align-items: var(--_block);
	}

	.part {
		grid-area: 1 / 1;
		min-width: 0;
	}

	.part:global([data-leaving]) {
		position: absolute;
		align-self: var(--_block);
		justify-self: var(--_inline);
	}
</style>
