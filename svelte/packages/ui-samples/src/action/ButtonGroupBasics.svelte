<script lang="ts">
	import { ButtonGroup, ButtonGroupItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
	import { recentre, zoomIn, zoomOut } from './stand-ins.ts'; // not shown
</script>

<ButtonGroup aria-label="Map">
	<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
	<ButtonGroupItem icon={IconCurrentLocation} aria-label="Recentre" onclick={recentre} />
	<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
</ButtonGroup>
