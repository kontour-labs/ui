<!-- A component that opens over the page, with the host and the gestures it needs. -->
<script lang="ts">
	import { Button, KontourTheme, ModalBottomSheet, OverlayHost } from '@kontour-labs/ui';

	let visible = $state(false);
</script>

<KontourTheme>
	<OverlayHost>
		<Button onclick={() => (visible = true)}>Filters</Button>
		<ModalBottomSheet bind:visible>Filters</ModalBottomSheet>
	</OverlayHost>
</KontourTheme>
