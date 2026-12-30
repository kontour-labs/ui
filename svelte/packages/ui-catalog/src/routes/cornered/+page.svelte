<!--
A small button in each corner of the window, whose popover's arrow is under a corner of its
panel. `?open=0` and up says which is open, and `?beside` opens it at the side.
-->
<script lang="ts">
	import { IconButton, Popover, Text, type OverlaySide } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';
	import { page } from '$app/state';

	const beside = $derived(page.url.searchParams.has('beside'));
	const shown = $derived(Number(page.url.searchParams.get('open') ?? 0));
	const corners = ['inset: 13px auto auto 13px', 'inset: 13px 13px auto auto', 'inset: auto 13px 13px auto', 'inset: auto auto 13px 13px'];
	const side = $derived((at: number): OverlaySide => (beside ? (at === 0 || at === 3 ? 'end' : 'start') : at < 2 ? 'bottom' : 'top'));
</script>

<svelte:head><title>Cornered · kui for Svelte</title></svelte:head>

<main>
	{#each corners as style, at (style)}
		<div {style}>
			<IconButton aria-label="About {at}" icon={IconInfoCircle} />
			<Popover visible={at === shown} title="About {at}" side={side(at)} alignment={at === 0 || at === (beside ? 1 : 3) ? 'start' : 'end'}>
				<Text>Sun later on, and a light wind from the south west.</Text>
			</Popover>
		</div>
	{/each}
</main>

<style>
	main {
		height: 100dvh;
	}
	div {
		position: fixed;
		width: 44px;
		height: 44px;
	}
</style>
