<script lang="ts">
	import { IconButton, Popover, Text } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _, disabled: __, ...rest }: SpecimenProps = $props();
</script>

<DemoWindow {...rest} height={160}>
	<span>
		<IconButton icon={IconInfoCircle} aria-label="Details" />
		<Popover visible aria-label="Details" onDismissRequest={() => {}}>
			<Text textStyle="bodySmall">Runs every 15 minutes until 11pm.</Text>
		</Popover>
	</span>
</DemoWindow>
