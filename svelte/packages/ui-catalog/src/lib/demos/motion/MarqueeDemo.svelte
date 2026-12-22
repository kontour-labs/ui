<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Travel', ['loop', 'backAndForth']), flag('Draggable'), flag('Short'), flag('Right to left')];
</script>

<script lang="ts">
	import { Icon, marquee, Text, useTheme, type MarqueeTravel } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
</script>

<div class="box" dir={values['Right to left'] ? 'rtl' : undefined}>
	<Text
		class="stop"
		maxLines={1}
		overflow="ellipsis"
		{@attach marquee({ travel: values['Travel'] as MarqueeTravel, draggable: values['Draggable'] === true })}
	>
		<Icon icon={theme.icons.info} />
		{values['Short'] ? 'Perth' : 'Elizabeth Quay Bus Station'}
	</Text>
</div>

<style>
	.box {
		width: 140px;
	}
</style>
