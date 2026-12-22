<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Back style', ['predictive', 'swipe'])];
</script>

<script lang="ts">
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<!-- In a frame, because it is a whole app: `routes/app`. -->
<iframe title="A small app" src="/app/stops?back={values['Back style']}"></iframe>

<style>
	iframe {
		box-sizing: border-box;
		width: 100%;
		height: 600px;
		border: 1px solid var(--k-colour-outline-subtle);
		border-radius: var(--k-shape-medium);
	}
</style>
