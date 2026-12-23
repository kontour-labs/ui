<script lang="ts">
	import { FloatingActionButton, NavBar, NavItem } from '@kontour-labs/ui';
	import { IconCalendar, IconMap, IconPlus, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- Beside the capsule, not in it: a floating action button has a surface of
     its own, and on a phone the capsule narrows to make room for it. -->
<NavBar>
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavItem label="Me" icon={IconUser} href="/me" />
	{#snippet action()}
		<FloatingActionButton icon={IconPlus} aria-label="New trip" href="/trips/new" />
	{/snippet}
</NavBar>
