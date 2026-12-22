<script lang="ts">
	import { marquee, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<Text as="div" maxLines={1} overflow="ellipsis" style={`width: 140px; ${style ?? ''}`} {@attach marquee()} {...rest}>
	Elizabeth Quay Bus Station
</Text>
