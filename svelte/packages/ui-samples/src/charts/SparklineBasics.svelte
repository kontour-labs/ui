<script lang="ts">
	import { Sparkline } from '@kontour-labs/ui-charts';
	import { route950 } from './data.ts'; // not shown
</script>

<!-- A week's trend, at the size of a word, beside the number that matters. -->
905 riders
<Sparkline values={route950.map((it) => it.riders)} aria-label="Route 950 this week" />
