<script lang="ts">
	import { CommandPalette, type Command } from '@kontour-labs/ui';
	import { nearby, plan, save } from './stand-ins.ts'; // not shown

	let open = $state(false);
	const commands: Command[] = [
		{ id: 'plan', label: 'Plan a trip', onAction: plan, shortcut: 'P' },
		{ id: 'saved', label: 'Saved trips', onAction: nearby, keywords: ['favourites'] },
		{ id: 'offline', label: 'Download for offline', onAction: save, disabled: true },
	];

	function pressed(event: KeyboardEvent) {
		if (event.key !== 'k' || !(event.metaKey || event.ctrlKey)) return;
		event.preventDefault();
		open = true;
	}
</script>

<svelte:window onkeydown={pressed} />

<CommandPalette bind:visible={open} {commands} />
