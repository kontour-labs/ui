<script lang="ts">
	import { Slider, useTheme } from '@kontour-labs/ui';

	const theme = useTheme();
	let volume = $state(0.4);
</script>

<Slider aria-label="Volume" bind:value={volume} valueLabel={(it) => theme.formats.percent(it)} />
