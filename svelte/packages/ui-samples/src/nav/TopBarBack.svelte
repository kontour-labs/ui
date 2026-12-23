<script lang="ts">
	import { TopBar, usePageBack } from '@kontour-labs/ui';

	const back = usePageBack();
</script>

<TopBar label="Perth Busport" onBack={back.current} />
