<script lang="ts">
	import { ExtendedFloatingActionButton } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<ExtendedFloatingActionButton icon={IconStar} aria-label="Add stop" {disabled} onclick={onactivate} {...rest}>Add stop</ExtendedFloatingActionButton>
