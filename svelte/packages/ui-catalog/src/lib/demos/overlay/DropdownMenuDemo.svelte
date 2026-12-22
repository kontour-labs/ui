<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['AnchoredDropdownMenu', 'MenuItem', 'MenuDivider', 'MenuSectionHeader', 'MenuActionRow', 'MenuAction', 'SubMenu'];
	export const knobs = [
		choice('Anchor', ['written in', 'a rectangle']),
		choice('Side', ['bottom', 'top', 'start', 'end']),
		choice('Alignment', ['start', 'centre', 'end']),
		flag('Match the anchor'),
		flag('Action row', true),
		flag('Filled actions'),
		flag('Long'),
	];
</script>

<script lang="ts">
	import {
		AnchoredDropdownMenu,
		Button,
		DropdownMenu,
		MenuAction,
		MenuActionRow,
		MenuDivider,
		MenuItem,
		MenuSectionHeader,
		SubMenu,
		Text,
		anchorBounds,
		type OverlayAlignment,
		type OverlaySide,
		type Rect,
	} from '@kontour-labs/ui';
	import { IconCopy, IconPlus, IconShare, IconStar, IconTrash } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
	let order = $state('time');
	let favourites = $state(true);
	let said = $state('Nothing yet');
	let bounds = $state.raw<Rect>();

	const how = $derived({
		side: values['Side'] as OverlaySide,
		alignment: values['Alignment'] as OverlayAlignment,
		matchAnchorWidth: values['Match the anchor'] === true,
		'aria-label': 'More',
	});
</script>

{#snippet rows()}
	{#if values['Action row']}
		<MenuActionRow filled={values['Filled actions'] === true}>
			<MenuAction label="Share" icon={IconShare} onclick={() => (said = 'Share')} />
			<MenuAction label="Copy" icon={IconCopy} onclick={() => (said = 'Copy')} />
			<MenuAction label="Save" icon={IconStar} onclick={() => (said = 'Save')} />
		</MenuActionRow>
	{/if}
	<MenuSectionHeader title="This stop" />
	<MenuItem label="Share a link" leadingIcon={IconShare} shortcut="⌘S" onclick={() => (said = 'Share a link')} />
	<MenuItem label="Copy stop ID" leadingIcon={IconCopy} onclick={() => (said = 'Copy stop ID')} />
	<MenuItem label="Set a reminder" disabled />
	<MenuItem label="Show in favourites" multiple selected={favourites} closeOnClick={false} onclick={() => (favourites = !favourites)} />
	<MenuDivider />
	<MenuSectionHeader title="Sort departures by" />
	<MenuItem label="Departure time" selected={order === 'time'} onclick={() => (order = 'time')} />
	<MenuItem label="Journey length" selected={order === 'length'} onclick={() => (order = 'length')} />
	<MenuDivider />
	<!-- On a phone it opens in place over its row. With a mouse, beside it. -->
	<SubMenu label="Add to a list" leadingIcon={IconPlus}>
		<MenuItem label="Favourites" onclick={() => (said = 'Added to Favourites')} />
		<MenuItem label="Morning commute" onclick={() => (said = 'Added to Morning commute')} />
		<SubMenu label="Another list">
			<MenuItem label="Weekend" onclick={() => (said = 'Added to Weekend')} />
			<MenuItem label="Work" onclick={() => (said = 'Added to Work')} />
		</SubMenu>
	</SubMenu>
	{#each { length: values['Long'] ? 30 : 0 } as _, index (index)}
		<MenuItem label="Platform {index + 1}" onclick={() => (said = `Platform ${index + 1}`)} />
	{/each}
	<MenuItem label="Remove favourite" leadingIcon={IconTrash} destructive onclick={() => (said = 'Remove favourite')} />
{/snippet}

<div class="demo">
	<span {@attach anchorBounds((at) => (bounds = at))}>
		<Button variant="secondary" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = !open)}>More</Button>
		{#if values['Anchor'] === 'written in'}
			<DropdownMenu bind:visible={open} {...how}>{@render rows()}</DropdownMenu>
		{/if}
	</span>
	{#if values['Anchor'] !== 'written in'}
		<AnchoredDropdownMenu bind:visible={open} anchor={bounds} {...how}>{@render rows()}</AnchoredDropdownMenu>
	{/if}
	<Text textStyle="bodySmall" role="status">{said}</Text>
</div>

<style>
	.demo {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-md);
	}
</style>
