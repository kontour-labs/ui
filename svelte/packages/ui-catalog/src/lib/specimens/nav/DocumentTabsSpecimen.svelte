<script lang="ts">
	import { DocumentTabs } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { many = false, onactivate, ...rest }: SpecimenProps & { many?: boolean } = $props();
	const documents = $derived(many ? Array.from({ length: 12 }, (_, index) => `Document ${index + 1}`) : ['Timetable', 'Fares', 'Route map']);
</script>

<DocumentTabs
	{...rest}
	aria-label="Open documents"
	items={documents}
	key={(it) => it}
	itemLabel={(it) => it}
	value={many ? documents.at(-1) : documents[0]}
	onValueChange={onactivate}
	onDrop={() => {}}
	onClose={() => {}}
	onAdd={() => {}}
/>
