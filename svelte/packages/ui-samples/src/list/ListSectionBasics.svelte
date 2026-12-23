<script lang="ts">
	import { ListSection, SelectionRow } from '@kontour-labs/ui';
	import { save } from './stand-ins.ts'; // not shown
</script>

<!-- The section rounds the first row and the last, so a group reads as one card
	rather than as a stack of separate ones. Above the rows is what the group is;
	below them is what it does. -->
<ListSection
	title="Appearance"
	supporting="How the app looks on this device"
	footer="Always dark keeps the screen dark even when the system is light."
>
	<SelectionRow label="Theme" supporting="Match system" onclick={save} />
	<SelectionRow label="Text size" supporting="Default" onclick={save} />
</ListSection>
