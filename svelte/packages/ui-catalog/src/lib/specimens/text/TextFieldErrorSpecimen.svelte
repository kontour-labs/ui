<script lang="ts">
	import { TextField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<TextField label="Origin" value="Perht" errorMessage="We don't know that stop" {disabled} {...rest} />
