<script lang="ts">
	import { NavItem, NavRail } from '@kontour-labs/ui';
	import { IconMap, IconStar } from '@tabler/icons-svelte-runes';

	let railOpen = $state(false);
</script>

<!-- A column of icons that grows into a sidebar. The icons stay where they
     are; the labels are revealed beside them. -->
<NavRail expanded={railOpen} onExpandedChange={(expanded) => (railOpen = expanded)}>
	<NavItem label="Plan" icon={IconMap} href="/plan" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
</NavRail>
