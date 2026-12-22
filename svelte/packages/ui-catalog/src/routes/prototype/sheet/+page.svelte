<!-- Phase 3's trial of one finger moving a sheet and scrolling its list, for real phones. It goes when BottomSheet lands. -->
<script lang="ts">
	import { RubberBand, Button, ListItem, Text } from '@kontour-labs/ui';
	import { sheetDrag, type DraggedSheet } from '../../../../../ui/src/lib/sheet/sheet-drag.ts';
	import { aimedAnchor, type SheetAnchor } from '../../../../../ui/src/lib/sheet/sheet-physics.ts';
	import { useMotion } from '../../../../../ui/src/lib/theme/theme-motion.ts';
	import { SpringValue } from '../../../../../ui/src/lib/theme/spring-value.ts';

	const motion = useMotion();
	const band = new RubberBand();
	let height = $state(0);
	let offset = $state<number>();
	let last = $state('Drag the sheet, or its list');
	let handed = $state(false);
	let slowest = $state(0);
	let presses = $state(0);

	const top = 24;
	const anchors = $derived<SheetAnchor[]>([
		{ id: 'peek', at: height - 132 },
		{ id: 'half', at: height / 2 },
		{ id: 'full', at: top },
	]);
	const at = $derived(offset ?? height / 2);
	const place = new SpringValue(0, { threshold: 0.5, onframe: () => (offset = place.value) });

	let from = $state(0);
	const watchFrames = () => {
		slowest = 0;
		let [before, until] = [performance.now(), performance.now() + 1500];
		const frame = (now: number) => {
			slowest = Math.max(slowest, Math.round(now - before));
			before = now;
			if (now < until) requestAnimationFrame(frame);
		};
		requestAnimationFrame(frame);
	};

	const sheet: DraggedSheet = {
		get moving() {
			return place.running;
		},
		get expanded() {
			return at <= top + 0.5;
		},
		hold() {
			place.snapTo(at);
		},
		drag(by) {
			const paid = band.payBack(by);
			const to = Math.min(height - 132, Math.max(top, at + by - paid));
			const used = to - at;
			place.snapTo(to);
			const over = by - paid - used;
			return paid + used + (over > 0 ? band.pull(over, height / 12) : 0);
		},
		release(velocity) {
			from = velocity;
			void band.release(motion.spring('gentle'));
			const to = aimedAnchor(anchors, at, velocity)!;
			void place.animateTo(to.at, motion.spring('gentle'), { velocity });
		},
	};
</script>

<svelte:head>
	<title>Sheet trial</title>
	<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />
</svelte:head>

<div class="screen" bind:clientHeight={height}>
	<div class="behind">
		<Text textStyle="titleLarge">Sheet trial</Text>
		<Text>{last}{handed ? ', then the list' : ''}</Text>
		<Text textStyle="bodySmall" colour="contentMuted">Thrown at {Math.round(from)} px/s · slowest frame {slowest} ms · pressed {presses}</Text>
		<Button size="small" variant="secondary" onclick={() => presses++}>Behind the sheet</Button>
	</div>
	<section
		class="sheet"
		aria-label="Departures"
		style:translate="0 {at + band.offset}px"
		style:height="{height - top}px"
		{@attach sheetDrag({
			sheet,
			onGesture: (gesture) => {
				handed = false;
				last = { sheet: 'That moved the sheet', browser: 'The browser scrolled that', across: 'That went sideways' }[gesture];
				watchFrames();
			},
			onHandOver: () => (handed = true),
		})}
	>
		<div class="handle"></div>
		<div class="header"><Text textStyle="titleMedium">Perth Underground</Text></div>
		<div class="carousel">
			{#each { length: 10 } as _, index (index)}
				<Button size="small" variant="tertiary" onclick={() => presses++}>Route {950 + index}</Button>
			{/each}
		</div>
		<div class="list">
			{#each { length: 60 } as _, index (index)}
				<ListItem label="Departure {index + 1}" supporting="Platform {(index % 4) + 1}" onclick={() => presses++} />
			{/each}
		</div>
	</section>
</div>

<style>
	.screen {
		position: fixed;
		inset: 0;
		height: 100dvh;
		overflow: hidden;
		overscroll-behavior: none;
		background: var(--k-colour-surface-sunken);
	}
	.behind {
		display: grid;
		justify-items: start;
		gap: 12px;
		padding: calc(env(safe-area-inset-top) + 24px) 20px;
	}
	.sheet {
		position: absolute;
		inset: 0 0 auto;
		display: flex;
		flex-direction: column;
		border-radius: 28px 28px 0 0;
		background: var(--k-colour-surface-raised);
		color: var(--k-colour-content);
		box-shadow: 0 0 24px rgb(0 0 0 / 0.15);
		will-change: translate;
		-webkit-user-select: none;
		user-select: none;
	}
	.handle {
		flex: none;
		align-self: center;
		width: 36px;
		height: 5px;
		margin: 10px;
		border-radius: 3px;
		background: var(--k-colour-outline);
	}
	.header {
		flex: none;
		padding: 8px 20px 12px;
	}
	.carousel {
		flex: none;
		display: flex;
		gap: 8px;
		padding: 0 20px 12px;
		overflow-x: auto;
		overscroll-behavior: contain;
		scrollbar-width: none;
	}
	.carousel > :global(*) {
		flex: none;
	}
	.list {
		flex: 1;
		min-height: 0;
		overflow-y: auto;
		overscroll-behavior: contain;
		padding: 0 12px calc(env(safe-area-inset-bottom) + 12px);
	}
</style>
