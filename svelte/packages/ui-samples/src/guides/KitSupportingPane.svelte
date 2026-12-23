<script lang="ts">
	import { Button, SupportingPaneScaffold, Text } from '@kontour-labs/ui';
	import { OverlayHistory } from '@kontour-labs/ui-kit';

	const conditions = new OverlayHistory('conditions');
</script>

<div class="room">
	<SupportingPaneScaffold supportingVisible={conditions.visible} onDismissSupporting={() => conditions.hide()}>
		{#snippet main()}<Button onclick={() => conditions.show()}>Conditions</Button>{/snippet}
		{#snippet supporting()}<Text>24 °C, dry</Text>{/snippet}
	</SupportingPaneScaffold>
</div>

<style>
	.room {
		height: 100dvh;
	}
</style>
