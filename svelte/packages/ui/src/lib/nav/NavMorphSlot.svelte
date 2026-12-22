<!-- NavExpandingSlot, and what NavSearch adds: the parts of the pill that go with it into the field. -->
<script lang="ts" module>
	/** Where the pill goes: a field in the panel, rather than all of it, and what the pill's own parts become there. */
	export interface MorphTarget {
		element: HTMLElement;
		icon?: Element;
		/** What the word becomes, which it is laid over by its start. */
		word?: HTMLElement;
	}
</script>

<script lang="ts">
	import { onDestroy, tick, untrack } from 'svelte';
	import { press } from '../interaction/press.ts';
	import Overlay from '../overlay/Overlay.svelte';
	import { enclosingOverlayHost, innerHost } from '../overlay/overlay-host-state.svelte.ts';
	import { keyboardTaken, onWindowRoom, windowEdges } from '../overlay/window-room.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { colourValue, shadowValue, styles } from '../theme/css.ts';
	import { ease } from '../theme/motion.ts';
	import { SpringValue } from '../theme/spring-value.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { useNavExpansion } from './nav-expansion.ts';
	import type { NavExpandingSlotProps } from './NavExpandingSlot.svelte';

	interface Props extends NavExpandingSlotProps {
		/** Found in the panel once it is drawn. All of the panel, where there is none. */
		target?: (panel: HTMLElement) => MorphTarget | undefined;
	}
	const theme = useTheme();
	const room = useNavExpansion();
	let {
		children,
		expandedContent,
		expanded = $bindable(false),
		onExpandedChange,
		disabled = false,
		placement,
		containerColour = room.onSurface ? 'surfaceSunken' : 'surface',
		contentColour = 'content',
		shadow = room.onSurface ? 'none' : 'low',
		dismissLabel = theme.strings.close,
		target,
		class: className,
		style,
		onclick,
		...rest
	}: Props = $props();

	const id = $props.id();
	const motion = useMotion();
	const host = enclosingOverlayHost();
	const key = {};

	const progress = new SpringValue(0, { onframe: () => (at = progress.value) });
	let at = $state(0);
	/** There from when it is first asked for until it is a pill again. */
	let present = $state(false);

	const share = (from: number, to: number) => Math.min(1, Math.max(0, (at - from) / (to - from)));
	const reduced = $derived(motion.reduceMotion);
	/** The pill becomes the field, then what is in it is really there, and then what it found. The pill goes once the field is all drawn over it. */
	const geometry = $derived(reduced ? 1 : ease(motion.tween('default').easing, share(0, 0.6)));
	const content = $derived(reduced ? at : share(0.6, 0.75));
	const results = $derived(reduced ? 1 : share(0.7, 1));
	const capsule = $derived(reduced ? 0 : 1 - share(0.75, 0.9));

	const collapse = () => {
		expanded = false;
		onExpandedChange?.(false);
	};

	let control = $state<HTMLElement>();
	let place = $state<HTMLElement>();
	let panel = $state<HTMLElement>();
	let ghost = $state<HTMLElement>();

	let turn = 0;
	async function go(open: boolean) {
		const mine = ++turn;
		if (open) {
			if (!host) throw new Error('No OverlayHost found. Wrap your app in <OverlayHost>, inside <KontourTheme>: what a NavExpandingSlot opens into is drawn in it.');
			innerHost(host).takeBack(key);
			present = true;
		} else {
			if (!present) return;
			if (host) innerHost(host).letGo(key);
		}
		await tick();
		if (mine !== turn) return;
		const { fast, slow } = { fast: motion.tween('fast').duration, slow: motion.tween('slow').duration };
		const duration = motion.reduceMotion ? fast : open ? slow : (slow * 3) / 4;
		const arrived = await progress.animateTo(open ? 1 : 0, { duration, easing: [0, 0, 1, 1] });
		if (arrived && !open && mine === turn) present = false;
	}
	$effect(() => {
		const open = expanded;
		untrack(() => void go(open));
	});
	onDestroy(() => {
		turn++;
		progress.stop();
	});

	/** What the keyboard and the window's own edges take from the panel. */
	let clear = $state.raw({ left: '0px', top: '0px', right: '0px', bottom: '0px' });
	$effect(() => {
		if (!place) return;
		const look = () => {
			const [edges, keyboard] = [windowEdges(place!.getBoundingClientRect()), keyboardTaken()];
			const safe = (side: 'left' | 'right' | 'top' | 'bottom', taken = 0) => (edges[side] === 0 ? `max(env(safe-area-inset-${side}, 0px), ${taken}px)` : `${Math.max(0, taken - edges[side])}px`);
			clear = { left: safe('left'), top: safe('top', keyboard.top), right: safe('right'), bottom: safe('bottom', keyboard.bottom) };
		};
		look();
		return onWindowRoom(look);
	});

	interface Part {
		drawn: HTMLElement;
		from: Element;
		to?: HTMLElement | Element;
		colours: [string, string];
	}
	let carried: Part[] = [];
	/** The pill's glyph and words, copied, since the pill itself stays where it is. */
	$effect(() => {
		// Again as it closes, when the pill may have other words in it.
		void expanded;
		if (!ghost || !control || !panel) return;
		return untrack(() => {
			const to = target?.(panel!);
			carried = (['icon', 'word'] as const).flatMap((name) => {
				const from = control!.querySelector(`[data-k-morph='${name}']`);
				const end = to?.[name];
				if (!from || !end) return [];
				const unsaid = end instanceof HTMLInputElement && !end.value;
				const drawn = from.cloneNode(true) as HTMLElement;
				Object.assign(drawn.style, { position: 'absolute', left: '0', top: '0', margin: '0', maxWidth: 'none' });
				ghost!.append(drawn);
				return [{ drawn, from, to: end, colours: [getComputedStyle(from).color, getComputedStyle(end, unsaid ? '::placeholder' : null).color] as [string, string] }];
			});
			return () => {
				for (const { drawn } of carried) drawn.remove();
				carried = [];
			};
		});
	});

	const between = (from: number, to: number) => from + (to - from) * geometry;
	const cornerOf = (element: HTMLElement) => {
		const { width, height } = element.getBoundingClientRect();
		return Math.min(parseFloat(getComputedStyle(element).borderTopLeftRadius) || 0, width / 2, height / 2);
	};
	function draw() {
		if (!ghost || !control || !place || !panel || capsule <= 0) return;
		const to = target?.(panel)?.element ?? panel;
		const field = to.matches('[data-k-morph-frame]') ? to : (to.querySelector<HTMLElement>('.frame') ?? to);
		const layer = place.getBoundingClientRect();
		const [a, b] = [control.getBoundingClientRect(), field.getBoundingClientRect()];
		const [left, top] = [between(a.left, b.left), between(a.top, b.top)];
		const ground = to === panel ? 'var(--k-colour-surface)' : getComputedStyle(field).backgroundColor;
		Object.assign(ghost.style, {
			left: `${left - layer.left}px`,
			top: `${top - layer.top}px`,
			width: `${between(a.width, b.width)}px`,
			height: `${between(a.height, b.height)}px`,
			borderRadius: `${between(cornerOf(control), to === panel ? 16 : cornerOf(field))}px`,
			backgroundColor: `color-mix(in srgb, ${ground} ${geometry * 100}%, ${colourValue(containerColour)})`,
		});
		for (const { drawn, from, to: end, colours } of carried) {
			if (!end) continue;
			const [start, finish] = [from.getBoundingClientRect(), end.getBoundingClientRect()];
			const own = getComputedStyle(end);
			const word = drawn.dataset.kMorph === 'word';
			const rtl = own.direction === 'rtl';
			const landing = rtl && word ? finish.right - parseFloat(own.paddingRight) - start.width : finish.left + (word ? parseFloat(own.paddingLeft) : 0);
			const wide = between(start.width, word ? finish.width : finish.width);
			Object.assign(drawn.style, {
				translate: `${between(start.left, landing) - left}px ${between(start.top, finish.top + (finish.height - start.height) / 2) - top}px`,
				width: `${rtl && word ? start.width : wide}px`,
				color: `color-mix(in srgb, ${colours[1]} ${geometry * 100}%, ${colours[0]})`,
			});
		}
	}
	$effect(() => {
		void [at, clear, ghost, panel];
		draw();
	});

	const open: typeof onclick = (event) => {
		onclick?.(event);
		if (event.defaultPrevented) return;
		expanded = true;
		onExpandedChange?.(true);
	};
