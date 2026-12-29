<script lang="ts">
	import { CodeInput } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<CodeInput label="Code" value="4821" {disabled} {...rest} />
