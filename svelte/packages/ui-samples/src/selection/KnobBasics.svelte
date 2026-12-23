<script lang="ts">
	import { Knob, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
	let volume = $state(40);
</script>

<Knob
	aria-label="Volume"
	bind:value={volume}
	valueRange={[0, 100]}
	steps={9}
	stateDescription={(it) => theme.formats.percent(it / 100)}
>
	{theme.formats.integer(volume)}
</Knob>
