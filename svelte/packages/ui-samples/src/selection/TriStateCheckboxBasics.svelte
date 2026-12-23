<script lang="ts">
	import { TriStateCheckbox } from '@kontour-labs/ui';

	let routes = $state([true, false, false]);

	const all = $derived(routes.every(Boolean));
	const some = $derived(routes.some(Boolean));
</script>

<TriStateCheckbox
	aria-label="Every route"
	state={all ? 'on' : some ? 'indeterminate' : 'off'}
	onclick={() => (routes = routes.map(() => !all))}
/>
