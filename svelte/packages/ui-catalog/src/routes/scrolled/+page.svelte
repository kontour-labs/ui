<!--
A page that the document scrolls, with the library's bar for the whole of it, a
header that stays, and something of each kind to open over it.
-->
<script lang="ts">
	import { Button, Dialog, ModalBottomSheet, Scrollbar, Text } from '@kontour-labs/ui';

	let dialog = $state(false);
	let sheet = $state(false);
	let more = $state(false);
</script>

<svelte:head><title>Scrolled · Kontour UI for Svelte</title></svelte:head>

<header>
	<Button onclick={() => (dialog = true)}>Dialog</Button>
	<Button onclick={() => (sheet = true)}>Sheet</Button>
	<Button onclick={() => (more = !more)}>More</Button>
</header>
<main>
	{#each { length: more ? 120 : 60 }, index (index)}<Text>Departure {index + 1}</Text>{/each}
</main>
<Scrollbar scroller="page" contentPadding={{ top: '64px' }} />
<Dialog bind:visible={dialog} title="Leave the trip?">It stays in your history.</Dialog>
<ModalBottomSheet bind:visible={sheet} aria-label="Stops"><Text>Perth Underground</Text></ModalBottomSheet>

<style>
	header {
		position: sticky;
		z-index: 5;
		top: 0;
		display: flex;
		gap: var(--k-spacing-xs);
		align-items: center;
		height: 64px;
		background: var(--k-colour-background);
	}
	main {
		padding: var(--k-spacing-md);
	}
</style>
