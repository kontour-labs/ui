<script lang="ts">
	import { TextField } from '@kontour-labs/ui';
	import { IconMapPin } from '@tabler/icons-svelte-runes';

	let stop = $state('');
</script>

<TextField
	bind:value={stop}
	label="Where to?"
	placeholder="Station, stop or address"
	supporting="We'll remember your last five"
	leadingIcon={IconMapPin}
	variant="filled"
/>

<!--
	An error message rather than a red border alone: colour by itself fails
	WCAG 1.4.1, and the message is how a screen-reader user hears about it.
-->
<TextField
	bind:value={stop}
	label="Where to?"
	errorMessage={stop ? undefined : "We don't know that stop"}
/>
