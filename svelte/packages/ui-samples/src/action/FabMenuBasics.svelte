<script lang="ts">
	import { FabMenu, FabMenuItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconNavigation, IconPlus, IconStar } from '@tabler/icons-svelte-runes';
	import { nearby, start } from './stand-ins.ts'; // not shown
	import { save } from '../stand-ins.ts'; // not shown
</script>

<FabMenu icon={IconPlus} aria-label="Add">
	<FabMenuItem icon={IconStar} label="Save stop" onclick={save} />
	<FabMenuItem icon={IconCurrentLocation} label="Nearby" onclick={nearby} />
	<FabMenuItem icon={IconNavigation} label="Directions" onclick={start} />
</FabMenu>
