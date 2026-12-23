<!-- All of it, which no app is: the most the library could ever be. -->
<script lang="ts">
	import * as charts from '@kontour-labs/ui-charts';
	import * as ui from '@kontour-labs/ui';

	// Handed to the window, or the bundler sees that nobody reads them.
	Object.assign(window, { charts: { ...charts }, ui: { ...ui } });
</script>
