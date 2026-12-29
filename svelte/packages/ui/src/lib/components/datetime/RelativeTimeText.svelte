<script lang="ts" module>
	import type { HTMLTimeAttributes } from 'svelte/elements';
	import type { Colour } from '../../theme/css.ts';
	import type { TypeStyleName } from '../../theme/generated/tokens.ts';

	export interface RelativeTimeTextProps extends Omit<HTMLTimeAttributes, 'children'> {
		/**
		 * How long until the moment, in milliseconds: `departure - Date.now()`. Less
		 * than nothing where it has passed. The moment is fixed when this is given,
		 * and counted down to from there.
		 */
		until: number;
		/** One of the theme's type styles. The surrounding one where it is left out. */
		textStyle?: TypeStyleName;
		/** What it is written in. The colour of the words round it, where it is left out. */
		colour?: Colour;
		/** Nearer than this, in milliseconds, it says "now". A bus that is 20 seconds away is here. */
		imminentThreshold?: number;
		/** Whether a screen reader is told each time it changes. */
		announce?: boolean;
		/** Rolls the number over rather than replacing it. For the one countdown a screen is about, and not for twenty rows of them. */
		animateValue?: boolean;
	}
</script>

<script lang="ts">
	import Words from '../../foundation/Words.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles, typeClass } from '../../theme/css.ts';
	import AnimatedCounter from '../display/AnimatedCounter.svelte';
	import { isoDuration, relativeParts, secondsUp, sleepFor } from './relative-time.ts';

	let {
		until,
		textStyle,
		colour,
		imminentThreshold = 30_000,
		announce = true,
		animateValue = false,
		datetime,
		class: className,
		style,
		...rest
	}: RelativeTimeTextProps = $props();

	const theme = useTheme();

	/** What the clock said last, and of which `until`. */
	let read = $state.raw<{ until: number; remaining: number; moment: number }>();
	const current = $derived(read?.until === until ? read : undefined);
	// Before the clock has been read it is what it was given, on the server and in
	// the first drawing alike, so that the page isn't put right as it wakes.
	const remaining = $derived(current?.remaining ?? secondsUp(until));
	const parts = $derived(relativeParts(remaining, imminentThreshold, theme.formats));
	const when = $derived(datetime ?? (current ? new Date(current.moment).toISOString() : isoDuration(until)));

	/** A timer can sleep through a laptop's own sleep, so it is never left longer than this before the clock is looked at. */
	const longest = 60_000;

	$effect(() => {
		// The moment is read off a clock, and not counted in ticks, which a page put away doesn't get.
		const moment = Date.now() + until;
		const [given, threshold] = [until, imminentThreshold];
		let waiting: ReturnType<typeof setTimeout> | undefined;
		const look = () => {
			clearTimeout(waiting);
			if (document.hidden) return;
			const left = moment - Date.now();
			read = { until: given, remaining: secondsUp(left), moment };
			waiting = setTimeout(look, Math.min(sleepFor(left, threshold), longest));
		};
		look();
		document.addEventListener('visibilitychange', look);
		return () => {
			clearTimeout(waiting);
			document.removeEventListener('visibilitychange', look);
		};
	});
</script>

<!--
@component
A countdown that keeps itself right: "in 4 min", "now", "2 min ago".

```svelte
<RelativeTimeText until={departure - Date.now()} textStyle="titleMedium" />
```

It changes when what it says changes, the moment "in 2 min" becomes "in 1 min",
and no more often. It rounds down, since a bus said to be 2 minutes away when it
is 90 seconds away is a bus missed. A tab that nobody is looking at stops
counting, and is right again when it is looked at.

It is a `<time>`. Its `datetime` is the moment itself once the page is running,
and until then how long there is to go, which is all the server knows. Give your
own `datetime` if you have the moment.

What the server draws was right when it was drawn. For a page that may be kept,
work `until` out again in the browser.
-->
<time
	{...rest}
	datetime={when}
	aria-live={announce ? 'polite' : undefined}
	class={['time', typeClass(textStyle), className]}
	style={styles({ color: colourValue(colour) }, style)}
>
	{#if animateValue && parts.amount !== undefined}
		<!-- One phrase to a screen reader, and three to the eye, of which one moves. -->
		<span class="said">{parts.text}</span>
		<span class="shown" aria-hidden="true">
			<span class="word"><Words>{parts.prefix}</Words></span><AnimatedCounter value={parts.amount} /><span class="word"><Words>{parts.suffix}</Words></span>
		</span>
	{:else}<Words>{parts.text}</Words>{/if}
</time>

<style>
	:where(.time) {
		position: relative;
		display: block;
		text-box: var(--k-text-box, trim-both text);
	}
	.shown {
		display: flex;
		align-items: center;
	}
	.word {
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
