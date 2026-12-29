<script lang="ts">
	import { CodeInput } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<CodeInput label="PIN" value="4821" length={4} masked errorMessage="That isn't the PIN" {disabled} {...rest} />
