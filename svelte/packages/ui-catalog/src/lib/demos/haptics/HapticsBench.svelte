<script lang="ts">
	import { HapticPattern, hapticSurface, type HapticPrimitive, type HapticsTrace } from '@kontour-labs/haptics';
	import { Button, Checkbox, defaultEffects, DetentTicker, HoldFeedback, Text, useFeedback, type FeedbackIntent } from '@kontour-labs/ui';

	// Every haptic the library plays, to feel on a phone: nothing else can say
	// whether one is felt, too strong, or a buzz.
	let { trace }: { trace: HapticsTrace } = $props();

	const feedback = useFeedback();
	const ticker = new DetentTicker();
	const hold = new HoldFeedback();

	const intents = Object.keys(defaultEffects) as FeedbackIntent[];
	const primitives: HapticPrimitive['kind'][] = ['tick', 'lowTick', 'click', 'thud', 'spin', 'quickRise', 'slowRise', 'quickFall'];
	const arrived = new HapticPattern([
		{ at: 0, kind: 'tick', strength: 0.5 },
		{ after: 60, kind: 'click', strength: 0.9 },
	]);
	const places = 10;
	const holdFor = 1500;

	let strength = $state(1);
	let place = $state(0);
	let held = $state(0);
	let counted = $state('');
	let frame = 0;

	const count = () => (counted = trace.describe());

	/** As a chart does: the place under any pointer, whether it is pressed or passing. */
	function over(event: PointerEvent & { currentTarget: HTMLElement }) {
		const box = event.currentTarget.getBoundingClientRect();
		place = Math.min(places - 1, Math.max(0, Math.floor(((event.clientX - box.left) / box.width) * places)));
		ticker.at(place);
		count();
	}

	function startHold() {
		const from = performance.now();
		hold.start();
		const step = () => {
			held = Math.min(1, (performance.now() - from) / holdFor);
			hold.update(held);
			if (held < 1) {
				frame = requestAnimationFrame(step);
				return;
			}
			hold.stop();
			feedback.perform('dragThreshold');
			count();
		};
		frame = requestAnimationFrame(step);
	}

	function endHold() {
		cancelAnimationFrame(frame);
		hold.stop();
		held = 0;
		count();
	}
	$effect(() => () => cancelAnimationFrame(frame));
</script>

<div class="bench">
	<Text textStyle="bodySmall" colour="contentMuted">
		This device: {feedback.haptics.capability.richness}. {feedback.haptics.capability.details?.join('. ')}.
	</Text>

	<section aria-label="Intents">
		{#each intents as intent (intent)}
			<Button size="small" variant="secondary" onclick={() => (feedback.perform(intent), count())}>{intent}</Button>
		{/each}
	</section>

	<!-- The checkbox says it itself. -->
	<label class="toggle"><Checkbox onchange={count} /> A toggle</label>

	<!-- The keyboard has nothing to do here: it is for feeling a drag. -->
	<div
		class="places"
		role="img"
		aria-label="Ten places to drag across"
		onpointerdown={(event) => {
			event.currentTarget.setPointerCapture(event.pointerId);
			ticker.reset();
			over(event);
		}}
		onpointermove={over}
		{@attach hapticSurface}
	>
		{#each { length: places }, index (index)}<span data-here={index === place ? '' : undefined}></span>{/each}
	</div>

	<section aria-label="Held">
		<Button size="small" onpointerdown={startHold} onpointerup={endHold} onpointercancel={endHold} {@attach hapticSurface}>Hold</Button>
		<progress value={held} aria-label="Hold"></progress>
	</section>

	<section aria-label="Effects">
		{#each primitives as kind (kind)}
			<Button size="small" variant="tertiary" onclick={() => (feedback.haptics.play({ kind, strength }), count())}>{kind}</Button>
		{/each}
		<Button size="small" variant="tertiary" onclick={() => (feedback.haptics.play(arrived), count())}>pattern</Button>
		<label>Strength <input type="range" min="0" max="1" step="0.1" bind:value={strength} /></label>
	</section>

	<pre aria-label="Trace">{counted}</pre>
</div>

<style>
	.bench {
		display: grid;
		gap: var(--k-spacing-md);
		width: 100%;
	}
	section {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.toggle {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.places {
		display: flex;
		gap: 2px;
		touch-action: none;
	}
	.places span {
		flex: 1;
		height: 48px;
		background-color: var(--k-colour-surface-sunken);
	}
	.places span[data-here] {
		background-color: var(--k-colour-accent-solid);
	}
	pre {
		margin: 0;
	}
</style>
