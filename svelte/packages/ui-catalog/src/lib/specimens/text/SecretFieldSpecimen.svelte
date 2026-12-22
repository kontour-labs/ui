<script lang="ts">
	import { SecretField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<SecretField label="API key" value="swan-river" {disabled} {...rest} />
