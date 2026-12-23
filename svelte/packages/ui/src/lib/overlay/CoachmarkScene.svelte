<!-- What a tour draws: the dimming with its holes, the marks, and the ball between them. -->
<script lang="ts">
	import { onMount, tick, untrack } from 'svelte';
	import Button from '../components/action/Button.svelte';
	import Scrim from '../foundation/Scrim.svelte';
	import { cornerValue, radiusValue } from '../theme/css.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import Anchored from './Anchored.svelte';
	import type { Rect } from './anchoring.ts';
	import { onward, toneSolid } from './coachmark-look.ts';
	import { innerTour, type CoachmarkTour, type TourStep } from './coachmark-tour.svelte.ts';
	import CoachmarkBubble from './CoachmarkBubble.svelte';
	import { layerInsets } from './dialog-parts.svelte.ts';
	import { enclosingShown } from './overlay-host-state.svelte.ts';
	import { overlayAppearance } from './overlay-maths.ts';
	import { ballHalo, centreOf, comingAlpha, eased, exponentOf, goingAlpha, holePath, inflated, scaledBy, type Corners } from './spotlight.ts';
	import { TourWalk, type Ball } from './tour-walk.svelte.ts';

	let { tour }: { tour: CoachmarkTour } = $props();

	const uid = $props.id();
	const theme = useTheme();
	const motion = useMotion();
	const inner = $derived(innerTour(tour));
	const shown = enclosingShown();
	const progress = $derived(shown?.()?.progress ?? 1);
	const strength = $derived(shown?.()?.fraction ?? 1);
	const morphs = $derived((inner.options.transition ?? 'morph') === 'morph' && !theme.reduceMotion);

	const walk = untrack(() => new TourWalk(tour, motion));
	const marks = $derived([walk.leaving, walk.showing].filter((each) => each !== undefined));
	$effect(() => {
		const { current } = tour;
		const how = morphs;
		if (current !== undefined) untrack(() => void walk.to(current, how));
	});

	let root: HTMLElement;
	let insets = $state.raw({ top: 0, right: 0, bottom: 0, left: 0 });

	// The focus goes with the tour, to the way on, whose dialog has the step's words for
	// a name. In between it is kept here, or it would be nowhere, and not go back at the end.
	$effect(() => {
		const { showing } = walk;
		void tick().then(() => {
			if (!root.isConnected || shown?.()?.going) return;
			const mark = showing && root.querySelector('.mark:not([inert])');
			if (mark?.contains(document.activeElement)) return;
			(mark?.querySelector<HTMLElement>('[data-k-onward]') ?? root).focus({ preventScroll: true });
		});
	});

	interface Hole {
		path: string;
		lit: number;
	}
	interface Drawn {
		wide: number;
		high: number;
		holes: Hole[];
		ball?: Ball;
		/** The curve of the theme's corners, for the ball's, which is a circle once it is small. */
		curve: number;
	}
	let drawn = $state.raw<Drawn>({ wide: 0, high: 0, holes: [], curve: 0 });
	const plain = $derived(!drawn.ball && drawn.holes.every(({ lit }) => lit >= 1) && drawn.holes.length < 2);

	/** The shape of each step's light as the browser has worked it out. */
	const probes = new Map<TourStep, HTMLElement>();
	const probe = (step: TourStep) => (element: HTMLElement) => {
		probes.set(step, element);
		return () => void probes.delete(step);
	};
	const cards = new Map<TourStep, HTMLElement>();
	const card = (step: TourStep) => (element: HTMLElement) => {
		cards.set(step, element);
		return () => void cards.delete(step);
	};

	function corners(step: TourStep, rect: Rect): Corners {
		const look = getComputedStyle(probes.get(step)!);
		const shorter = Math.min(rect.right - rect.left, rect.bottom - rect.top);
		const radius = (corner: string) => {
			const value = look.getPropertyValue(`border-${corner}-radius`);
			return value.includes('%') ? (parseFloat(value) / 100) * shorter : parseFloat(value) || 0;
		};
		return {
			radii: [radius('top-left'), radius('top-right'), radius('bottom-right'), radius('bottom-left')],
			exponent: exponentOf(look.getPropertyValue('corner-top-left-shape')),
		};
	}

	/** Where a step's light is, kept where it was once its control has gone. */
	function holeOf(step: TourStep, over: DOMRect): Rect | undefined {
		if (!step.place) return undefined;
		const at = step.bounds();
		if (at) step.hole = inflated({ left: at.left - over.left, top: at.top - over.top, right: at.right - over.left, bottom: at.bottom - over.top }, step.place.padding);
		return step.hole;
	}

	function look(): Drawn {
		const over = root.getBoundingClientRect();
		for (const [step, element] of cards) {
			// Where it is laid out, and not where it is on its way in.
			const { offsetLeft: left, offsetTop: top, offsetWidth, offsetHeight } = element;
			step.bubble = { left, top, right: left + offsetWidth, bottom: top + offsetHeight };
		}
		const { leaving, showing, out, arrival } = walk;
		const holes: Hole[] = [];
		for (const [step, open, lit] of [
			[leaving, morphs ? 1 - eased(out) : 1, morphs ? 1 : 1 - out],
			[showing, morphs ? eased(arrival) : 1, morphs ? 1 : Math.min(1, arrival)],
		] as const) {
			const hole = step && probes.has(step) && holeOf(step, over);
			if (!hole) continue;
			const path = holePath(scaledBy(hole, open), corners(step, hole));
			if (path) holes.push({ path, lit });
		}
		const curve = Math.log2(exponentOf(getComputedStyle(root).getPropertyValue('--k-corner-shape')));
		return { wide: over.width, high: over.height, holes, ball: morphs ? walk.ball() : undefined, curve };
	}

	// Each frame, since nothing says that what a step is about has moved: a page scrolling, or a sheet on its way.
	onMount(() => {
		let before = '';
		let next = 0;
		const follow = () => {
			const now = look();
			const key = JSON.stringify(now);
			if (key !== before) drawn = now;
			before = key;
			next = requestAnimationFrame(follow);
		};
		follow();
		return () => {
			cancelAnimationFrame(next);
			walk.stop();
		};
	});

	/** On the page, and not the second of two presses on a mark that is on its way out. */
	let press: MouseEvent | undefined;
	function pressed() {
		const [over, going] = [root.getBoundingClientRect(), walk.leaving?.bubble];
		const [x, y] = press ? [press.clientX - over.left, press.clientY - over.top] : [-1, -1];
		press = undefined;
		if (!going || x < going.left || x > going.right || y < going.top || y > going.bottom) tour.finish();
	}
	const clear = (ball: Ball) => ball.ballness ** 2;
	const reach = ({ rect }: Ball) => Math.max(rect.right - rect.left, rect.bottom - rect.top) / 2;

	function said({ words }: TourStep, index: number): string {
		const { sentences, itemOfCount } = theme.strings;
		const place = tour.count > 1 ? [itemOfCount(theme.formats.quantity(index + 1), theme.formats.quantity(tour.count))] : [];
		return sentences([words.title, words.message, ...place]);
	}
