<script lang="ts">
	import { Stat } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Stat value="4 min" label="Next departure" supporting="Platform 2" {...rest} />
