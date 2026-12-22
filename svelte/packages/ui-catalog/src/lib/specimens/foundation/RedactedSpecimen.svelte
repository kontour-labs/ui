<script lang="ts">
	import { Icon, ListItem, Redacted } from '@kontour-labs/ui';
	import { IconBus, IconTrain } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<div {...rest}>
	<Redacted>
		<div style="display: grid; gap: 2px; width: 16.25rem; max-width: 100%">
			<ListItem label="Perth Underground" supporting="08:14 · Platform 2" leading={train} position="first" />
			<ListItem label="Elizabeth Quay" supporting="A longer supporting line, so that it wraps" leading={bus} position="last" />
		</div>
	</Redacted>
</div>
{#snippet train()}<Icon icon={IconTrain} />{/snippet}
{#snippet bus()}<Icon icon={IconBus} />{/snippet}
