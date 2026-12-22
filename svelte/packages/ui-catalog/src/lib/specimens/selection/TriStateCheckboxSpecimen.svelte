<script lang="ts">
	import { TriStateCheckbox } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
</script>

<TriStateCheckbox state="indeterminate" onclick={onactivate} aria-label="Everything in this area" {disabled} {...rest} />
