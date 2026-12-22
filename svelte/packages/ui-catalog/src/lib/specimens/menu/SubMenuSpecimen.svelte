<script lang="ts">
	import { MenuItem, SubMenu } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<SubMenu {...rest} label="Sort by" style="max-width: 260px; {style ?? ''}" onclick={onactivate}>
	<MenuItem label="Departure" />
	<MenuItem label="Duration" />
</SubMenu>
