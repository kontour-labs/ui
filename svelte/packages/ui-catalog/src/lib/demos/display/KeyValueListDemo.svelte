<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const also = ['KeyValueItem'];
	export const knobs = [flag('Dividers'), flag('Compact'), flag('Long label'), flag('Narrow')];
</script>

<script lang="ts">
	import { Icon, KeyValueItem, KeyValueList } from '@kontour-labs/ui';
	import { IconCheck } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<div style="width: {values['Narrow'] ? '180px' : '100%'}">
	<KeyValueList showDividers={values['Dividers'] === true} compact={values['Compact'] === true}>
		<KeyValueItem label="Operator" value="Transperth" />
		<KeyValueItem label="Platform" value="2" />
		<KeyValueItem label="Fare" value="$3.20" />
		<KeyValueItem label={values['Long label'] ? 'Wheelchair-accessible entrance' : 'Accessible'} announcement="yes"><Icon icon={IconCheck} /></KeyValueItem>
	</KeyValueList>
</div>
