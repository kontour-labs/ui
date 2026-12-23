<script lang="ts">
	import { Meter } from '@kontour-labs/ui';
</script>

<!-- The label rides along with the reading, on a capsule of its own. -->
<Meter value={0.35} contentPlacement="atValue" showContentBackground aria-label="Download">35%</Meter>

<!-- A balance either side of zero: the fill runs from the middle out. -->
<Meter
	value={-12}
	valueRange={[-50, 50]}
	origin={0}
	indicator="needle"
	majorTicks={3}
	tickLabel={(it) => `${Math.round(it)}`}
	contentPlacement="atValue"
	aria-label="Balance"
>
	−12
</Meter>
