<script lang="ts" module>
	import type { StateParts } from './StateBlock.svelte';

	export interface EmptyStateProps extends StateParts {}
</script>

<script lang="ts">
	import StateBlock from './StateBlock.svelte';

	let props: EmptyStateProps = $props();
</script>

<!--
@component
What is there when there is nothing there.

```svelte
<EmptyState title="No favourites yet" message="Star a stop and it will appear here.">
	{#snippet leading()}<Icon icon={IconStar} />{/snippet}
</EmptyState>
```
-->
<StateBlock {...props} />
