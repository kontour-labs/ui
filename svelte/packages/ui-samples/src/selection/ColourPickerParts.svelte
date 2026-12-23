<script lang="ts">
	import { ColourPicker } from '@kontour-labs/ui';

	let label = $state('#43A047');
</script>

<!-- A label colour: the eight we offer, and nothing to invent a ninth with. -->
<ColourPicker bind:colour={label} mode="palette" showValueField={false} />
