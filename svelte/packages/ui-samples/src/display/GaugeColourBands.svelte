<script lang="ts">
	import { Gauge } from '@kontour-labs/ui';

	// The gauge's own units, so the scale is only said once. Green to 6,000,
	// amber to 8,000, red to the end.
	const zones = [
		{ from: 0, colour: 'success.solid' },
		{ from: 6000, colour: 'warning.solid' },
		{ from: 8000, colour: 'danger.solid' },
	] as const;
</script>

<!-- Zones on a tachometer, in revolutions, and the needle in the colour of the
	zone it points at. -->
<Gauge
	value={7200}
	valueRange={[0, 10_000]}
	indicator="needle"
	needleLength={1}
	needleMatchesFill
	colours={{ indicator: { bands: zones } }}
	aria-label="Engine speed"
/>

<!-- The same zones blended at their edges. -->
<Gauge
	value={7200}
	valueRange={[0, 10_000]}
	colours={{ indicator: { bands: zones, smoothing: 0.6 } }}
	aria-label="Engine speed"
/>

<!-- A comfort band that stops short: 20 to 24 degrees is green, and the scale
	either side of it is the gauge's own colour. -->
<Gauge
	value={22}
	valueRange={[10, 30]}
	colours={{ indicator: { bands: [{ from: 20, until: 24, colour: 'success.solid' }] } }}
	aria-label="Room temperature"
/>
