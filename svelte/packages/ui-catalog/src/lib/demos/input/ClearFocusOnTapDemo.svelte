<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Enabled', true)];
</script>

<script lang="ts">
	import { Button, clearFocusOnTap, Text, TextField } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<div class="page" {@attach clearFocusOnTap({ enabled: values['Enabled'] === true })}>
	<TextField label="Stop name" />
	<Text>Tap here, or on nothing at all, to put the keyboard away</Text>
	<Button variant="ghost">A button keeps its press</Button>
</div>

<style>
	.page {
		display: grid;
		gap: 16px;
		width: 100%;
		padding: 24px;
	}
</style>
