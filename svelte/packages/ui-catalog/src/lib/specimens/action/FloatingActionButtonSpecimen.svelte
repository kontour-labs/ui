<script lang="ts">
	import { FloatingActionButton } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<FloatingActionButton icon={IconStar} aria-label="Add" {disabled} onclick={onactivate} {...rest} />
