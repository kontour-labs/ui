<script lang="ts">
	import { MenuItem, SplitButton } from '@kontour-labs/ui';
	import { saveAndClose, saveCopy } from './stand-ins.ts'; // not shown
	import { save } from '../stand-ins.ts'; // not shown
</script>

<SplitButton onclick={save} menuLabel="Other save options">
	Save
	{#snippet menu()}
		<MenuItem label="Save and close" onclick={saveAndClose} />
		<MenuItem label="Save a copy" onclick={saveCopy} />
	{/snippet}
</SplitButton>
