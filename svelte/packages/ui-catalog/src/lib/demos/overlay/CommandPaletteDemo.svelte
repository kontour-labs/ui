<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Dismissible', true), flag('Many commands')];
</script>

<script lang="ts">
	import { Button, CommandPalette, Text, type Command } from '@kontour-labs/ui';
	import { IconBookmark, IconDownload, IconRoute, IconSettings } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let open = $state(false);
	let ran = $state('Nothing yet');
	const command = (id: string, label: string, more: Partial<Command> = {}): Command => ({ id, label, onAction: () => (ran = label), ...more });
	const commands = $derived([
		command('plan', 'Plan a trip', { icon: IconRoute, shortcut: 'P' }),
		command('saved', 'Saved trips', { icon: IconBookmark, keywords: ['favourites'] }),
		command('settings', 'Settings', { icon: IconSettings, keywords: ['prefs'] }),
		command('offline', 'Download for offline', { icon: IconDownload, disabled: true }),
		...(values['Many commands'] ? Array.from({ length: 20 }, (_, at) => command(`stop-${at + 1}`, `Go to stop ${at + 1}`)) : []),
	]);
</script>

<div class="column">
	<Button variant="secondary" onclick={() => (open = true)}>Open the palette</Button>
	<Text textStyle="bodySmall" colour="contentMuted">Last run: {ran}</Text>
</div>
<CommandPalette bind:visible={open} {commands} dismissible={values['Dismissible'] === true} />

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: 12px;
	}
</style>
