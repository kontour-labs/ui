<script lang="ts">
	import { Button, EmptyState, Icon } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import { nearby } from './stand-ins.ts'; // not shown
</script>

<!-- The action is the part that matters: an empty screen that only says it is
	empty leaves the reader where they already were. -->
<EmptyState title="No favourites yet" message="Star a stop or route and it will appear here.">
	{#snippet leading()}<Icon icon={IconStar} />{/snippet}
	{#snippet action()}<Button onclick={nearby} variant="secondary">Browse routes</Button>{/snippet}
</EmptyState>
