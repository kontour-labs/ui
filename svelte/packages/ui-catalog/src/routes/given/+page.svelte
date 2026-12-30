<!-- What an app gives in place of the usual: a code's own boxes, and toolbars with more room at their ends than their sides. And a note joined to the field before it, and rows that are half ticked. -->
<script lang="ts">
	import { CodeInput, IconButton, ImeChain, SelectionRow, TextArea, TextField, Toolbar, TriStateCheckbox, VerticalToolbar } from '@kontour-labs/ui';
	import { IconMinus, IconPlus } from '@tabler/icons-svelte-runes';

	let subject = $state('');
	let note = $state('');
	let sent = $state(false);
	const chain = new ImeChain(['subject', 'note'], { onSubmit: () => (sent = true) });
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
<section>
	<TextField bind:value={subject} label="Subject" {...chain.get('subject')} />
	<TextArea bind:value={note} label="Note" {...chain.get('note')} />
	{#if sent}<p>Sent</p>{/if}
	<SelectionRow role="checkbox" label="Some lines" selected={false}>
		{#snippet leading()}<TriStateCheckbox state="indeterminate" />{/snippet}
	</SelectionRow>
	<SelectionRow role="checkbox" label="No lines" selected={false}>
		{#snippet leading()}<TriStateCheckbox state="off" />{/snippet}
	</SelectionRow>
</section>

{#snippet tools()}
	<IconButton icon={IconPlus} aria-label="Zoom in" />
	<IconButton icon={IconMinus} aria-label="Zoom out" />
{/snippet}

<style>
	main,
	section {
		display: grid;
		justify-items: start;
		gap: 24px;
		width: 400px;
		padding: 24px;
	}
</style>
