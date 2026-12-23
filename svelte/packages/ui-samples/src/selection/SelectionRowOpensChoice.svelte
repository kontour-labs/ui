<script lang="ts">
	import { Icon, SelectionRow } from '@kontour-labs/ui';
	import { IconMoon } from '@tabler/icons-svelte-runes';
	import { openTheme } from './stand-ins.ts'; // not shown
</script>

<!--
	A setting whose value is chosen somewhere else: pressed, it opens the choice,
	and it shows what is chosen now.
-->
<SelectionRow label="Theme" trailing="Match system" onclick={openTheme}>
	{#snippet leading()}<Icon icon={IconMoon} />{/snippet}
</SelectionRow>
