<script lang="ts">
	import { TextIconButton } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<TextIconButton icon={IconInfoCircle} aria-label="About this stop" {disabled} onclick={onactivate} {...rest} />
