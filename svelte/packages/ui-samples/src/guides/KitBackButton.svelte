<script lang="ts">
	import { TopBar, usePageBack } from '@kontour-labs/ui';

	let { data }: { data: { stop: { name: string } } } = $props();
	const back = usePageBack();
</script>

<TopBar label={data.stop.name} onBack={back.current} />
