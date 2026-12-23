<script lang="ts">
	import { Button, Card, concentric } from '@kontour-labs/ui';
</script>

<Card>
	<!-- Takes a shape. -->
	<Button shape={concentric()}>Save</Button>

	<!-- Has a corner of its own. Square where there is no container round it. -->
	<img src="/cover.jpg" alt="" style:border-radius={concentric({ orElse: 0 })} />
</Card>
