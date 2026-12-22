<script lang="ts">
	import { Button } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../specimens.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<Button {disabled} onclick={onactivate} {...rest}>Label</Button>
