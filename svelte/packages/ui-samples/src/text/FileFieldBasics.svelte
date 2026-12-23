<script lang="ts">
	import { FileField, FileTypes, type PickedFile } from '@kontour-labs/ui';

	let files: readonly PickedFile[] = $state.raw([]);
</script>

<!--
	One control: pressed, it opens the browser's picker; filled, it says
	what it holds, and clears with its own button.
-->
<FileField
	bind:files
	label="Timetable"
	types={FileTypes.of('.pdf', '.csv')}
	supporting="A PDF or a spreadsheet export"
/>
