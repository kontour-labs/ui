<script lang="ts">
	import { Text, useWindowAdaptiveInfo } from '@kontour-labs/ui';

	let { of }: { of: string } = $props();
	const info = useWindowAdaptiveInfo();
</script>

<div data-readout={of}>
	<Text textStyle="labelMedium">{of}</Text>
	<Text textStyle="bodySmall" colour="contentMuted">
		{info.size.width} wide, {info.size.height} tall{info.size.isLandscape ? ', landscape' : ''}. {info.hasRoomForTwoPanes
			? 'Room for two panes.'
			: info.hasRoomBeside
				? 'Room for a rail.'
				: 'Room for one thing.'}
	</Text>
</div>
