<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Labels', true), flag('Error'), flag('Disabled')];
</script>

<script lang="ts">
	import { ListGroup, TextFieldListItem } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const labels = $derived(values['Labels'] === true);
	const disabled = $derived(values['Disabled'] === true);
	let name = $state('Perth Underground');
	let nickname = $state('Work');
	let note = $state('');
</script>

<!-- Outside the form, whose reset gives an `<output>` in it its first words back. -->
<div style="width: 100%">
	<form>
		<ListGroup>
			<TextFieldListItem name="name" bind:value={name} {disabled} label={labels ? 'Name' : undefined} placeholder="Name" leadingIcon={IconStar} />
			<TextFieldListItem
				name="nickname"
				bind:value={nickname}
				{disabled}
				label={labels ? 'Nickname' : undefined}
				placeholder="Nickname"
				errorMessage={values['Error'] ? 'Already used for Elizabeth Quay' : undefined}
			/>
			<TextFieldListItem name="note" bind:value={note} {disabled} placeholder="Add a note" supporting="Only you see this" />
		</ListGroup>
	</form>
	<output>{name}, {nickname}, {note}</output>
</div>
