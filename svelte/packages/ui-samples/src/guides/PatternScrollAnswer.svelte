<script lang="ts">
	import { ExtendedFloatingActionButton } from '@kontour-labs/ui';
	import { IconRoute } from '@tabler/icons-svelte-runes';
	import { scrollY } from 'svelte/reactivity/window';
	import { plan } from './stand-ins.ts'; // not shown

	// A question about the scroll, answered in a `$derived`: the button hears
	// when the answer changes, not of every pixel the page moves.
	const atTop = $derived((scrollY.current ?? 0) < 8);
</script>

<ExtendedFloatingActionButton icon={IconRoute} aria-label="Plan a trip" expanded={atTop} onclick={plan}>Plan a trip</ExtendedFloatingActionButton>
