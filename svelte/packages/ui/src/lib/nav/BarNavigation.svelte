<!--
What a bar leads with: `navigation` if there is one, otherwise a back button for
`onBack`, otherwise nothing. A sheet's header and a page's top bar have the same.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import IconButton from '../components/action/IconButton.svelte';
	import type { IconSource } from '../icons/icon-data.ts';
	import { useTheme } from '../theme/context.svelte.ts';

	interface Props {
		onBack?: () => void;
		backLabel: string;
		/** The theme's chevron, pointing back by the reading direction, where it is left out. */
		backIcon?: IconSource;
		navigation?: Snippet;
	}
	const theme = useTheme();
	let { onBack, backLabel, backIcon, navigation }: Props = $props();
</script>

{#if navigation}
	{@render navigation()}
{:else if onBack}
	<span class="back" data-turns={backIcon ? undefined : ''}>
		<IconButton icon={backIcon ?? theme.icons.chevronLeft} aria-label={backLabel} onclick={() => onBack()} />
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
