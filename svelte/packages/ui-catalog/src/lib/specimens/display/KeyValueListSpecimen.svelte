<script lang="ts">
	import { KeyValueItem, KeyValueList } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<KeyValueList {...rest}>
	<KeyValueItem label="Operator" value="Transperth" />
	<KeyValueItem label="Platform" value="2" />
	<KeyValueItem label="Fare" value="$3.20" />
</KeyValueList>
