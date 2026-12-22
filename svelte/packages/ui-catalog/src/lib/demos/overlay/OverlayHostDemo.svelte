<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['Scrim', 'OverlayQueue'];
	export const knobs = [
		choice('Scrim', ['dimmed', 'transparent', 'none']),
		choice('Backdrop', ['blur', 'scale', 'blurAndScale', 'none']),
		flag('Dismissible', true),
	];
</script>

<script lang="ts">
	import { onDestroy } from 'svelte';
	import { Button, Surface, Text, TextField, useOverlayHost, useOverlayQueue, type BackdropStyle, type ScrimStyle } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const host = useOverlayHost();
	let dismissals = $state(0);
	let name = $state('');

	const queue = useOverlayQueue();
	let queued = $state(false);
	queue.request({ id: 'welcome', priority: 90 }, () => queued);
	queue.request({ id: 'review', priority: 10, prerequisites: ['welcome'] }, () => queued);

	const show = (key: string, layer: 'sheet' | 'dialog', content = panel) =>
		host.show({
			key,
			layer,
			scrim: values['Scrim'] as ScrimStyle,
			backdrop: values['Backdrop'] as BackdropStyle,
			dismissOnOutside: values['Dismissible'] === true,
			dismissOnBack: values['Dismissible'] === true,
			dismissLabel: 'Close',
			onDismiss: () => dismissals++,
			content,
		});
	onDestroy(() => ['first', 'second'].forEach((each) => host.hide(each)));
</script>

{#snippet panel()}
	<div role="dialog" aria-label="First" tabindex="-1" class="panel">
		<Surface shape="extraLarge" shadow="overlay" style="padding: 24px; display: grid; gap: 12px">
			<Text textStyle="titleMedium">First</Text>
			<TextField label="Name" bind:value={name} />
			<Button onclick={() => show('second', 'dialog', second)}>Open another</Button>
			<Button variant="ghost" onclick={() => host.hide('first')}>Done</Button>
		</Surface>
	</div>
{/snippet}

{#snippet second()}
	<div role="dialog" aria-label="Second" tabindex="-1" class="panel">
		<Surface shape="extraLarge" shadow="overlay" style="padding: 24px; display: grid; gap: 12px">
			<Text textStyle="titleMedium">Second</Text>
			<Button onclick={() => host.hide('second')}>Close this one</Button>
		</Surface>
	</div>
{/snippet}

<div class="column">
	<Button onclick={() => show('first', 'sheet')}>Open</Button>
	<Text>Dismissed {dismissals}</Text>
	<Button variant="secondary" onclick={() => (queued = true)}>Start the queue</Button>
	{#if queue.current}
		<Button variant="tertiary" onclick={() => queue.current && queue.dismiss(queue.current.id)}>Next after {queue.current.id}</Button>
	{/if}
</div>

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: 12px;
	}
	.panel {
		position: absolute;
		inset: 0;
		margin: auto;
		width: 300px;
		height: fit-content;
		pointer-events: auto;
		outline: none;
	}
</style>
