<script lang="ts">
	import { IconButton, ToolbarDivider, VerticalToolbar } from '@kontour-labs/ui';
	import { IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
	import { openLayers, zoomIn, zoomOut } from './stand-ins.ts'; // not shown
</script>

<VerticalToolbar aria-label="Map">
	<IconButton icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	<IconButton icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" onclick={openLayers} />
</VerticalToolbar>
