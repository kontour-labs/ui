<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['SwipeToDismiss'];
	export const knobs = [choice('Actions', ['1', '2', '3']), flag('Tick on full swipe', true), flag('Tick on tap', true)];
</script>

<script lang="ts">
	import { ListGroup, ListItem, SwipeActions, SwipeToDismiss, Text, type SwipeAction } from '@kontour-labs/ui';
	import { IconArchive, IconPin, IconStar, IconTrash } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let said = $state('');

	const leading: SwipeAction[] = [
		{ label: 'Favourite', icon: IconStar, containerColour: 'success.solid', onAction: () => (said = 'Favourited') },
	];
	const trailing: SwipeAction[] = [
		{ label: 'Remove', icon: IconTrash, containerColour: 'danger.solid', onAction: () => (said = 'Removed') },
		{ label: 'Archive', icon: IconArchive, containerColour: 'warning.solid', onAction: () => (said = 'Archived') },
		{ label: 'Pin', icon: IconPin, containerColour: 'accent.solid', onAction: () => (said = 'Pinned') },
	];
	const end = $derived(trailing.slice(0, Number(values['Actions'])));
	const ticks = $derived({
		fullSwipeConfirmation: values['Tick on full swipe'] === true,
		tapConfirmation: values['Tick on tap'] === true,
	});
</script>

<div style="display: grid; gap: var(--k-spacing-sm); width: min(400px, 100%)">
	<Text colour="contentMuted">Drag a row sideways.</Text>
	<ListGroup>
		<SwipeActions start={leading} {end} {...ticks}>
			<ListItem label="Perth Busport" supporting="Swipe either way" onclick={() => (said = 'Perth Busport')} />
		</SwipeActions>
		<SwipeActions end={trailing.slice(0, 1)} {...ticks}>
			<ListItem label="Elizabeth Quay" supporting="Actions on one side" onclick={() => (said = 'Elizabeth Quay')} />
		</SwipeActions>
		<SwipeActions {end} {...ticks}>
			<ListItem
				overline="Fremantle line · Terminus"
				label="Fremantle"
				onclick={() => (said = 'Fremantle')}
			>
				{#snippet supporting()}
					A tall row. Heritage-listed, opened in 1907, at the end of the Fremantle line and a short walk from the ferry to Rottnest Island.
				{/snippet}
			</ListItem>
		</SwipeActions>
		<SwipeToDismiss
			label="Remove"
			icon={IconTrash}
			fullSwipeConfirmation={ticks.fullSwipeConfirmation}
			onDismissRequest={() => (said = 'Dismissed')}
		>
			<ListItem label="Elizabeth Quay Station" supporting="Fremantle line · Platform 2" />
		</SwipeToDismiss>
	</ListGroup>
	<output>{said}</output>
</div>
