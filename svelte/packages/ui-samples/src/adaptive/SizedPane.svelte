<script lang="ts">
	import { Text, useWindowSizeClass } from '@kontour-labs/ui';

	// The class of the *container*, not of the device: this pane at 380px inside
	// a 1400px window is `compact`, and a layout that asked the window would put
	// a two-column grid in it.
	const size = useWindowSizeClass();
</script>

<Text>{size.current.width === 'compact' ? 'One column' : 'Two columns'}</Text>
