<script lang="ts">
	import { hasRoomBeside, useWindowSizeClass, WindowSizeClassProvider } from '@kontour-labs/ui';
	import SizedPane from './SizedPane.svelte';

	const size = useWindowSizeClass();
</script>

<div style:display="flex" style:flex-direction={hasRoomBeside(size.current.width) ? 'row' : 'column'}>
	<!-- Provide a fresh one wherever a subtree gets its own width. It needs a height. -->
	<WindowSizeClassProvider style="flex: 1; height: 320px">
		<SizedPane />
	</WindowSizeClassProvider>
</div>
