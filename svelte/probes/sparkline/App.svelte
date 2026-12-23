<!-- The smallest thing in the charts, which shouldn’t bring the rest of them. -->
<script lang="ts">
	import { KontourTheme } from '@kontour-labs/ui';
	import { Sparkline } from '@kontour-labs/ui-charts';
</script>

<KontourTheme><Sparkline values={[3, 5, 4, 8]} aria-label="Riders" /></KontourTheme>
