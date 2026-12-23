<script lang="ts">
	import { ColourPicker } from '@kontour-labs/ui';

	let accent = $state('#1E88E5');
</script>

<ColourPicker bind:colour={accent} />
