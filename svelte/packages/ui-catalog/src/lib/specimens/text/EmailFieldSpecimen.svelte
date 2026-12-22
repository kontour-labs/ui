<script lang="ts">
	import { EmailField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<EmailField label="Email" value="rider@example.com" {disabled} {...rest} />
