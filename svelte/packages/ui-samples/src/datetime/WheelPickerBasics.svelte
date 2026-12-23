<script lang="ts">
	import { WheelPicker } from '@kontour-labs/ui';

	const platforms = ['Platform 1', 'Platform 2', 'Platform 3'];
	let index = $state(1);
</script>

<WheelPicker items={platforms} bind:selectedIndex={index} aria-label="Platform" />
