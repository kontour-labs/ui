<script lang="ts">
	import { ListItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<ListItem label="Perth Underground" supporting="Platform 2" {disabled} onclick={onactivate} {...rest} />
