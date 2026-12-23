<script lang="ts">
	import { ListItem, ListSection, Scaffold, SelectionRow, Switch, TopBar } from '@kontour-labs/ui';

	let alerts = $state(true);
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Settings" />{/snippet}
	<main>
		<ListSection title="Saved">
			<ListItem label="Favourites" href="/favourites" />
			<ListItem label="Notifications" href="/notifications" />
		</ListSection>
		<ListSection title="Alerts" footer="Delays and diversions on the lines you use.">
			<SelectionRow role="switch" label="Service alerts" bind:selected={alerts}>
				{#snippet trailing()}<Switch />{/snippet}
			</SelectionRow>
		</ListSection>
	</main>
</Scaffold>

<style>
	/* Between the sections. Inside one, the section spaces its rows. */
	main {
		display: grid;
		gap: var(--k-spacing-lg);
		padding: 0 var(--k-spacing-md) var(--k-spacing-xl);
	}
</style>
