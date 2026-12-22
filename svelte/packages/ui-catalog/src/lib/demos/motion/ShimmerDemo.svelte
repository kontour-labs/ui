<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Slow')];
</script>

<script lang="ts">
	import { shimmer } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<div class="photo" style={shimmer({ duration: values['Slow'] ? 4000 : 1200 })}></div>
<div class="photo" style={shimmer({ colour: 'accent.container', highlight: 'accent.border' })}></div>

<style>
	.photo {
		width: 120px;
		height: 120px;
		border-radius: var(--k-shape-medium);
	}
</style>
