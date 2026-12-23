<script lang="ts">
	import { RecordingHaptics } from '@kontour-labs/haptics';
	import { KontourTheme } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
	const player = new RecordingHaptics();
</script>

<!-- `player.records` has what was asked for, in order. -->
<KontourTheme haptics={player}>{@render children()}</KontourTheme>
