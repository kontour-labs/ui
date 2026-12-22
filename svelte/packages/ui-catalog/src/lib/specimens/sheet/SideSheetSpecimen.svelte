<script lang="ts">
	import { SheetHeader, SideSheet, Text } from '@kontour-labs/ui';
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _, disabled: __, ...rest }: SpecimenProps = $props();
</script>

<DemoWindow {...rest} height={180}>
	<Text style="align-self: flex-start; padding: 16px">Stops</Text>
	<SideSheet visible width={180} paneTitle="Filters">
		<SheetHeader label="Filters" />
		<Text textStyle="bodySmall" style="padding: 0 16px">Only routes in the next hour</Text>
	</SideSheet>
</DemoWindow>
