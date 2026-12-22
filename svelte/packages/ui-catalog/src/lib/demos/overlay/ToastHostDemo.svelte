<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Position', ['bottom', 'top']),
		choice('Align', ['centre', 'start', 'end']),
		choice('Countdown', ['none', 'wipe', 'bar']),
		flag('Close button', true),
		flag('Bar at the foot'),
	];
</script>

<script lang="ts">
	import { onDestroy } from 'svelte';
	import { Button, Surface, Text, ToastHost, ToastHostState, useOverlayHost, type OverlayAlignment, type ToastCountdown, type ToastPosition } from '@kontour-labs/ui';
	import { IconCheck } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';
	import FootBar from '../../FootBar.svelte';

	let { values }: { values: KnobValues } = $props();

	const host = useOverlayHost();
	const toasts = new ToastHostState();
	let retries = $state(0);
	/** One that can't be sent away, taken down by the second press. */
	let stays = $state<number>();
	const offline = () => {
		if (stays !== undefined) {
			toasts.dismiss(stays);
			stays = undefined;
		} else {
			stays = toasts.show("You're offline", { tone: 'warning', duration: Infinity, dismissible: false });
		}
	};
	const retry = { tone: 'danger', actionLabel: 'Retry', onAction: () => retries++ } as const;
	const openDialog = () =>
		host.show({ key: 'toasts-dialog', layer: 'dialog', dismissLabel: 'Close', onDismiss: () => {}, content: dialog });
	onDestroy(() => host.hide('toasts-dialog'));
</script>

{#snippet dialog()}
	<div role="dialog" aria-label="Over the page" tabindex="-1" class="dialog">
		<Surface shape="extraLarge" shadow="overlay" style="padding: 24px; display: grid; gap: 12px">
			<Text textStyle="titleMedium">A toast is above this too</Text>
			<Button onclick={() => toasts.show("Couldn't save", retry)}>Raise one here</Button>
			<Button variant="ghost" onclick={() => host.hide('toasts-dialog')}>Done</Button>
		</Surface>
	</div>
{/snippet}

<ToastHost
	state={toasts}
	position={values['Position'] as ToastPosition}
	alignment={values['Align'] as OverlayAlignment}
	countdown={values['Countdown'] as ToastCountdown}
	showDismiss={values['Close button'] === true}
/>

<div class="column">
	<Button variant="secondary" size="small" onclick={() => toasts.show('Saved for offline', { icon: IconCheck })}>Raise one</Button>
	<Button
		variant="secondary"
		size="small"
		onclick={() => toasts.show("Couldn't reach the timetable service", retry)}
	>
		With an action
	</Button>
	<Button variant="secondary" size="small" onclick={offline}>{stays === undefined ? 'One that stays' : 'Take it down'}</Button>
	<Button variant="secondary" size="small" onclick={openDialog}>Open a dialog</Button>
	<Text textStyle="labelSmall" colour="contentMuted" style="text-align: center">
		Four at once is the cap: press faster than they expire. Hold the front one to send them all away.
	</Text>
	{#if retries}<Text textStyle="labelSmall">Retried {retries}</Text>{/if}
</div>
{#if values['Bar at the foot']}<FootBar />{/if}

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-sm);
	}
	.dialog {
		position: absolute;
		inset: 0;
		margin: auto;
		width: 300px;
		height: fit-content;
		pointer-events: auto;
		outline: none;
	}
</style>
