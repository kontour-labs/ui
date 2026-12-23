<script lang="ts" module>
	import { DragType } from '@kontour-labs/ui';

	export const knobs = [];

	interface Stop {
		id: string;
		tall: boolean;
	}
	const stopType = new DragType<Stop>('stop');
	const lineType = new DragType<string>('line');
</script>

<script lang="ts">
	import { Button, dragAutoScroll, DragItems, DropdownMenu, dropList, DropListState, ExternalDrops, FileTypes, ListItem, MenuItem, Tag, Text, ToastHost, ToastHostState } from '@kontour-labs/ui';

	// What may be open while something is carried.
	const toasts = new ToastHostState();
	let menu = $state(false);

	// Sideways, and in the page's own direction.
	let lines = $state(['Yanchep', 'Mandurah', 'Fremantle', 'Midland', 'Armadale', 'Ellenbrook', 'Airport']);
	const strip = new DropListState({
		type: lineType,
		items: () => lines,
		key: (line) => line,
		label: 'Lines',
		itemLabel: (line) => line,
		onDrop({ payload, index, fromIndex }) {
			lines.splice(fromIndex!, 1);
			lines.splice(index, 0, payload);
		},
		previewShape: 'full',
	});

	// Lists that scroll, in a board that scrolls, and with a file from outside let into any of them.
	const zones = $state(
		[1, 2, 3, 4, 5].map((zone) => ({
			title: `Zone ${zone}`,
			stops: Array.from({ length: 12 }, (_, index): Stop => ({ id: `Stop ${zone}${String(index + 1).padStart(2, '0')}`, tall: index % 3 === 1 })),
		})),
	);
	const lists = zones.map((zone) => {
		const list: DropListState<Stop> = new DropListState({
			type: stopType,
			items: () => zone.stops,
			key: (stop) => stop.id,
			label: zone.title,
			itemLabel: (stop) => stop.id,
			onDrop({ payload, index, fromIndex, fromList }) {
				zones[lists.indexOf(fromList!)]!.stops.splice(fromIndex!, 1);
				zone.stops.splice(index, 0, payload);
			},
			previewShape: 'container',
			external: ExternalDrops.files((files, index) => zone.stops.splice(index ?? zone.stops.length, 0, ...files.map(({ name }) => ({ id: name, tall: false }))), { types: FileTypes.of('text/csv') }),
		});
		return list;
	});
</script>

<ToastHost state={toasts} />
<div class="column">
	<div class="buttons">
		<Button variant="secondary" size="small" onclick={() => toasts.show('Timetables have changed', { duration: Infinity })}>Raise a toast</Button>
		<div>
			<Button variant="secondary" size="small" onclick={() => (menu = true)}>Open a menu</Button>
			<DropdownMenu bind:visible={menu} aria-label="Zones"><MenuItem label="Add a zone" onclick={() => {}} /></DropdownMenu>
		</div>
	</div>
	<div class="strip" {@attach dropList(strip)}>
		<DragItems state={strip}>
			{#snippet children(line)}<Tag>{line}</Tag>{/snippet}
		</DragItems>
	</div>
	<div class="board" {@attach dragAutoScroll({ orientation: 'horizontal' })}>
		{#each zones as zone, index (zone.title)}
			<section>
				<Text textStyle="titleSmall">{zone.title}</Text>
				<div class="lane" data-lane={zone.title} {@attach dropList(lists[index]!)}>
					<DragItems state={lists[index]!}>
						{#snippet children(stop)}<ListItem label={stop.id} containerColour="surface" minHeight={stop.tall ? 96 : undefined} />{/snippet}
					</DragItems>
				</div>
			</section>
		{/each}
	</div>
</div>

<style>
	.column {
		display: grid;
		gap: var(--k-spacing-md);
		width: min(560px, 100%);
	}
	.buttons {
		display: flex;
		gap: var(--k-spacing-sm);
	}
	.strip,
	.board {
		display: flex;
		gap: var(--k-spacing-sm);
		padding: var(--k-spacing-xs);
		overflow: auto hidden;
	}
	/* Nothing in one that isn't on the screen is drawn, which a drag has to undo. */
	section {
		flex: none;
		box-sizing: border-box;
		width: 220px;
		padding: var(--k-spacing-sm);
		border-radius: var(--k-shape-container);
		background: var(--k-colour-surface-sunken);
		content-visibility: auto;
	}
	.lane {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		height: 280px;
		margin-block-start: var(--k-spacing-sm);
		overflow: hidden auto;
	}
</style>
