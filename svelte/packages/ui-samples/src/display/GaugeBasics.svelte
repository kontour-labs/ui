<script lang="ts">
	import { Gauge } from '@kontour-labs/ui';
</script>

<!-- An engine's speed: a needle over a gradient, labelled ticks inside the arc. -->
<Gauge
	value={8500}
	valueRange={[0, 10_000]}
	indicator="needle"
	majorTicks={6}
	minorTicks={1}
	tickLabel={(it) => `${Math.round(it / 1000)}K`}
	colours={{ indicator: ['#ff5c9e', '#7c5cff'] }}
	aria-label="Engine speed"
	stateDescription={(it) => `${Math.round(it)} revolutions a minute`}
	label="RPM"
>
	8.5k
</Gauge>

<!-- A thermostat: a thumb on a thicker arc, the reading in the middle. -->
<Gauge
	value={40}
	valueRange={[0, 100]}
	thickness={20}
	indicator="thumb"
	majorTicks={11}
	tickPlacement="outside"
	aria-label="Humidity"
	label="% humidity"
>
	40
</Gauge>
