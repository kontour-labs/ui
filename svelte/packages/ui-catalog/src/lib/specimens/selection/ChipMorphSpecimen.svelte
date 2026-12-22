<script lang="ts">
	import { Chip, Icon } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Chip {disabled} onclick={onactivate} contentKey="bus" {...rest}><Icon icon={IconStar} aria-label="Favourite" /> Bus</Chip>
