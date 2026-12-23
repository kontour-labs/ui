<script lang="ts">
	import { Card, Text } from '@kontour-labs/ui';
</script>

<!-- The card pads itself and puts no gap between what it holds, so what is
     inside it does the spacing. -->
<Card>
	<div class="content">
		<Text textStyle="titleSmall">Perth Underground</Text>
		<Text colour="contentMuted">Platform 2 · Joondalup line</Text>
	</div>
</Card>

<style>
	.content {
		display: grid;
		gap: var(--k-spacing-sm);
	}
</style>
