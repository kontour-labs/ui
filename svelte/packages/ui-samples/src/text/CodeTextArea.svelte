<script lang="ts">
	import { TextArea, TextField } from '@kontour-labs/ui';

	let config = $state('route = 960\nretry = 0');
	let stop = $state('');
</script>

<!--
	The mono face, so columns line up and a 0 is not an O, and a keyboard
	that neither corrects nor capitalises: either would change what was meant.
-->
<TextArea bind:value={config} label="Feed override" code />
<TextField bind:value={stop} label="Stop code" placeholder="per-10352" code />
