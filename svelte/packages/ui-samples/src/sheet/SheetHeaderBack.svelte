<script lang="ts">
	import { SheetHeader } from '@kontour-labs/ui';

	// One sheet, two steps: the list, then one of its items.
	let stop = $state<string>();
</script>

<SheetHeader label={stop ?? 'Stops nearby'} onBack={stop ? () => (stop = undefined) : undefined} />
