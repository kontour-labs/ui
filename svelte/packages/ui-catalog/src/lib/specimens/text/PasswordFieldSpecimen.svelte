<script lang="ts">
	import { PasswordField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<PasswordField label="Password" value="swan-river" {disabled} {...rest} />
