<script lang="ts">
	import { FileField, provideFileChooser } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
	provideFileChooser(() => ({
		choose(_types, _multiple, onResult) {
			onactivate?.();
			onResult([]);
		},
	}));
</script>

<FileField label="Timetable" {disabled} {...rest} />
