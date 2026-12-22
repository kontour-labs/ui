<!-- A section and a group, as a sidebar would hold them. -->
<script lang="ts">
	import { Badge, NavDivider, NavGroup, NavItem, NavSection, Tag } from '@kontour-labs/ui';
	import { IconHome, IconMap, IconRoute, IconUser } from '@tabler/icons-svelte-runes';

	let { here = $bindable(), open = $bindable(false) }: { here: string; open?: boolean } = $props();
	const at = (key: string) => ({ key, selected: here === key, onclick: () => (here = key) });
</script>

<NavItem label="Home" icon={IconHome} {...at('home')} />
<NavSection title="Travel">
	<!-- A word at the row's end where the rail is wide, and the dot on the icon saying the same where it is not. -->
	<NavItem label="Map" icon={IconMap} {...at('map')}>
		{#snippet badge()}<Badge />{/snippet}
		{#snippet trailing()}<Tag tone="warning">Delays</Tag>{/snippet}
	</NavItem>
	<NavGroup label="Routes" key="routes" icon={IconRoute} bind:expanded={open}>
		<NavItem label="950" {...at('950')} />
		<NavItem label="998" {...at('998')} />
	</NavGroup>
</NavSection>
<NavDivider />
<NavItem label="Profile" icon={IconUser} {...at('profile')} />
