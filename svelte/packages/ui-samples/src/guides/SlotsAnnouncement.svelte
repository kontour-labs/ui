<script lang="ts">
	import { AnimatedCounter, Stat } from '@kontour-labs/ui';

	let { minutes }: { minutes: number } = $props();
</script>

<!-- Drawn and spoken. -->
<Stat value="12" label="Stops away" />

<!-- Drawn only, so say it. -->
<Stat label="Until departure" announcement="{minutes} minutes until departure">
	{#snippet value()}<AnimatedCounter value={minutes} />{/snippet}
</Stat>
