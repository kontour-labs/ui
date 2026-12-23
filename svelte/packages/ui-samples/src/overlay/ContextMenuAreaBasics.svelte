<script lang="ts">
	import { ContextMenuArea, MenuItem, Text } from '@kontour-labs/ui';
	import { report, suggest } from './stand-ins.ts'; // not shown
</script>

<ContextMenuArea>
	{#snippet menu()}
		<MenuItem label="Report a problem" onclick={report} />
		<MenuItem label="Suggest a correction" onclick={suggest} />
	{/snippet}
	<Text>Perth Underground</Text>
</ContextMenuArea>