</script>

<div bind:this={root} class="root" tabindex="-1">
	<Scrim
		fraction={0}
		colour="transparent"
		onDismissRequest={inner.options.dismissible ? pressed : null}
		dismissLabel={theme.strings.gotIt}
		style="pointer-events: auto"
		onmousedown={(event) => {
			// The focus stays in what can't be left.
			event.preventDefault();
			press = event;
		}}
	/>
	{const window = $derived(`M0 0H${drawn.wide}V${drawn.high}H0Z`)}
	<svg class="dim" aria-hidden="true" style:opacity={strength}>
		{#if plain}
			<path d="{window}{drawn.holes[0]?.path ?? ''}" fill-rule="evenodd" />
		{:else}
			<defs>
				{#if drawn.ball}
					{const inside = $derived(reach(drawn.ball) / (reach(drawn.ball) + ballHalo))}
					<radialGradient id="{uid}-halo">
						<stop offset={inside} stop-color="black" />
						<stop offset="1" stop-color="black" stop-opacity="0" />
					</radialGradient>
				{/if}
				<mask id="{uid}-light" maskUnits="userSpaceOnUse" x="0" y="0" width={drawn.wide} height={drawn.high}>
					<path d={window} fill="white" />
					{#each drawn.holes as { path, lit }, at (at)}<path d={path} fill="black" opacity={lit} />{/each}
					{#if drawn.ball}
						{const middle = $derived(centreOf(drawn.ball.rect))}
						<circle cx={middle.x} cy={middle.y} r={reach(drawn.ball) + ballHalo} fill="url(#{uid}-halo)" opacity={clear(drawn.ball)} />
					{/if}
				</mask>
			</defs>
			<path d={window} mask="url(#{uid}-light)" />
		{/if}
	</svg>
	{#if drawn.ball}
		{const ball = $derived(drawn.ball)}
		<div
			class="ball"
			style:opacity={strength}
			style:left="{ball.rect.left}px"
			style:top="{ball.rect.top}px"
			style:width="{ball.rect.right - ball.rect.left}px"
			style:height="{ball.rect.bottom - ball.rect.top}px"
			style:background-color={ball.tone.container}
			style:corner-shape="superellipse({1 + (drawn.curve - 1) * (1 - ball.ballness)})"
			style:--_ring="color-mix(in srgb, {ball.tone.content} {clear(ball) * 100}%, transparent)"
		></div>
	{/if}

	{#each marks as step (step)}
		{const leaving = $derived(step === walk.leaving)}
		{const index = $derived(inner.order.indexOf(step.words.id))}
		{const last = $derived(index === tour.count - 1)}
		{const words = $derived(step.words)}
		{const place = $derived(step.place)}
		{#snippet bubble()}
			<CoachmarkBubble title={words.title} message={words.message} icon={words.icon} tone={words.tone} said={said(step, index)}>
				{#if tour.count > 1}
					<span class="count k-type-label-small" aria-hidden="true">{theme.strings.tourPosition(theme.formats.quantity(index + 1), theme.formats.quantity(tour.count))}</span>
				{/if}
				{#if index > 0}<Button variant="ghost" size="small" onclick={() => tour.previous()}>{theme.strings.back}</Button>{/if}
				<span class="space"></span>
				{#if inner.options.showSkip && !last && inner.skipsTo(index) !== undefined}
					<Button variant="ghost" size="small" onclick={() => tour.skip()}>{theme.strings.skipTour}</Button>
				{/if}
				<Button size="small" colours={onward} data-k-onward onclick={() => tour.next()}>
					{!last ? theme.strings.next : tour.count > 1 ? theme.strings.done : theme.strings.gotIt}
				</Button>
			</CoachmarkBubble>
		{/snippet}
		<!-- On its way out it is a picture of one: nothing to press, or to be read beside the one that is coming. -->
		<div class="mark" inert={leaving} style:opacity={leaving ? goingAlpha(walk.out, morphs) : comingAlpha(walk.arrival, walk.zip, morphs)}>
			{#if place}
				<span class="probe" style:border-radius={radiusValue(place.shape)} style:corner-shape={cornerValue(place.shape)} {@attach probe(step)}></span>
				<Anchored
					anchor={() => step.bounds()}
					side={place.side}
					alignment={place.alignment}
					gap={place.padding + 4}
					fromScale={0.85}
					fitWhole
					arrow={toneSolid(words.tone).container}
					arrowEdged={false}
					onLayout={({ x, y, size }) => (step.bubble = { left: x, top: y, right: x + size.width, bottom: y + size.height })}
				>
					{@render bubble()}
				</Anchored>
			{:else}
				{const looks = $derived(overlayAppearance(progress, 0.9, theme.reduceMotion))}
				<div
					class="middle"
					style:opacity={looks.opacity}
					style:scale={looks.scale === 1 ? undefined : looks.scale}
					style:padding="{insets.top + 8}px {insets.right + 8}px {insets.bottom + 8}px {insets.left + 8}px"
				>
					<div class="card" {@attach card(step)}>{@render bubble()}</div>
				</div>
			{/if}
		</div>
	{/each}
	<div class="room" {@attach layerInsets((next) => (insets = next))}></div>
</div>

<style>
	.root,
	.mark,
	.middle,
	.room,
	.dim {
		position: absolute;
		inset: 0;
	}
	.root {
		outline: none;
	}
	.mark,
	.room,
	.dim,
	.ball,
	.probe {
		pointer-events: none;
	}
	.dim {
		width: 100%;
		height: 100%;
		fill: var(--k-colour-scrim);
	}
	.ball {
		position: absolute;
		border-radius: var(--k-shape-container);
	}
	/* Over its own ground, and only as much of it as it is a ball. */
	.ball::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width-strong) solid var(--_ring);
		border-radius: inherit;
		corner-shape: inherit;
	}
	.probe {
		position: absolute;
		visibility: hidden;
	}
	.middle {
		display: flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
	}
	.card {
		display: flex;
		flex-direction: column;
		max-width: 100%;
		max-height: 100%;
		pointer-events: auto;
	}
	.card > :global(*) {
		flex: 0 1 auto;
		min-height: 0;
	}
	.count {
		opacity: calc(0.7 + 0.3 * var(--k-high-contrast));
	}
	.space {
		flex: 1;
	}
</style>
