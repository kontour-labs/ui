<script lang="ts">
	import { TagGroup, TagGroupItem } from '@kontour-labs/ui';
	import { routeColour } from './stand-ins.ts'; // not shown
</script>

<!-- A line and where it goes: one tag in two colours, cut on a slant. -->
<TagGroup join="diagonal">
	<TagGroupItem containerColour={routeColour}>T1</TagGroupItem>
	<TagGroupItem>Fremantle</TagGroupItem>
</TagGroup>
