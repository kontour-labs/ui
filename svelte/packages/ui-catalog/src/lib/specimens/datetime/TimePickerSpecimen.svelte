<script lang="ts">
	import { TimePicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<TimePicker {...rest} value={{ hour: 8, minute: 31 }} />
