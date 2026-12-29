<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { OverlayHostState as State } from './overlay-host-state.svelte.ts';

	export interface OverlayHostProps extends HTMLAttributes<HTMLDivElement> {
		/** The app, which every menu, dialog, sheet and toast is drawn over. */
		children: Snippet;
		/** The stack it draws. Give one only to reach it from outside the host. */
		state?: State;
		/** Whether a tap that nothing else wants lets go of the field being typed in, and puts a phone's keyboard away. */
		clearFocusOnTap?: boolean;
	}
</script>

<script lang="ts">
	import { tick, untrack } from 'svelte';
	import { clearFocusOnTap as clearing } from '../input/focus-release.ts';
	import { hearInput } from '../input/input-kind.ts';
	import { enclosingTheme } from '../theme/context.svelte.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import HostedEntry from './HostedEntry.svelte';
	import { blurs, scales } from './overlay-entry.ts';
	import { enclosingOverlayHost, innerHost, OverlayHostState, provideOverlayHost } from './overlay-host-state.svelte.ts';
	import { backdropFit, blurDeviation, blurShares } from './overlay-maths.ts';
	import { lockScroll } from './scroll-lock.ts';

	let { children, state: given, clearFocusOnTap = true, ...rest }: OverlayHostProps = $props();

	const host = untrack(() => given) ?? new OverlayHostState();
	const inner = innerHost(host);
	/** One inside another, in a showcase: the window isn't its to hold still. */
	const nested = enclosingOverlayHost() !== undefined;
	provideOverlayHost(host);

	const theme = useTheme();
	const choices = enclosingTheme()!.choices;
	const defaults = $derived({ ...componentDefaults, ...choices.tokens.componentDefaults });
	const soft = $derived(choices.backdropBlur ?? true);

	const dimmers = $derived(inner.rendered.filter((each) => each.dims));
	const shut = $derived(inner.rendered.some((each) => each.shuts && !each.going));

	$effect(hearInput);
	$effect(() => {
		if (shut && !nested) return lockScroll();
	});

	// Escape goes to the topmost, whole, once nothing that has the focus wants it.
	const escape = (event: KeyboardEvent) => {
		const { backTarget } = inner;
		if (event.key !== 'Escape' || event.defaultPrevented || event.isComposing || !backTarget) return;
		event.preventDefault();
		inner.dismiss(backTarget, 'back');
	};
	// And so does Android's back gesture, where the browser will say when it is made.
	$effect(() => {
		const target = inner.backTarget;
		if (!target?.backDismisses || !('CloseWatcher' in window)) return;
		const watcher = new (window.CloseWatcher as new () => EventTarget & { destroy(): void })();
		watcher.addEventListener('close', () => inner.dismiss(target, 'back'));
		return () => watcher.destroy();
	});

	// Softened by the scrims of what asks for it, which soften the overlays under them as well.
	const softeners = $derived(soft ? dimmers.filter((each) => blurs(each.backdrop) && !scales(each.backdrop)) : []);
	$effect(() => {
		const shares = blurShares(softeners.map((each) => each.fraction));
		softeners.forEach(({ element }, index) => {
			const scrim = element?.querySelector<HTMLElement>(':scope > .scrim');
			const by = blurDeviation(defaults.backdropBlurRadius, shares[index]!);
			scrim?.style.setProperty('backdrop-filter', by ? `blur(${by}px)` : 'none');
			scrim?.style.setProperty('-webkit-backdrop-filter', by ? `blur(${by}px)` : 'none');
		});
	});

	// The page drawn back from the edges of the window, behind a sheet.
	const receding = $derived(dimmers.filter((each) => scales(each.backdrop)));
	const inset = $derived(theme.reduceMotion ? 0 : defaults.backdropInset);
	const recedes = $derived(receding.length > 0 && inset > 0 && !nested);
	const back = $derived(Math.max(0, ...receding.map((each) => each.fraction)));
	const backSoftly = $derived(soft ? Math.max(0, ...receding.filter((each) => blurs(each.backdrop)).map((each) => each.fraction)) : 0);

	interface Box {
		width: number;
		height: number;
		left: number;
		pageWidth: number;
		whole: number;
	}
	/** The window the page is in while it is drawn back. */
	let box = $state.raw<Box>();
	const fit = $derived.by(() => {
		if (!box) return { x: 1, y: 1 };
		const at = backdropFit(box.width, box.height, inset);
		return { x: 1 + (at.x - 1) * back, y: 1 + (at.y - 1) * back };
	});
	let page: HTMLElement;

	const measure = (): Box => {
		let round = page.parentElement!;
		while (getComputedStyle(round).display === 'contents' && round.parentElement) round = round.parentElement;
		const [at, style, root] = [round.getBoundingClientRect(), getComputedStyle(round), document.documentElement];
		const [left, right] = [parseFloat(style.paddingLeft) + parseFloat(style.borderLeftWidth), parseFloat(style.paddingRight) + parseFloat(style.borderRightWidth)];
		return { width: root.clientWidth, height: window.innerHeight, left: at.left + left, pageWidth: at.width - left - right, whole: root.scrollHeight };
	};

	/**
	 * Only what is fixed to the window can shrink about its middle, and a page is
	 * as tall as what is in it. So for as long as it is drawn back it is a window
	 * of its own, scrolled to where the page was, with what was fixed in it still so.
	 */
	$effect(() => {
		if (!recedes) return;
		return untrack(() => {
			const first = [...page.children].find((each) => each.getClientRects().length > 0);
			const top = first?.getBoundingClientRect().top ?? 0;
			const y = window.scrollY;
			box = measure();
			void tick().then(() => {
				page.scrollTop = 0;
				const moved = (first?.getBoundingClientRect().top ?? 0) - top;
				if (moved > 0) page.scrollTop = moved;
				else page.style.paddingTop = `${-moved}px`;
			});
			const resized = () => box && (box = { ...box, width: document.documentElement.clientWidth, height: window.innerHeight });
			window.addEventListener('resize', resized);
			return () => {
				window.removeEventListener('resize', resized);
				box = undefined;
				page.style.paddingTop = '';
				void tick().then(() => window.scrollTo({ top: y, behavior: 'instant' }));
			};
		});
	});
