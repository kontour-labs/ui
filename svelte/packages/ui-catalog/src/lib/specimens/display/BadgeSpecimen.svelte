<script lang="ts">
	import { Badge, BadgedBox, Icon } from '@kontour-labs/ui';
	import { IconBell, IconMail } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<div style="display: flex; gap: 24px; {style ?? ''}" {...rest}>
	<BadgedBox>
		{#snippet badge()}<Badge count={3} />{/snippet}
		<Icon icon={IconBell} />
	</BadgedBox>
	<BadgedBox>
		{#snippet badge()}<Badge />{/snippet}
		<Icon icon={IconMail} />
	</BadgedBox>
</div>
