<script lang="ts">
	import { IconButton, NavigationSuiteScaffold, NavigationSuiteState, NavItem } from '@kontour-labs/ui';
	import { IconHome, IconMenu2, IconStar } from '@tabler/icons-svelte-runes';

	const suite = new NavigationSuiteState();
</script>

<!-- No navigation on screen until the app asks for it: a top bar's menu
     button calls `suite.showModal()`. -->
<NavigationSuiteScaffold state={suite} type="modalRail">
	{#snippet destinations()}
		<NavItem label="Home" icon={IconHome} href="/" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
	{/snippet}

	<IconButton icon={IconMenu2} aria-label="Destinations" onclick={() => suite.showModal()} />
</NavigationSuiteScaffold>
