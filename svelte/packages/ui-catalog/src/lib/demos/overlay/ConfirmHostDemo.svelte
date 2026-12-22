<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Destructive', true)];
</script>

<script lang="ts">
	import { Button, ConfirmHost, ConfirmHostState, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const confirmations = new ConfirmHostState();
	let said = $state<string[]>([]);

	const ask = async (what: string) => {
		const yes = await confirmations.confirm(`Delete ${what}?`, {
			message: 'It will be gone from every device.',
			confirmLabel: 'Delete',
			destructive: values['Destructive'] === true,
		});
		said = [...said, `${what}: ${yes ? 'yes' : 'no'}`];
	};
</script>

<div class="column">
	<Button onclick={() => ask('Perth')}>Delete Perth</Button>
	<Button
		variant="secondary"
		onclick={() => {
			void ask('Perth');
			setTimeout(() => ask('Fremantle'), 400);
		}}>Ask two at once</Button
	>
	<Text textStyle="bodySmall" colour="contentMuted">{said.join(', ') || 'Nothing answered yet'}</Text>
</div>
<ConfirmHost state={confirmations} />

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: 12px;
	}
</style>
