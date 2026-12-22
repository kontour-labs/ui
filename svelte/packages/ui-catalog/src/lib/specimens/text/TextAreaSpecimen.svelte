<script lang="ts">
	import { TextArea } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<TextArea label="Note" value="The 950 was late" {disabled} {...rest} />
