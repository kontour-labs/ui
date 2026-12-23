<script lang="ts">
	import { FabMenu, FabMenuItem } from '@kontour-labs/ui';
	import { IconBike, IconBus, IconStack, IconTrain, IconX } from '@tabler/icons-svelte-runes';
	import { openLayers } from './stand-ins.ts'; // not shown
</script>

<FabMenu icon={IconStack} aria-label="Map layers" layout="fan" expandedIcon={IconX} scrim="dimmed">
	<FabMenuItem icon={IconBus} label="Buses" onclick={openLayers} />
	<FabMenuItem icon={IconTrain} label="Trains" onclick={openLayers} />
	<FabMenuItem icon={IconBike} label="Bike paths" onclick={openLayers} />
</FabMenu>
