<!-- The three destinations every navigation specimen has. -->
<script lang="ts">
	import { NavItem } from '@kontour-labs/ui';
	import { IconMap, IconStar, IconUser } from '@tabler/icons-svelte-runes';

	let { disabled, onactivate }: { disabled?: boolean; onactivate?: () => void } = $props();
</script>

<NavItem label="Plan" key="plan" icon={IconStar} selected {disabled} onclick={onactivate} />
<NavItem label="Map" key="map" icon={IconMap} />
<NavItem label="Me" key="me" icon={IconUser} />
