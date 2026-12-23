<script lang="ts">
	import { IconButton, ModalNavRail, NavItem } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconMenu2, IconStar } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<IconButton icon={IconMenu2} aria-label="Destinations" onclick={() => (open = true)} />

<!-- Over the page rather than beside it. Choosing a destination closes it. -->
<ModalNavRail bind:visible={open}>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
	<NavItem label="Alerts" icon={IconBell} href="/alerts" />
</ModalNavRail>
