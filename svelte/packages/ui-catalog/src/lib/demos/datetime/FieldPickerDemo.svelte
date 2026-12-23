<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Done')];
</script>

<script lang="ts">
	import { Button, FieldPicker, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let picking = $state(false);
</script>

<Button onclick={() => (picking = true)}>Pick a date</Button>
<FieldPicker bind:visible={picking} title="Post date" done={values['Done'] === true}>
	<Text>The picker goes here</Text>
</FieldPicker>
