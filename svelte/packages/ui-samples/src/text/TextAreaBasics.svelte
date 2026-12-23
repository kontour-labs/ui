<script lang="ts">
	import { TextArea } from '@kontour-labs/ui';

	let note = $state('');
</script>

<!--
	Grows between the two bounds and then scrolls, so the form neither starts
	enormous nor jumps a line every time the sentence wraps.
-->
<TextArea
	bind:value={note}
	label="What went wrong?"
	placeholder="The 950 didn't turn up"
	minLines={3}
	maxLines={8}
/>
