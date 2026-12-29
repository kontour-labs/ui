<script lang="ts" module>
	import type { StateParts } from './StateBlock.svelte';

	export interface ErrorStateProps extends StateParts {
		/** Tries again, which gives it a button that does. An `action` of your own takes the button's place. */
		onRetry?: () => void;
		/** The words on its button. "Retry" where it is left out. */
		retryLabel?: string;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from '../action/Button.svelte';
	import StateBlock from './StateBlock.svelte';

	let { onRetry, retryLabel, action, ...rest }: ErrorStateProps = $props();

	const theme = useTheme();
</script>

<!--
@component
What is there when something went wrong, and the way to try again.

```svelte
<ErrorState title="Couldn't load your favourites" message="Check your connection and try again." onRetry={load} />
```
-->
{#snippet retry()}
	<Button variant="secondary" onclick={() => onRetry?.()}>{retryLabel ?? theme.strings.retry}</Button>
{/snippet}
<StateBlock {...rest} tone="fault" action={action ?? (onRetry ? retry : undefined)} />
