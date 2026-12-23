<script lang="ts">
	import { ListItem, Scaffold, SelectionRow, Switch, Text, TopBar } from '@kontour-labs/ui';

	let alerts = $state(true);
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Settings" />{/snippet}
	<main>
		<section>
			<Text as="h2" textStyle="titleSmall">Saved</Text>
			<div class="group">
				<ListItem label="Favourites" href="/favourites" position="first" />
				<ListItem label="Notifications" href="/notifications" position="last" />
			</div>
		</section>
		<section>
			<Text as="h2" textStyle="titleSmall">Alerts</Text>
			<SelectionRow role="switch" label="Service alerts" bind:selected={alerts} position="only">
				{#snippet trailing()}<Switch />{/snippet}
			</SelectionRow>
		</section>
	</main>
</Scaffold>

<style>
	/* Between the sections. Inside one, the group spaces its rows. */
	main {
		display: grid;
		gap: var(--k-spacing-lg);
		padding: 0 var(--k-spacing-md) var(--k-spacing-xl);
	}
	section {
		display: grid;
		gap: var(--k-spacing-xs);
	}
	section > :global(h2) {
		padding-inline: var(--k-spacing-md);
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
