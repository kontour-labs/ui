<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	/**
	 * What a `LoadMore` should be doing.
	 *
	 * - `idle`: nothing yet. Coming into view asks for more.
	 * - `loading`: it has been asked for.
	 * - `error`: that failed, and there is a button to ask again.
	 * - `end`: there is no more.
	 */
	export type LoadMoreStatus = 'idle' | 'loading' | 'error' | 'end';

	export interface LoadMoreProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What it is doing: waiting to be seen, loading, failed or finished. */
		status: LoadMoreStatus;
		/** Asks for the next page. Called each time it is on screen and idle, so give it `loading` straight away. */
		onLoadMore: () => void;
		/** Asks for nothing, for a list that can't load now. */
		disabled?: boolean;
		/** What the button does after a failure: `onLoadMore`, where it is left out. */
		onRetry?: () => void;
		/** What a screen reader hears while it loads. The theme's words where it is left out. */
		loadingLabel?: string;
		/** What it says after a failure. The theme's words where it is left out. */
		errorMessage?: string;
		/** The words on the button after a failure. "Retry" where it is left out. */
		retryLabel?: string;
		/** What it says when there is no more, which a reader who can't see the list needs. */
		endLabel?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from '../action/Button.svelte';
	import Spinner from '../display/Spinner.svelte';

	const theme = useTheme();

	let {
		status,
		onLoadMore,
		disabled = false,
		onRetry,
		loadingLabel,
		errorMessage,
		retryLabel,
		endLabel,
		class: className,
		...rest
	}: LoadMoreProps = $props();

	/**
	 * Seen afresh each time it goes idle: one that is still on screen after a short
	 * page is asked again, once the page has been laid out.
	 */
	const asks: Attachment<HTMLElement> = (foot) => {
		if (status !== 'idle' || disabled) return;
		const watching = new IntersectionObserver((seen) => {
			if (!seen.at(-1)?.isIntersecting) return;
			watching.disconnect();
			untrack(() => onLoadMore());
		});
		watching.observe(foot);
		return () => watching.disconnect();
	};
</script>

<!--
@component
The end of a list that loads as it is reached, and says so when it fails.

```svelte
<LoadMore {status} onLoadMore={next} endLabel="That's everything" />
```

It asks once any of it is on screen. A list that only did that would stop without a
word when a page failed, so it has a button for then.
-->
<div {...rest} class={['foot', className]} aria-live="polite" {@attach asks}>
	{#if status === 'idle' || status === 'loading'}
		<Spinner size="var(--k-sizing-icon-large)" aria-label={loadingLabel ?? theme.strings.loadingMore} />
	{:else if status === 'error'}
		<div class="failed">
			<div class="k-type-body-small message">{errorMessage ?? theme.strings.loadMoreFailed}</div>
			<Button variant="ghost" {disabled} onclick={() => (onRetry ?? onLoadMore)()}>{retryLabel ?? theme.strings.retry}</Button>
		</div>
	{:else if endLabel}
		<div class="k-type-body-small end">{endLabel}</div>
	{/if}
</div>

<style>
	.foot {
		display: flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		width: 100%;
		padding: var(--k-spacing-md);
	}
	.failed {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.message,
	.end {
		text-align: center;
		text-box: var(--k-text-box, trim-both text);
	}
	.message {
		color: var(--k-colour-content-muted);
	}
	.end {
		color: var(--k-colour-content-subtle);
	}
</style>
