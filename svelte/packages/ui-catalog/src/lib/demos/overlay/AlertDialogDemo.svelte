<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Destructive', true), flag('Third answer', true), flag('Dismissible', true), flag('Long words')];
</script>

<script lang="ts">
	import { AlertDialog, Button, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let asking = $state(false);
	let answer = $state('Nothing yet');
	const answered = (with_: string) => {
		answer = with_;
		asking = false;
	};
</script>

<div class="column">
	<Button variant="secondary" onclick={() => (asking = true)}>Remove favourite</Button>
	<Text textStyle="bodySmall" colour="contentMuted">Answered: {answer}</Text>
</div>
<AlertDialog
	bind:visible={asking}
	title="Remove this favourite?"
	message="Perth Underground will be taken off your home screen."
	confirmLabel={values['Long words'] ? 'Remove everywhere, irreversibly' : 'Remove'}
	onConfirm={() => answered('Remove')}
	neutralLabel={values['Third answer'] ? 'Hide instead' : undefined}
	onNeutral={() => answered('Hide instead')}
	destructive={values['Destructive'] === true}
	dismissible={values['Dismissible'] === true}
/>

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: 12px;
	}
</style>
