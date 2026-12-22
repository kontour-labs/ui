<script lang="ts">
	import { FileField, PickedFile } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
	const file = (name: string, size: number) => new PickedFile({ name, size, mimeType: null, read: async () => new Uint8Array() });
	const files = [file('timetable.pdf', 2_400_000), file('stops.csv', 512)];
</script>

<FileField label="Timetables" {files} multiple {disabled} {...rest} />
