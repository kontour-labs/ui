<script lang="ts">
	import { IconButton, Tooltip } from '@kontour-labs/ui';
	import { IconBookmark } from '@tabler/icons-svelte-runes';
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _, disabled: __, ...rest }: SpecimenProps = $props();
</script>

<DemoWindow {...rest} height={120}>
	<span style="margin-top: auto">
		<IconButton icon={IconBookmark} aria-label="Save this trip" />
		<Tooltip visible onDismissRequest={() => {}}>Save this trip</Tooltip>
	</span>
</DemoWindow>
