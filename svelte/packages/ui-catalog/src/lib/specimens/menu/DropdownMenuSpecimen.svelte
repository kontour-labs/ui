<script lang="ts">
	import { DropdownMenu, IconButton, MenuItem } from '@kontour-labs/ui';
	import { IconDotsVertical } from '@tabler/icons-svelte-runes';
	import DemoWindow from '#lib/DemoWindow.svelte';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, disabled, ...rest }: SpecimenProps = $props();
</script>

<DemoWindow {...rest} height={200}>
	<span style="margin-top: var(--k-spacing-xs)">
		<IconButton icon={IconDotsVertical} aria-label="More" />
		<DropdownMenu visible alignment="centre" aria-label="More" onDismissRequest={() => {}}>
			<MenuItem label="Share" {disabled} onclick={onactivate} />
			<MenuItem label="Copy stop ID" />
			<MenuItem label="Remove favourite" destructive />
		</DropdownMenu>
	</span>
</DemoWindow>
