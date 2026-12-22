<script lang="ts">
	import { Tag } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<div style="display: flex; gap: 8px; {style ?? ''}" {...rest}>
	<Tag tone="success">On time</Tag>
	<Tag tone="warning">Delayed</Tag>
	<Tag>Platform 2</Tag>
</div>
