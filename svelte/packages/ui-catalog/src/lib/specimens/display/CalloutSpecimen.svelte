<script lang="ts">
	import { Callout, type Tone } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let {
		disabled: _disabled,
		onactivate: _onactivate,
		tone,
		text = 'Melbourne, Sydney and Canberra do not currently support journey planning.',
		style,
		...rest
	}: SpecimenProps & { tone?: Tone; text?: string } = $props();
</script>

<Callout {tone} style="max-width: 260px; {style ?? ''}" {...rest}>{text}</Callout>
