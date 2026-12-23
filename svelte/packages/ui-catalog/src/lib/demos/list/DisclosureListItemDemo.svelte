<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Leading icon', true), flag('Disabled')];
</script>

<script lang="ts">
	import { DisclosureListItem, Icon, ListGroup, Text } from '@kontour-labs/ui';
	import { IconBike, IconHelpCircle } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const led = $derived(values['Leading icon'] === true);
	const disabled = $derived(values['Disabled'] === true);
	let first = $state(true);
	let second = $state(false);
</script>

{#snippet help()}<Icon icon={IconHelpCircle} />{/snippet}
{#snippet bike()}<Icon icon={IconBike} />{/snippet}

<div style="width: 100%">
	<ListGroup>
		<DisclosureListItem label="Why is my train late?" leading={led ? help : undefined} {disabled} bind:expanded={first}>
			<Text>Trains give way to freight between Midland and Bellevue. A delay there reaches every stop after it.</Text>
		</DisclosureListItem>
		<DisclosureListItem label="Can I take my bike?" leading={led ? bike : undefined} {disabled} bind:expanded={second}>
			<Text>Outside the peaks, in the marked carriage, as long as it does not block a door.</Text>
		</DisclosureListItem>
	</ListGroup>
	<output>{first ? 'Open' : 'Shut'}, {second ? 'open' : 'shut'}</output>
</div>
