<script lang="ts">
	import { ListSection, SegmentedControl, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _, style, ...rest }: SpecimenProps = $props();
</script>

<ListSection
	title="Planning"
	footer="Used to work out how long the walks between stops take."
	spacing="var(--k-spacing-md)"
	{...rest}
	style="max-width: 260px; {style}"
>
	<Text>Distances are shown in the units you read them in.</Text>
	<SegmentedControl options={['Kilometres', 'Miles']} value="Kilometres" aria-label="Units" {disabled} style="width: 100%" />
</ListSection>
