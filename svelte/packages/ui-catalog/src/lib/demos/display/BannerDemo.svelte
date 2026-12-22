<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Tone', ['neutral', 'info', 'accent', 'success', 'warning', 'danger'], 'warning'), flag('Action')];
</script>

<script lang="ts">
	import { Banner, Button, Icon, type Tone } from '@kontour-labs/ui';
	import { IconAlertTriangle } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let shown = $state(true);
</script>

{#snippet alternatives()}<Button size="small" variant="secondary">See alternatives</Button>{/snippet}

{#if shown}
	<Banner
		tone={values['Tone'] as Tone}
		title="Delays on the Armadale line"
		action={values['Action'] ? alternatives : undefined}
		onDismissRequest={() => (shown = false)}
	>
		{#snippet leading()}<Icon icon={IconAlertTriangle} />{/snippet}
		Services are running up to 12 minutes late.
	</Banner>
{:else}
	<Button variant="secondary" size="small" onclick={() => (shown = true)}>Bring it back</Button>
{/if}
