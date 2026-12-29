<script lang="ts">
	import type { Snippet } from 'svelte';
	import { provideRows, type BranchStops } from './timeline-places.svelte.ts';
	import type { branchRail, TimelineNodeAlignment } from './timeline.ts';
	import TimelineRow from './TimelineRow.svelte';

	interface Props {
		id: string | number;
		index: number;
		merge: boolean;
		disabled: boolean;
		nodeAlignment: TimelineNodeAlignment;
		stops: BranchStops;
		railAt: (index: number) => ReturnType<typeof branchRail>;
		children: Snippet;
	}

	let { id, index, merge, disabled, nodeAlignment, stops, railAt, children }: Props = $props();

	/** Whether its own row has been drawn, for one that has nothing to say to have a bare one. */
	let declared = $state(false);
	const own = $derived(railAt(index));

	provideRows({
		get disabled() {
			return disabled;
		},
		style: 'plain',
		containerColour: undefined,
		get nodeAlignment() {
			return nodeAlignment;
		},
		ends: false,
		get filledByDefault() {
			return !merge;
		},
		add(stop) {
			declared = true;
			stops.set(id, stop);
			return {
				get lane() {
					return own.lane;
				},
				get node() {
					return own.node;
				},
				get legs() {
					return own.legs;
				},
			};
		},
	});
</script>

{@render children()}
{#if !declared}<TimelineRow />{/if}
