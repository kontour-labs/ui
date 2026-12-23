<script lang="ts">
	import { Button, Icon, ListItem, Switch } from '@kontour-labs/ui';
	import { IconBus, IconCheck } from '@tabler/icons-svelte-runes';
	import { plan } from './stand-ins.ts'; // not shown

	let saved = $state(true);
</script>

<!-- What goes between the tags is the button's content. -->
<Button onclick={plan}>
	<Icon icon={IconCheck} />
	Save
</Button>

<!-- A string where words will do, and a snippet where they won't. -->
<ListItem label="Perth Underground" supporting="Platform 2">
	{#snippet leading()}<Icon icon={IconBus} />{/snippet}
	{#snippet trailing()}<Switch bind:checked={saved} aria-label="Saved" />{/snippet}
</ListItem>
