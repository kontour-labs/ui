<!--
What a bar leads with: `navigation` if there is one, otherwise a back button for
`onBack` or `backHref`, otherwise nothing. With an address it is a link, which works
before the script has loaded and opens in a new tab. A sheet's header and a page's
top bar have the same.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import IconButton from '../components/action/IconButton.svelte';
	import type { IconSource } from '../icons/icon-data.ts';
	import { usePageBack } from '../motion/page-back.ts';
	import { useTheme } from '../theme/context.svelte.ts';

	interface Props {
		onBack?: () => void;
		backHref?: string;
		backLabel: string;
		/** The theme's chevron, pointing back by the reading direction, where it is left out. */
		backIcon?: IconSource;
		navigation?: Snippet;
	}
	const theme = useTheme();
	let { onBack, backHref, backLabel, backIcon, navigation }: Props = $props();
	const page = usePageBack();
	// So that a detail beside its list doesn't show one from the server.
	const fromPage = $derived(onBack !== undefined && onBack === page.current);
</script>

{#if navigation}
	{@render navigation()}
{:else if onBack || backHref !== undefined}
	<span class="back" data-turns={backIcon ? undefined : ''} data-k-page-back={fromPage ? '' : undefined}>
		<IconButton icon={backIcon ?? theme.icons.chevronLeft} aria-label={backLabel} href={backHref} onclick={onBack && (() => onBack())} />
	</span>
{/if}

<style>
	.back {
		display: contents;
	}
	/* Only CSS knows which way the page reads before the script has run. */
	.back[data-turns] :global(svg) {
		scale: var(--k-direction, 1) 1;
	}
</style>
