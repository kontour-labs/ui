<script lang="ts">
	import { ButtonGroup, ButtonGroupItem, IconButton, Toolbar, ToolbarDivider } from '@kontour-labs/ui';
	import { IconMinus, IconPlus, IconStack } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Toolbar {...rest}>
	<ButtonGroup {disabled}>
		<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={onactivate} />
		<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={onactivate} />
	</ButtonGroup>
	<ToolbarDivider />
	<IconButton icon={IconStack} aria-label="Map layers" {disabled} onclick={onactivate} />
</Toolbar>
