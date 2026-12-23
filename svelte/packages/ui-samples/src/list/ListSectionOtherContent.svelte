<script lang="ts">
	import { ListSection, SegmentedControl, Text } from '@kontour-labs/ui';

	let units = $state('Kilometres');
</script>

<!-- Not rows: a paragraph and a control. The title and footer start where they
	do, at the edge, rather than in where a row's words would be. They are
	separate things rather than one card, so they have the room a form has. -->
<ListSection
	title="Planning"
	footer="Used to work out how long the walks between stops take."
	spacing="var(--k-spacing-md)"
>
	<Text>Trips are planned at the speed you walk, in the units you read distances in.</Text>
	<SegmentedControl
		options={['Kilometres', 'Miles']}
		bind:value={units}
		aria-label="Units"
		style="width: 100%"
	/>
</ListSection>
