<script lang="ts">
	import { TextFieldListItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { onactivate: _, ...rest }: SpecimenProps = $props();
</script>

<TextFieldListItem label="Name" value="Perth Underground" {...rest} />
