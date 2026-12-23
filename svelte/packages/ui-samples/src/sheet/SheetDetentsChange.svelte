<script lang="ts">
	import { SheetDetent, SheetState } from '@kontour-labs/ui';

	let { selected }: { selected: 'stop' | 'trip' | undefined } = $props();

	const { hidden, half, expanded } = SheetDetent;
	const peek = SheetDetent.peek(140);
	const sheet = new SheetState({ detents: [hidden, peek, half, expanded] });

	$effect(() => {
		if (selected === 'stop') sheet.detents = [hidden, peek]; // nothing to expand into
		else if (selected === 'trip') sheet.detents = [hidden, half, expanded]; // no peek: the header is the content
		else sheet.detents = [hidden, peek, half, expanded];
	});
</script>
