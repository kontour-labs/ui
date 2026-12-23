<script lang="ts">
	import { onPressOutside } from '@kontour-labs/ui';

	let picked = $state<string>();
</script>

<div {@attach onPressOutside({ enabled: picked !== undefined, onPress: () => (picked = undefined) })}>
	<button onclick={() => (picked = 'Platform 2')}>Platform 2</button>
</div>
