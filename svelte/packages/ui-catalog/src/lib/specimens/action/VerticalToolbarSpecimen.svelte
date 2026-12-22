<script lang="ts">
	import { IconButton, ToolbarDivider, VerticalToolbar } from '@kontour-labs/ui';
	import { IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<VerticalToolbar {...rest}>
	<IconButton icon={IconPlus} aria-label="Zoom in" {disabled} onclick={onactivate} />
	<IconButton icon={IconMinus} aria-label="Zoom out" {disabled} onclick={onactivate} />
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" {disabled} onclick={onactivate} />
</VerticalToolbar>
