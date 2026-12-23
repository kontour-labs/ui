<script lang="ts">
	import { ButtonGroupItem, VerticalButtonGroup } from '@kontour-labs/ui';
	import { IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
	import { zoomIn, zoomOut } from './stand-ins.ts'; // not shown
</script>

<VerticalButtonGroup aria-label="Zoom">
	<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
</VerticalButtonGroup>
