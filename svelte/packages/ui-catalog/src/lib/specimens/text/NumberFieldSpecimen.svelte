<script lang="ts">
	import { NumberField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<NumberField label="Adults" value="2" {disabled} {...rest} />
