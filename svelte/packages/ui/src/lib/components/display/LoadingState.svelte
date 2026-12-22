<script lang="ts" module>
	import type { StateParts } from './StateBlock.svelte';

	export interface LoadingStateProps extends StateParts {
		/** What a screen reader hears where there is no `title`. */
		loadingLabel?: string;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import Spinner from './Spinner.svelte';
	import StateBlock from './StateBlock.svelte';

	let { loadingLabel, leading, title, ...rest }: LoadingStateProps = $props();

	const theme = useTheme();
</script>

<!--
@component
What is there while a whole screen or panel loads. For a list whose shape is
known, `SkeletonListItem` is better.

```svelte
<LoadingState title="Loading your favourites" />
```
-->
{#snippet spinner()}
	<Spinner size={40} aria-label={title === undefined ? (loadingLabel ?? theme.strings.loading) : undefined} />
{/snippet}
<StateBlock {...rest} {title} leading={leading ?? spinner} />
