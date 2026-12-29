<!-- One toast: a card in front, a bare pill behind it, and how many there are while they are gathered up. -->
<script lang="ts">
	import { onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import Button from '../components/action/Button.svelte';
	import IconButton from '../components/action/IconButton.svelte';
	import Icon from '../foundation/Icon.svelte';
	import Surface from '../foundation/Surface.svelte';
	import Text from '../foundation/Text.svelte';
	import type { IconSource } from '../icons/icon-data.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { ease, springAt, springTransition, type Tween } from '../theme/motion.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import '../theme/tone.ts';
	import type { Toast, ToastCountdown } from './toast-host-state.svelte.ts';
	import { pillLean, type Point } from './toast-maths.ts';
	import '../theme/tone.css';

	interface Props {
		toast: Toast;
		/** 0 is the front. */
		depth: number;
		isFront: boolean;
		atBottom: boolean;
		/** Gathered up with the rest, or coming apart from them. */
		gathered: boolean;
		/** Drawn in under the front, and staying there. */
		gathering: boolean;
		merge: number;
		/** How many are gathered, on the one that says so. */
		count: number | undefined;
		travel: Point;
		/** The front card's, which nothing behind it is bigger than. */
		size: { width: number; height: number };
		countdown: ToastCountdown;
		showDismiss: boolean;
		dismissIcon: IconSource;
		dismissLabel: string;
		canDismissAll: boolean;
		gesture: Attachment<HTMLElement> | undefined;
		remaining: () => number;
		onSize: (width: number, height: number) => void;
		onHover: (over: boolean) => void;
		onGone: () => void;
		onLosingFocus: () => void;
		focusin: (event: FocusEvent) => void;
		focusout: (event: FocusEvent) => void;
		onAction: () => void;
		onDismiss: () => void;
		onDismissAll: () => void;
	}
	const {
		toast,
		depth,
		isFront,
		atBottom,
		gathered,
		gathering,
		merge,
		count,
		travel,
		size,
		countdown,
		showDismiss,
		dismissIcon,
		dismissLabel,
		canDismissAll,
		gesture,
		remaining,
		onSize,
		onHover,
		onGone,
		onLosingFocus,
		focusin,
		focusout,
		onAction,
		onDismiss,
		onDismissAll,
	}: Props = $props();

	const theme = useTheme();
	const motion = useMotion();

	const number = $derived(theme.formats.quantity(count ?? 0));
	const look = $derived(depth !== 0 ? 'pill' : count !== undefined ? 'gathered' : 'card');
	const hasControls = $derived(toast.actionLabel !== undefined || showDismiss);
	const lean = $derived(depth === 0 ? 1 : pillLean + (1 - pillLean) * merge);
	/** The ones behind lean with the pull, and only the front one goes with it. One let go stays where it was. */
	const at = $derived(toast.leftFrom ?? { x: travel.x * lean, y: travel.y * lean });

	let place: HTMLElement;
	let pulled: HTMLElement;
	let surface: HTMLElement;
	/** What is in it now, which is as big as the surface is going to be. */
	let part: HTMLElement;

	const easing = ({ easing: by }: Tween) => `cubic-bezier(${by.join(', ')})`;
	const timing = (tween: Tween) => ({ duration: tween.duration, easing: easing(tween) });

	// In and out.

	onMount(() => {
		if (toast.arrived || !toast.showing) return;
		toast.arrived = true;
		const fast = timing(motion.tween('fast'));
		if (motion.reduceMotion) {
			place.animate({ opacity: [0, 1] }, fast);
			return;
		}
		place.animate({ translate: [`0 ${edgeward()}px`, '0 0'] }, timing(motion.tween('default')));
		place.animate({ opacity: [0, 1], scale: [0.94, 1] }, fast);
	});
	/** Half its height towards the edge it comes from and goes to. */
	const edgeward = () => (place.offsetHeight / 2) * (atBottom ? 1 : -1);

	$effect(() => {
		if (toast.showing) return;
		return untrack(() => {
			const by = motion.tween('exit');
			const out = { ...timing(by), fill: 'forwards' } as const;
			// Held back, so that it gets small first and then goes. At the shrink's own rate it only looks thinner.
			const late = { ...out, duration: (by.duration * 2) / 3, delay: by.duration / 3 };
			let leaving: Animation[];
			if (motion.reduceMotion) {
				leaving = [place.animate([{ opacity: 0 }], { ...timing(motion.tween('fast')), fill: 'forwards' })];
			} else if (toast.leftFrom) {
				// Swiped away, it shrinks where the finger left it.
				leaving = [pulled.animate([{ scale: 0.34 }], out), pulled.animate([{ opacity: 0 }], late)];
			} else if (depth === 0) {
				leaving = [place.animate([{ translate: `0 ${edgeward()}px`, scale: 0.94, opacity: 0 }], out)];
			} else {
				// One behind has nowhere to slide but under the front, so it shrinks where it is.
				leaving = [place.animate([{ scale: 0.34 }], out), place.animate([{ opacity: 0 }], late)];
			}
			let here = true;
			void Promise.all(leaving.map((each) => each.finished)).then(
				() => here && onGone(),
				() => {},
			);
			return () => (here = false);
		});
	});

	// What had the focus in it is about to go.
	$effect.pre(() => {
		const stays = toast.showing && look === 'card';
		if (!stays && place?.contains(document.activeElement)) onLosingFocus();
	});

	// From one look to another.

	let from: { width: number; height: number } | undefined;
	let growing: Animation | undefined;
	const measured = (element: HTMLElement) => {
		const { width, height } = getComputedStyle(element);
		return { width: parseFloat(width), height: parseFloat(height) };
	};
	$effect.pre(() => {
		void look;
		if (!surface) return;
		from = measured(surface);
		part.style.width = `${measured(part).width}px`;
		part.dataset.leaving = '';
	});
	$effect(() => {
		void look;
		const spring = motion.spring('default');
		return untrack(() => {
			if (!from || !('stiffness' in spring)) return;
			growing?.cancel();
			const to = measured(part);
			// At the size it is going to be, so that its words aren't broken again at every width on the way.
			if (look !== 'pill') part.style.width = `${to.width}px`;
			const [, duration, curve] = /^(\d+)ms (.*)$/.exec(springTransition(spring))!;
			const by = { duration: Number(duration), easing: curve };
			const [own, start] = [part, { width: `${from.width}px`, height: `${from.height}px` }];
			// A pill's own size is the stylesheet's, and may be the front's.
			growing = surface.animate(look === 'pill' ? [{ ...start, offset: 0 }] : [start, { width: `${to.width}px`, height: `${to.height}px` }], by);
			const done = () => own.dataset.leaving === undefined && (own.style.width = '');
			growing.onfinish = done;
			growing.oncancel = done;
		});
	});

	const tell = () => {
		if (!isFront || !part) return;
		const { width, height } = measured(part);
		if (width !== size.width || height !== size.height) onSize(width, height);
	};
	$effect(() => {
		void [isFront, look, hasControls];
		return untrack(() => {
			tell();
			const sizes = new ResizeObserver(tell);
			sizes.observe(part);
			return () => sizes.disconnect();
		});
	});

	const appear = (_: Element, __: null) => {
		const spring = motion.spring('default');
		if (!('stiffness' in spring)) return { duration: spring.duration, easing: (now: number) => ease(spring.easing, now), css: fade };
		const duration = parseFloat(springTransition(spring));
		return { duration, easing: (now: number) => springAt(spring, (now * duration) / 1000), css: fade };
	};
	const vanish = (_: Element, __: null) => {
		const { duration, easing: by } = motion.tween('fast');
		return { duration, easing: (now: number) => ease(by, now), css: fade };
	};
	const fade = (shown: number) => `opacity: ${Math.min(1, Math.max(0, shown))}`;

	// The time it has left, read from its clock, which says nothing as it runs.
	const counts: Attachment<HTMLElement> = (element) => {
		let next = 0;
		const draw = () => {
			element.style.setProperty('--_left', String(remaining()));
			next = requestAnimationFrame(draw);
		};
		draw();
		return () => cancelAnimationFrame(next);
	};

	const mouse = (over: boolean) => (event: PointerEvent) => {
		if (isFront && event.pointerType === 'mouse') onHover(over);
	};
</script>

<div
	bind:this={place}
	class="place"
	data-front={isFront ? '' : undefined}
	data-k-holds=""
	onpointerenter={mouse(true)}
	onpointermove={mouse(true)}
	onpointerleave={mouse(false)}
	onfocusin={focusin}
	onfocusout={focusout}
	role="presentation"
	{@attach gesture}
>
	<div bind:this={pulled} style:translate={at.x || at.y ? `${at.x}px ${at.y}px` : undefined}>
		<div
			class="depth"
			data-behind={depth > 0 ? '' : undefined}
			data-gathering={gathering ? '' : undefined}
			data-at-once={gathered && motion.reduceMotion ? '' : undefined}
			style:--_depth={depth}
			style:--_way={atBottom ? -1 : 1}
			style:--_front-width="{size.width}px"
			style:--_front-height="{size.height}px"
		>
			<Surface
				class="k-toast"
				shape="capsule"
				data-k-tone={toast.tone}
				data-look={look}
				containerColour="var(--k-tone-solid)"
				contentColour="var(--k-tone-on-solid)"
				{@attach (element: HTMLElement) => {
					surface = element;
				}}
			>
				{#key look}
					<div
						class="part"
						inert={!toast.showing}
						in:appear={null}
						out:vanish={null}
						{@attach (element) => {
							part = element;
						}}
					>
						{#if look === 'card'}
							{#if countdown !== 'none' && toast.duration > 0}
								<div class={countdown} {@attach counts}></div>
							{/if}
							<div class="row" data-controls={hasControls ? '' : undefined}>
								{#if toast.icon}<Icon icon={toast.icon} size="var(--k-sizing-icon-small)" />{/if}
								<Text textStyle="bodySmall">{toast.message}</Text>
								{#if toast.actionLabel !== undefined}
									<Button
										variant="ghost"
										size="xSmall"
										aria-keyshortcuts="F8"
										style="margin-inline-start: 16px"
										colours={{ container: 'color-mix(in srgb, currentColor 16%, transparent)', content: 'inherit' }}
										onclick={onAction}
									>
										{toast.actionLabel}
									</Button>
								{/if}
								{#if showDismiss}
									<IconButton
										icon={dismissIcon}
										size="xSmall"
										aria-label={dismissLabel}
										aria-keyshortcuts={toast.actionLabel === undefined ? 'F8' : undefined}
										onclick={onDismiss}
									/>
								{:else if toast.dismissible}
									<!-- What a swipe does, and holding the stack, for a reader who can't do either. -->
									<button type="button" class="unseen" tabindex="-1" onclick={onDismiss}>{dismissLabel}</button>
								{/if}
								{#if canDismissAll}
									<button type="button" class="unseen" tabindex="-1" onclick={onDismissAll}>{theme.strings.dismissAll}</button>
								{/if}
							</div>
						{:else if look === 'gathered'}
							<!-- The size of the pills behind: spelled out, it was as big as a toast. A screen reader still has the words. -->
							<div class="count" role="img" aria-label={theme.strings.toastCount(number)}>
								<Icon icon={theme.icons.notification} size="var(--k-sizing-icon-small)" /><Text textStyle="labelLarge">{number.formatted}</Text>
							</div>
						{/if}
					</div>
				{/key}
			</Surface>
		</div>
	</div>
</div>

<style>
	/*
	 * The room round it is where its shadow is, and is part of what a finger can
	 * take hold of. More of it than the 8 pixels a toast stands off its edge, so
	 * it reaches past the edge by the rest.
	 */
	.place {
		--_past: calc(var(--k-spacing-xs) - var(--k-spacing-md));
		grid-area: 1 / 1;
		box-sizing: border-box;
		max-width: 100%;
		padding: var(--k-spacing-md);
		margin-block-end: var(--_past);
		pointer-events: none;
		user-select: none;
		-webkit-user-select: none;
	}
	:global([data-position='top']) > .place {
		margin-block: var(--_past) 0;
	}
	.place[data-front] {
		pointer-events: auto;
		touch-action: none;
	}

	/* Behind, it stands out from the front one's edge by as much for each. */
	.depth {
		transition: translate var(--k-motion-spring-default);
	}
	.depth[data-behind] {
		translate: 0 calc((var(--k-toast-peek) * var(--_depth) + max(0px, var(--_front-height) - var(--k-toast-pill-height))) * var(--_way));
	}
	.depth[data-gathering] {
		translate: none;
	}

	.depth > :global(.k-toast) {
		--_rim: calc(22% + 78% * var(--k-high-contrast));
		width: fit-content;
		max-width: var(--k-toast-max-width);
		overflow: clip;
		pointer-events: auto;
		box-shadow:
			inset 0 0 0 var(--k-sizing-border-width) color-mix(in srgb, currentColor var(--_rim), transparent),
			var(--k-elevation-high);
		transition: scale var(--k-motion-spring-default);
	}
	.depth > :global([data-look='pill']) {
		width: var(--k-toast-pill-width);
		height: var(--k-toast-pill-height);
		max-width: min(var(--k-toast-max-width), var(--_front-width));
		max-height: var(--_front-height);
		scale: calc(0.93 - 0.12 * (var(--_depth) - 1));
	}
	.depth[data-gathering] > :global(.k-toast) {
		scale: none;
	}
	.depth[data-at-once],
	.depth[data-at-once] > :global(.k-toast) {
		transition: none;
	}

	.part {
		position: relative;
		width: fit-content;
	}
	.part:global([data-leaving]) {
		position: absolute;
		inset-block-start: 0;
		inset-inline-start: 0;
	}

	/* It keeps a finger's room for its controls itself, so that it is as tall for a mouse. */
	.row {
		--k-target-room: 0;
		position: relative;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		padding: var(--k-spacing-xs) var(--k-spacing-md);
	}
	.row[data-controls] {
		min-height: 48px;
		padding-inline-end: var(--k-spacing-xs);
	}
	.row > :global(button) {
		flex: none;
	}
	.count {
		display: flex;
		box-sizing: border-box;
		align-items: center;
		justify-content: center;
		gap: var(--k-spacing-xs);
		min-inline-size: var(--k-toast-pill-width);
		min-block-size: var(--k-toast-pill-height);
		padding-inline: var(--k-spacing-md);
		white-space: nowrap;
	}

	.wipe,
	.bar {
		position: absolute;
		inset-inline-start: 0;
		pointer-events: none;
	}
	.wipe {
		inset-block: 0;
		width: calc(100% * var(--_left));
		background: color-mix(in srgb, currentColor 16%, transparent);
	}
	/* Along the flat of its foot, clear of the round ends. */
	.bar {
		inset-block-end: 3px;
		inset-inline-start: calc(var(--_front-height) / 2);
		width: calc((100% - var(--_front-height)) * var(--_left));
		height: 3px;
		border-radius: var(--k-shape-capsule);
		background: color-mix(in srgb, currentColor 70%, transparent);
	}

	.unseen {
		position: absolute;
		width: 1px;
		height: 1px;
		margin: 0;
		padding: 0;
		border: 0;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
