<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Style', ['small', 'centred', 'large']),
		flag('Back button'),
		flag('Supporting', true),
		flag('Leading'),
		flag('Actions', true),
		flag('Close', true),
		flag('Long title'),
	];
</script>

<script lang="ts">
	import { Icon, IconButton, SheetHeader, Surface, Text, type SheetHeaderStyle } from '@kontour-labs/ui';
	import { IconStar, IconTrain } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let said = $state('');
</script>

{#snippet star()}<IconButton icon={IconStar} aria-label="Add to favourites" onclick={() => (said = 'Favourited')} />{/snippet}
{#snippet train()}<Icon icon={IconTrain} />{/snippet}

<Surface shape="large" containerColour="surfaceRaised" shadow="overlay" style="width: min(400px, 100%)">
	<SheetHeader
		label={values['Long title'] ? 'Perth Underground to Elizabeth Quay, by way of the Esplanade' : 'Perth Underground'}
		supporting={values['Supporting'] ? 'Zone 1 · Trains and buses' : undefined}
		headerStyle={values['Style'] as SheetHeaderStyle}
		leading={values['Leading'] ? train : undefined}
		onBack={values['Back button'] ? () => (said = 'Back') : undefined}
		onClose={values['Close'] ? () => (said = 'Closed') : null}
		actions={values['Actions'] ? star : undefined}
	/>
	<div style="padding: 0 16px 16px"><Text>What it heads starts where the title does.</Text></div>
</Surface>
<Text role="status">{said}</Text>
