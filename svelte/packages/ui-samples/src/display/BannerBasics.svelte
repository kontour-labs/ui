<script lang="ts">
	import { Banner, Button } from '@kontour-labs/ui';
	import { plan } from '../stand-ins.ts'; // not shown

	let showing = $state(true);
</script>

{#if showing}
	<Banner tone="warning" title="Track work this weekend" onDismissRequest={() => (showing = false)}>
		Buses replace trains between Perth and Bayswater until Monday.
		{#snippet action()}
			<Button onclick={plan} variant="ghost" size="small">Plan around it</Button>
		{/snippet}
	</Banner>
{/if}
