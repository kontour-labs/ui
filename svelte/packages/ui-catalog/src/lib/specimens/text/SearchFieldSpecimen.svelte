<script lang="ts">
	import { SearchField } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<SearchField placeholder="Search stops" {disabled} {...rest} />
