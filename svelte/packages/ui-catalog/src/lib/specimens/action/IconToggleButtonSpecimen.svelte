<script lang="ts">
	import { IconToggleButton } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<IconToggleButton icon={IconStar} aria-label="Favourite" {disabled} onCheckedChange={onactivate} {...rest} />
