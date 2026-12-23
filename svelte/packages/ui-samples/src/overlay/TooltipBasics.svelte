<script lang="ts">
	import { Button, IconButton, Tooltip, tooltip } from '@kontour-labs/ui';
	import { IconBookmark } from '@tabler/icons-svelte-runes';
	import { save } from './stand-ins.ts'; // not shown

	let open = $state(false);
</script>

<!-- The attachment is what a caller nearly always wants: it tracks hover and
     focus itself, and never appears from a touch that was really a tap. -->
<IconButton icon={IconBookmark} aria-label="Save this trip" onclick={save} {@attach tooltip('Save this trip')} />

<!-- The component, for a tooltip whose visibility you own: one shown on a
     first run, or from a keyboard shortcut. A press anywhere else closes it. -->
<span>
	<Button variant="secondary" onclick={() => (open = !open)}>Recentre</Button>
	<Tooltip bind:visible={open}>Bring the map back to you</Tooltip>
</span>
