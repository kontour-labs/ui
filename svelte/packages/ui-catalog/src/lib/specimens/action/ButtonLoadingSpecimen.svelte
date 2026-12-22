<script lang="ts">
	import { Button } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Button loading {disabled} onclick={onactivate} {...rest}>Label</Button>
