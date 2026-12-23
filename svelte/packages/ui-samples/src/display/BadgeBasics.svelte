<script lang="ts">
	import { Badge, BadgedBox, IconButton } from '@kontour-labs/ui';
	import { IconBell } from '@tabler/icons-svelte-runes';
	import { nearby } from './stand-ins.ts'; // not shown
</script>

<!-- A dot, for "something changed" with no number worth reading. -->
<BadgedBox>
	<IconButton icon={IconBell} aria-label="Alerts" onclick={nearby} />
	{#snippet badge()}<Badge />{/snippet}
</BadgedBox>

<!-- A count, which caps at `max` and announces itself. -->
<BadgedBox>
	<IconButton icon={IconBell} aria-label="Alerts" onclick={nearby} />
	{#snippet badge()}<Badge count={12} aria-label="12 unread alerts" />{/snippet}
</BadgedBox>
