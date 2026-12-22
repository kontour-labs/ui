<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const also = ['VerticalDivider'];
	export const knobs = [flag('Indented')];
</script>

<script lang="ts">
	import { HorizontalDivider, Text, VerticalDivider } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const indent = $derived(values['Indented'] ? 24 : undefined);
</script>

<div style="display: grid; gap: 12px; width: 100%">
	<Text>Above</Text>
	<HorizontalDivider startIndent={indent} />
	<Text>Below</Text>
	<HorizontalDivider label="or" startIndent={indent} />
	<Text>Instead</Text>
	<div style="display: flex; align-items: center; gap: 12px; height: 40px">
		<Text>Left</Text>
		<VerticalDivider topIndent={8} bottomIndent={8} />
		<Text>Right</Text>
	</div>
</div>
