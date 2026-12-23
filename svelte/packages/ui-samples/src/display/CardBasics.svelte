<script lang="ts">
	import { Card, Text } from '@kontour-labs/ui';
	import { openStop } from './stand-ins.ts'; // not shown
</script>

<Card variant="outlined" onclick={() => openStop('Perth Underground')}>
	<Text textStyle="titleSmall">Perth Underground</Text>
	<Text textStyle="bodySmall" colour="contentMuted">Platform 2 · Joondalup line</Text>
</Card>
