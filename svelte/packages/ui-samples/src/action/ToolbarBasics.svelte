<script lang="ts">
	import { ButtonGroup, ButtonGroupItem, IconButton, Toolbar, ToolbarDivider } from '@kontour-labs/ui';
	import { IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
	import { openLayers, zoomIn, zoomOut } from './stand-ins.ts'; // not shown
</script>

<Toolbar aria-label="Map">
	<ButtonGroup aria-label="Zoom">
		<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
		<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	</ButtonGroup>
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" onclick={openLayers} />
</Toolbar>
