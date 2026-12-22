<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Size', ['16', '20', '24', '48'], '48')];
</script>

<script lang="ts">
	import { Spinner } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<Spinner size={Number(values['Size'])} aria-label="Loading departures" />
