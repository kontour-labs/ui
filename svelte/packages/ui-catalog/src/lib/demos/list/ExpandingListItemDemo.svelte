<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Disabled')];
</script>

<script lang="ts">
	import { ExpandingListItem, Icon, ListGroup, ListItem } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
</script>

<div style="width: 100%">
	<ListGroup>
		<ListItem label="Elizabeth Quay" supporting="3 routes" />
		<ExpandingListItem label="Perth Underground" supporting="4 platforms" disabled={values['Disabled'] === true} bind:expanded={open}>
			{#snippet leading()}<Icon icon={IconBus} />{/snippet}
			<ListItem label="Platform 1" supporting="Mandurah line" onclick={() => {}} />
			<ListItem label="Platform 2" supporting="Joondalup line" onclick={() => {}} />
			<ListItem label="Platform 3" supporting="Airport line" onclick={() => {}} />
		</ExpandingListItem>
	</ListGroup>
	<output>{open ? 'Open' : 'Shut'}</output>
</div>
