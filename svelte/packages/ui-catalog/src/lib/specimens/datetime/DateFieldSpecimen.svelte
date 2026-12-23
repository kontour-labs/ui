<script lang="ts">
	import { DateField, type LocalDate } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, ...rest }: SpecimenProps & { value: LocalDate } = $props();
</script>

<DateField label="Post date" onclick={onactivate} {...rest} />
