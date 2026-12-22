<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Loading', true), flag('Price has arrived')];
</script>

<script lang="ts">
	import { Button, Icon, ListItem, Redacted, redacted, Text, useTheme } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const loading = $derived(values['Loading'] === true);
</script>

<div class="page" aria-busy={loading}>
	<Redacted enabled={loading}>
		<ListItem label="Perth Underground" supporting="08:14 · Platform 2" {leading} onclick={() => {}} />
		<div class="row">
			<div class="photo" {...redacted()}><Text>A map</Text></div>
			<Text as="p">Trains on the <strong>Midland</strong> line run every ten minutes until the evening, and every half an hour after that.</Text>
		</div>
		<Redacted enabled={loading && !values['Price has arrived']}><Text textStyle="titleLarge">$4.90</Text></Redacted>
		<Button>Buy a ticket</Button>
	</Redacted>
</div>
{#snippet leading()}<Icon icon={theme.icons.info} />{/snippet}

<style>
	.page {
		display: grid;
		gap: 16px;
		justify-items: start;
		width: min(340px, 100%);
	}
	.row {
		display: flex;
		align-items: start;
		gap: 12px;
	}
	.photo {
		display: grid;
		flex: none;
		place-items: center;
		width: 72px;
		height: 72px;
		border-radius: 50%;
		background-color: var(--k-colour-accent-container);
	}
</style>
