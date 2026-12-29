<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';
	import type { TypeStyleName } from '../../theme/generated/tokens.ts';

	export interface AnimatedCounterProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** The number, whose digits roll when it changes. */
		value: number;
		/** How it is written, with whatever goes round it. A whole number as the theme's locale has it, where it is left out. */
		format?: (value: number) => string;
		/** What it is written in. The colour of the words round it, where it is left out. */
		colour?: Colour;
		/** One of the theme's type styles. The surrounding one where it is left out. */
		textStyle?: TypeStyleName;
		/** How long, in milliseconds, the digits about to change shake before the number falls. It only ever warns of a fall. */
		warnBefore?: number;
		/** Whether the warning is felt as well, on a phone that can. */
		hapticWarning?: boolean;
		/** What a screen reader reads. The whole number as it is written, where it is left out. */
		'aria-label'?: string;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { TransitionConfig } from 'svelte/transition';
	import Words from '../../foundation/Words.svelte';
	import { HoldFeedback } from '../../interaction/detents.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles, typeClass } from '../../theme/css.ts';
	import type { Spring } from '../../theme/generated/tokens.ts';
	import { springAt } from '../../theme/motion.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { changes, counterDirection, counterParts, wiggle } from './animated-counter.ts';

	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();
	const rumble = new HoldFeedback();

	let {
		value,
		format = (number) => theme.formats.integer(number),
		colour,
		textStyle,
		warnBefore = 0,
		hapticWarning = true,
		'aria-label': label,
		class: className,
		style,
		...rest
	}: AnimatedCounterProps = $props();

	/** Critically damped: a digit that went past its place would show an edge of the next. */
	const roll: Spring = { dampingRatio: 1, stiffness: 1400 };
	/** When it is as good as still. */
	const rollTime = 200;

	// What is drawn, which is behind the value for as long as a warning takes.
	let shown = $state(untrack(() => value));
	let warning = $state(false);
	let up = true;
	let landing: ReturnType<typeof setTimeout> | undefined;
	let building: number | undefined;
	let started = 0;

	const text = $derived(format(shown));
	const next = $derived(warning ? format(value) : text);
	const parts = $derived(counterParts(text));
	/** Each cell is as wide as the widest digit of either script, so that nothing moves sideways as they turn. */
	const digits = $derived.by(() => {
		const zero = theme.formats.symbols.zeroDigit.codePointAt(0)!;
		const all = Array.from({ length: 10 }, (_, at) => String(at));
		if (zero !== 48) all.push(...all.map((_, at) => String.fromCodePoint(zero + at)));
		return `'${all.join('\\a ')}'`;
	});

	function show(to: number) {
		up = to >= shown;
		shown = to;
	}

	function settle() {
		clearTimeout(landing);
		if (building !== undefined) cancelAnimationFrame(building);
		landing = building = undefined;
		rumble.stop();
		warning = false;
	}

	function warn(time: number, felt: boolean) {
		warning = true;
		const start = (started = performance.now());
		landing = setTimeout(() => {
			settle();
			if (felt && value < shown) feedback.tap();
			show(value);
		}, time);
		if (!felt) return;
		rumble.start();
		// It builds to half of what it could be: this is a warning, and not the thing itself.
		const build = () => {
			rumble.update(((performance.now() - start) / time) * 0.5);
			building = requestAnimationFrame(build);
		};
		building = requestAnimationFrame(build);
	}

	$effect.pre(() => {
		const to = value;
		const time = motion.reduceMotion ? 0 : warnBefore;
		untrack(() => {
			if (to === shown && !warning) return;
			if (to >= shown || time <= 0) {
				settle();
				if (to < shown && hapticWarning && warnBefore > 0) feedback.tap();
				show(to);
			} else if (!warning) {
				// One already under way is not begun again: it lands on whatever the value is by then.
				warn(time, hapticWarning);
			}
		});
	});
	onDestroy(settle);

	function rolls(_node: Element, _options?: undefined, { direction }: { direction?: 'in' | 'out' | 'both' } = {}): TransitionConfig {
		if (motion.reduceMotion) return { duration: 0 };
		const from = up === (direction === 'in') ? 100 : -100;
		return {
			duration: rollTime,
			css: (at, left) => {
				// The one leaving is as far along as the one arriving.
				const gone = direction === 'in' ? 1 - springAt(roll, (at * rollTime) / 1000) : springAt(roll, (left * rollTime) / 1000);
				return `opacity:${1 - gone};translate:0 ${gone * from}%`;
			},
		};
	}

	const shakes =
		(moves: boolean): Attachment<HTMLElement> =>
		(cell) => {
			if (!moves) return;
			const shaking = cell.animate(
				{ translate: wiggle(warnBefore).map((at) => `0 ${at * 1.5}px`) },
				{ duration: warnBefore, easing: 'linear' },
			);
			// In step with the rest, for one that only now has to move.
			shaking.currentTime = performance.now() - started;
			return () => shaking.cancel();
		};
</script>

<!--
@component
A number whose digits roll to the next, each on its own.

```svelte
<AnimatedCounter value={minutes} format={(n) => `${n} min`} textStyle="headlineSmall" />
<AnimatedCounter value={seats} warnBefore={450} />
```

A screen reader reads it as one number, and isn't told each time it changes. For
one that should be, put it in an element with `aria-live`.
-->
<span
	{...rest}
	dir={counterDirection(text)}
	class={['counter', typeClass(textStyle), className]}
	style={styles({ color: colourValue(colour), '--_digits': digits }, style)}
>
	<span class="said">{label ?? text}</span>
	<Words>
		{#each parts as part, index (index)}
			{#if part.digit}
				<span class="digit" aria-hidden="true" {@attach shakes(warning && changes(text, next, part.at))}>
					{#key part.text}<span class="drawn" in:rolls out:rolls>{part.text}</span>{/key}
				</span>
			{:else}
				<span class="between" aria-hidden="true">{part.text}</span>
			{/if}
		{/each}
	</Words>
</span>

<style>
	.counter {
		position: relative;
		display: inline-flex;
		align-items: flex-end;
		max-width: 100%;
	}
	.digit {
		display: inline-grid;
		justify-items: center;
		overflow: clip;
		font-variant-numeric: tabular-nums;
	}
	.digit::before {
		content: var(--_digits);
		grid-area: 1 / 1;
		height: 0;
		overflow: hidden;
		visibility: hidden;
		white-space: pre;
	}
	.drawn {
		grid-area: 1 / 1;
	}
	.between {
		white-space: pre;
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
