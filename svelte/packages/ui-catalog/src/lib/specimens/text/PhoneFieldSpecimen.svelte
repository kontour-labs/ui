<script lang="ts">
	import { PhoneField, PhoneFormat } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<PhoneField label="Mobile" value="0412345678" format={PhoneFormat.australianMobile} {disabled} {...rest} />
