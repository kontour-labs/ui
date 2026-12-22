<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Disabled')];
</script>

<script lang="ts">
	import { Button, ContextMenuArea, MenuDivider, MenuItem, MenuSectionHeader, SubMenu, Surface, Text } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let said = $state('Nothing yet');
</script>

<div class="demo">
	<ContextMenuArea disabled={values['Disabled'] === true}>
		{#snippet menu()}
			<MenuSectionHeader title="This stop" />
			<MenuItem label="Report a problem" onclick={() => (said = 'Report a problem')} />
			<MenuItem label="Suggest a correction" onclick={() => (said = 'Suggest a correction')} />
			<MenuDivider />
			<SubMenu label="Add to a list" leadingIcon={IconStar}>
				<MenuItem label="Favourites" onclick={() => (said = 'Added to Favourites')} />
				<MenuItem label="Morning commute" onclick={() => (said = 'Added to Morning commute')} />
			</SubMenu>
		{/snippet}
		<Surface shape="medium" containerColour="surfaceSunken" class="card">
			<Text>Right-click or long-press me</Text>
			<Button size="small" variant="secondary" onclick={() => (said = 'Pressed')}>Or this</Button>
		</Surface>
	</ContextMenuArea>
	<Text textStyle="bodySmall" role="status">{said}</Text>
</div>

<style>
	.demo {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-md);
	}
	.demo :global(.card) {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-sm);
		padding: var(--k-spacing-md);
	}
</style>
