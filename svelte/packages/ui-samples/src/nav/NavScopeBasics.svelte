<script lang="ts">
	import { Badge, NavBar, NavItem } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- Written once, drawn by whichever surface it is in. Each destination works
     out from the page's address whether it is selected, and has a label a
     screen reader hears wherever only its icon is drawn. -->
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
	<NavItem label="Alerts" icon={IconBell} href="/alerts">
		{#snippet badge()}<Badge count={3} />{/snippet}
	</NavItem>
</NavBar>
