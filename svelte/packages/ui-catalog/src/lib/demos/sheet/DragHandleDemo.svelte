<script lang="ts" module>
	export const knobs = [];
</script>

<script lang="ts">
	import { DragHandle, Text } from '@kontour-labs/ui';
</script>

<!-- In no sheet, so there is nothing for it to move. -->
<div style="display: grid; gap: 12px; justify-items: center; width: 100%">
	<DragHandle />
	<Text textStyle="labelSmall" colour="contentMuted">Drawn by a sheet, and not dragged by itself</Text>
</div>
