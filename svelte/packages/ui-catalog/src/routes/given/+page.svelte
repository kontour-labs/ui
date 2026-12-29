<!-- What an app gives in place of the usual: a code's own boxes, and toolbars with more room at their ends than their sides. -->
<script lang="ts">
	import { CodeInput, IconButton, Toolbar, VerticalToolbar } from '@kontour-labs/ui';
	import { IconMinus, IconPlus } from '@tabler/icons-svelte-runes';
</script>

<svelte:head><title>Given · kui for Svelte</title></svelte:head>

<main>
	<CodeInput
		label="Code"
		value="12"
		length={4}
		shape={3}
		colours={{ container: 'rgb(1, 2, 3)', border: 'rgb(4, 5, 6)' }}
		metrics={{ minHeight: 70 }}
	/>
	<Toolbar aria-label="Across" contentPadding="4px 20px">{@render tools()}</Toolbar>
	<VerticalToolbar aria-label="Down" contentPadding="20px 4px">{@render tools()}</VerticalToolbar>
</main>

{#snippet tools()}
	<IconButton icon={IconPlus} aria-label="Zoom in" />
	<IconButton icon={IconMinus} aria-label="Zoom out" />
{/snippet}

<style>
	main {
		display: grid;
		justify-items: start;
		gap: 24px;
		width: 400px;
		padding: 24px;
	}
</style>
