<script lang="ts">
	import { ListItem, TopBar, usePageBack } from '@kontour-labs/ui';

	let { data } = $props();
	const back = usePageBack();
</script>

<TopBar label="The trip from {data.stop.name}" onBack={back.current} headingLevel={2} />
<ListItem label="Route {data.stop.routes}" supporting="Leaves in 6 min" />
