<script lang="ts">
	import { Icon, ListItem, Redacted } from '@kontour-labs/ui';
	import { IconTrain } from '@tabler/icons-svelte-runes';
	import { departures } from './stand-ins.ts'; // not shown
</script>

<Redacted enabled={departures === null}>
	<ListItem
		label={departures?.[0]?.name ?? 'Perth Underground'}
		supporting={departures?.[0]?.detail ?? '08:14 · Platform 2'}
	>
		{#snippet leading()}<Icon icon={IconTrain} />{/snippet}
	</ListItem>
</Redacted>
