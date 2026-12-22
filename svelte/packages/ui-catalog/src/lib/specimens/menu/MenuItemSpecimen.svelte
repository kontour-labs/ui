<script lang="ts">
	import { MenuItem } from '@kontour-labs/ui';
	import { IconPencil } from '@tabler/icons-svelte-runes';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<MenuItem {...rest} label="Rename" leadingIcon={IconPencil} onclick={onactivate} style="max-width: 260px; {style ?? ''}" />
