<script lang="ts">
	import { Meter, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
</script>

<!-- A battery across the page: bands along the scale, a thumb at the reading,
	and the label above it. -->
<Meter
	value={62}
	valueRange={[0, 100]}
	indicator="thumb"
	majorTicks={5}
	tickLabel={(it) => theme.formats.percent(it / 100)}
	colours={{
		indicator: {
			bands: [
				{ from: 0, colour: 'danger.solid' },
				{ from: 20, colour: 'warning.solid' },
				{ from: 40, colour: 'success.solid' },
			],
		},
	}}
	aria-label="Battery"
	stateDescription={(it) => `${Math.round(it)} percent charged`}
	label="Battery"
>
	62%
</Meter>

<!-- A tank up the page, a needle pointing at the level and the reading beside it. -->
<Meter
	value={340}
	valueRange={[0, 500]}
	orientation="vertical"
	thickness={16}
	indicator="needle"
	majorTicks={6}
	minorTicks={1}
	tickLabel={(it) => `${Math.round(it)}`}
	aria-label="Water tank"
	stateDescription={(it) => `${Math.round(it)} litres`}
>
	340 L
</Meter>