</script>

<button
	{...rest}
	{id}
	type="button"
	{disabled}
	class={['control', 'k-press', 'k-focus-ring', 'k-type-body-medium', className]}
	aria-haspopup="dialog"
	aria-expanded={expanded}
	style={styles(
		{
			'background-color': colourValue(containerColour),
			color: disabled ? 'var(--k-colour-content-disabled)' : colourValue(contentColour),
			'box-shadow': shadow !== 'none' && shadowValue(shadow),
			opacity: !reduced && at > 0 && '0',
		},
		style,
	)}
	onclick={open}
	{@attach press}
	{@attach (element) => {
		control = element;
	}}
>
	{@render children()}
</button>

{#if present}
	<Overlay {key} visible layer="dialog" trapFocus managesOwnExit visibility={() => (reduced ? content : geometry)} {dismissLabel} onDismiss={collapse}>
		<div
			bind:this={place}
			class="place"
			data-placement={placement}
			style:padding-left="calc(16px + {clear.left})"
			style:padding-top="calc(16px + {clear.top})"
			style:padding-right="calc(16px + {clear.right})"
			style:padding-bottom="calc(16px + {clear.bottom})"
		>
			<div bind:this={ghost} class="ghost" aria-hidden="true" style:opacity={capsule}></div>
			<div bind:this={panel} class="panel" role="dialog" aria-labelledby={id} tabindex="-1" style:opacity={content} style:--k-morph-results={results}>
				{@render expandedContent()}
			</div>
		</div>
	</Overlay>
{/if}

<style>
	:where(.control) {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		min-width: 0;
		min-height: var(--k-sizing-control-height-medium);
		margin: 0;
		padding: 0 var(--k-spacing-sm);
		/* Drawn on the inside, and only at high contrast. */
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-outline);
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		text-align: start;
		white-space: nowrap;
		--k-icon-size: var(--k-sizing-icon-medium);
	}
	.place {
		position: absolute;
		inset: 0;
		display: flex;
		box-sizing: border-box;
		flex-direction: column;
		pointer-events: none;
	}
	.place[data-placement='aboveKeyboard'] {
		justify-content: flex-end;
	}
	.panel {
		position: relative;
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		width: 100%;
		min-height: 0;
		max-height: 100%;
		outline: none;
		pointer-events: auto;
	}
	.ghost {
		position: absolute;
		overflow: clip;
		corner-shape: var(--k-corner-shape-capsule);
	}
</style>
