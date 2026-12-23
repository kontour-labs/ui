<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { useCalendar } from './calendar-scope.svelte.ts';
	import { inDays } from './periods.ts';

	/** How far from the days' side an arrow starts to show. It is whole where the wait begins. */
	const fadesFrom = 72;
	const whole = 24;
	/** How far above a finger it is, which would cover it. */
	const lift = 40;

	const scope = useCalendar('The arrows');
	const theme = useTheme();
	const { edit } = scope;
	let layer = $state<HTMLElement>();

	const carrying = $derived(inDays(scope.state.view) && edit.kind === 'move' && edit.pointer !== undefined && edit.travelled);
	const places = $derived.by(() => {
		const { point } = edit;
		const [box, days] = [layer?.getBoundingClientRect(), scope.root?.querySelector('[data-window]')?.getBoundingClientRect()];
		if (!carrying || !point || !box || !days) return [];
		return ([-1, 1] as const).map((side) => {
			const away = side < 0 ? point.x - days.left : days.right - point.x;
			return {
				side,
				x: (side < 0 ? days.left : days.right) - box.left,
				y: point.y - box.top - (edit.pointer === 'touch' ? lift : 0),
				shows: scope.dwell.side === side ? 1 : Math.min(Math.max((fadesFrom - away) / (fadesFrom - whole), 0), 1),
				progress: scope.dwell.side === side ? scope.dwell.progress : 0,
			};
		});
	});
</script>

<!-- At either side of the days, while an event is carried there: which way they are about to turn, and how soon. -->
<div class="layer" bind:this={layer} aria-hidden="true">
	{#each places as { side, x, y, shows, progress } (side)}
		{#if shows}
			<span class="arrow" data-side={side} style:left="{x}px" style:top="{y}px" style:opacity={shows}>
				<span class="ring" style:--_through="{progress}turn"></span>
				<Icon icon={side < 0 ? theme.icons.chevronLeft : theme.icons.chevronRight} size="12px" />
			</span>
		{/if}
	{/each}
</div>

<style>
	.layer {
		position: absolute;
		inset: 0;
		z-index: 5;
		overflow: clip;
		pointer-events: none;
	}
	.arrow {
		position: absolute;
		display: grid;
		place-items: center;
		width: 28px;
		height: 28px;
		border-radius: 50%;
		background: var(--k-colour-surface);
		color: var(--k-colour-content);
		translate: 2px -50%;
	}
	.arrow[data-side='1'] {
		translate: calc(-100% - 2px) -50%;
	}
	.arrow > :global(*) {
		grid-area: 1 / 1;
	}
	.ring {
		width: 18px;
		height: 18px;
		border-radius: 50%;
		background: conic-gradient(var(--k-colour-primary) var(--_through), var(--k-colour-outline-strong) 0);
		mask: radial-gradient(closest-side, transparent calc(100% - 1.5px), #000 calc(100% - 1px));
	}
</style>
