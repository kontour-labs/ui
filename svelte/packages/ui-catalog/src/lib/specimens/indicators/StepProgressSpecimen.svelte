<script lang="ts">
	import { StepProgress, type StepProgressProps } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps & Partial<StepProgressProps> = $props();
</script>

<StepProgress current={2} total={5} {...rest} />
