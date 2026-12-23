<script lang="ts">
	import { ListSection, SelectionRow } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<ListSection
	title="Appearance"
	supporting="How the app looks on this device"
	footer="Always dark keeps the screen dark even in daylight."
	{...rest}
	style="max-width: 260px; {style}"
>
	<SelectionRow label="Theme" trailing="Always dark" {disabled} onclick={onactivate} />
	<SelectionRow label="Text size" trailing="Default" {disabled} onclick={onactivate} />
</ListSection>
