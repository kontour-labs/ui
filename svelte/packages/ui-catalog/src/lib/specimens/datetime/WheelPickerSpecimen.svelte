<script lang="ts">
	import { WheelPicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _onactivate, ...rest }: SpecimenProps = $props();
	const platforms = Array.from({ length: 10 }, (_, at) => `Platform ${at}`);
</script>

<WheelPicker {...rest} items={platforms} selectedIndex={3} aria-label="Platform" />