</script>

<svelte:window onkeydown={escape} />

<!--
@component
Where dialogs, sheets, menus and toasts are drawn. Once, at the root of the app:

```svelte
<KontourTheme>
	<OverlayHost>
		{@render children()}
	</OverlayHost>
</KontourTheme>
```
-->
<div
	{...rest}
	class={['k-overlay-host', rest.class]}
	data-boxed={box ? '' : undefined}
	style:height={box && `${box.whole}px`}
	{@attach clearing({ enabled: clearFocusOnTap })}
>
	{#if box}<div class="band"></div>{/if}
	<div class="ground" style:scale={box && `${fit.x} ${fit.y}`} style:--_back={box && back}>
		<div class="soft" style:filter={box && backSoftly ? `blur(${blurDeviation(defaults.backdropBlurRadius, backSoftly)}px)` : undefined}>
			<div bind:this={page} class="page" inert={shut} style:left={box && `${box.left}px`} style:width={box && `${box.pageWidth}px`}>
				{@render children()}
			</div>
		</div>
	</div>
	<div bind:this={inner.stack} class="stack" data-k-still="overlays">
		{#each inner.rendered as shown (shown)}
			<HostedEntry {host} {shown} />
		{/each}
		{#if inner.drags}
			<inner.drags.layer drags={inner.drags.drags} />
		{/if}
	</div>
</div>

<style>
	/* No boxes of their own, so that a page is laid out as if they weren't there. */
	.k-overlay-host,
	.ground,
	.soft,
	.page {
		display: contents;
	}

	/* Over whatever the page has, and under what a browser's own extensions draw. */
	.stack {
		position: relative;
		z-index: 2147483000;
	}

	[data-boxed] {
		display: block;
	}
	[data-boxed] > .band {
		position: fixed;
		inset: 0;
		background: black;
	}
	[data-boxed] > .ground {
		position: fixed;
		inset: 0;
		display: block;
		overflow: hidden;
		border-radius: calc(var(--k-shape-extra-large) * var(--_back));
		corner-shape: var(--k-corner-shape);
		background: var(--k-colour-background);
	}
	[data-boxed] > .ground > .soft {
		position: absolute;
		inset: 0;
		display: block;
	}
	[data-boxed] > .ground > .soft > .page {
		position: relative;
		display: block;
		box-sizing: border-box;
		height: 100%;
		overflow: hidden;
	}
</style>
