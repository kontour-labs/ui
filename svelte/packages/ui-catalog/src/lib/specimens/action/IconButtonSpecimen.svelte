<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<IconButton icon={IconStar} aria-label="Favourite" {disabled} onclick={onactivate} {...rest} />
